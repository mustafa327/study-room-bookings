# Study Room Bookings

Library staff can use this Spring Boot app to reserve study rooms, change a group’s booking, and look up past reservations.

![Room schedule showing two example reservations and the seating capacity of each room](docs/schedule.png)

## Booking rules

Rooms open daily from 08:00 to 20:00. Staff can book today or a future date using Prague local time. Room A seats 4 people, Room B seats 6, and Room C seats 10.

If Room A is booked from 10:00 to 11:00, another group can use it starting at 11:00. A group that needs to start at 10:30 can choose another available room.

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

## Use the application

1. Sign in, then choose **New booking** or select a room from the sidebar.
2. Enter the group name, size, date, and time. Choose **Create booking**.
3. Choose **Edit** on the schedule to change a reservation. The **Past** tab shows bookings dated before today.
4. Choose **Delete**, then confirm deletion on the next page. Use **Sign out** before leaving the desk.

## How it works

Spring MVC receives the booking form and Thymeleaf renders the schedule. [BookingService](src/main/java/cz/studyrooms/BookingService.java) locks the room while it checks for conflicts and saves the reservation. This prevents two simultaneous requests from taking the same slot. [BookingRepository](src/main/java/cz/studyrooms/BookingRepository.java) runs the SQL through Spring JDBC.

Run `./mvnw test` to check sign-in, booking changes, validation, history, and simultaneous requests against an in-memory H2 database.

## Project materials

- [Proposal, requirements, architecture, database design, and final report](docs/project-report.md)
- [Test cases and results](docs/testing.md)
- [Live demonstration walkthrough](docs/demo.md)
