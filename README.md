# Study Room Bookings

Two groups ask for Room A on the same morning. One needs it from 10:00 to 11:00. The other wants to start at 10:30. This Spring Boot application gives library staff a shared schedule and checks every reservation before saving it, even when two requests arrive together.

Staff can reserve a room, move a group to a different time or room, cancel a reservation, and look up previous bookings. The schedule below shows example data. A fresh database starts with three rooms and an empty schedule.

![Room schedule showing two example reservations and the seating capacity of each room](docs/schedule.png)

## Booking rules

Rooms open daily from 08:00 to 20:00. Staff can book today or a future date using Prague local time. Room A seats 4 people, Room B seats 6, and Room C seats 10.

If Room A is booked from 10:00 to 11:00, another group can use it starting at 11:00. A group that needs to start at 10:30 can choose another available room.

## A reservation from start to finish

Sign in with the staff account and select **New booking** or click a room name to preselect it. Enter the group name, number of people, date, and times. The schedule lists bookings in date and time order. The **Past** tab shows dates before today.

| Edit an existing reservation | Resolve a conflict |
| --- | --- |
| ![Edit form for Database study in Room A from 10 to 11](docs/edit.png) | ![Overlapping request for Room A with the entered details preserved](docs/conflict.png) |
| The group can change its reservation without losing its original slot if a change fails. | The form keeps the group’s details so staff can try another room or change the start time. |

| Staff access | Cancellation |
| --- | --- |
| ![Staff sign-in screen](docs/login.png) | ![Confirmation showing the group, room, date and time](docs/delete.png) |
| Sign out when leaving the library desk. | Check the group and time before confirming. Deleting a reservation removes it from the database. |

## How a booking reaches the database

```mermaid
flowchart TD
    A["Browser · HTML and CSS"] <-->|HTTP| B["Embedded Tomcat and Spring Security"]
    B <--> C["Spring MVC · BookingController"]
    C -->|Render HTML| D["Thymeleaf templates"]
    D --> B
    C <--> E["BookingService · room and time rules"]
    E <--> F["BookingRepository · Spring JDBC"]
    F <-->|SQL| G[("PostgreSQL or local H2")]
```

1. [BookingController](src/main/java/cz/studyrooms/BookingController.java) receives the form. Spring checks required fields and converts dates and times to Java values.
2. [BookingService](src/main/java/cz/studyrooms/BookingService.java) checks the date and opening hours, locks the room row, and checks capacity and availability.
3. [BookingRepository](src/main/java/cz/studyrooms/BookingRepository.java) looks for an existing booking in the same room on the same date where `start_time < requested_end AND end_time > requested_start`. When editing, it excludes the reservation being changed.
4. The service holds the lock until the transaction finishes. A second request for the same room waits and then checks the updated schedule. After a successful save, the browser loads the schedule again.

Each booking references one room through `bookings.room_id`. One room can have many bookings over time. The [database diagram](docs/project-report.md#database-design) shows the fields and relationships.

## Run locally

Use Java 21. The Maven wrapper downloads Maven and project dependencies on the first build.

```sh
./mvnw clean verify
java -jar target/study-room-bookings-1.0.0.jar
```

Open [the sign-in page](http://127.0.0.1:8080/). The username is `librarian`. Copy the temporary password printed after **Using generated security password** in the terminal. It changes each time the app starts. Set `SPRING_SECURITY_USER_PASSWORD` in your environment before startup to use a chosen password. On Windows, run `mvnw.cmd clean verify` in place of the first command.

The default H2 database stores bookings in the local `data/` directory. Start the jar from the project directory each time to use the same file. Three sample rooms are created on the first run.

## Run with PostgreSQL

Create a PostgreSQL role and a database from an administrator’s `psql` session.

```sql
CREATE ROLE studyrooms LOGIN;
\password studyrooms
CREATE DATABASE studyrooms OWNER studyrooms;
```

Set `BOOKING_DB_PASSWORD` to the password for that role in your local environment. Then run the application with the PostgreSQL profile.

```sh
java -jar target/study-room-bookings-1.0.0.jar --spring.profiles.active=postgres
```

The default URL is `jdbc:postgresql://localhost:5432/studyrooms`. Use `BOOKING_DB_URL` and `BOOKING_DB_USER` to override the URL and role. Spring runs the [schema](src/main/resources/schema.sql) and [room seed statements](src/main/resources/data.sql) at startup. The two profiles use separate databases.

## Tests

Run `./mvnw test` to run the [six integration tests](src/test/java/cz/studyrooms/BookingFlowTest.java) against an in-memory H2 database. They cover staff access, reservation changes, conflicting and adjacent time slots, invalid input, history, and simultaneous requests.

## Project materials

- [Proposal, requirements, architecture, database design, and final report](docs/project-report.md)
- [Test cases and results](docs/testing.md)
- [Live demonstration walkthrough](docs/demo.md)
