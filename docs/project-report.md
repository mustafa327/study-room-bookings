# Study Room Bookings

## Project proposal

A library with several study rooms needs a single schedule that staff can update when groups request a reservation. This project replaces an informal list with a local web application. A librarian can check the schedule, book a room, move a reservation, or remove a cancelled booking. The first version uses three predefined rooms and one staff account.

## Requirements

| ID | Functional requirement |
| --- | --- |
| F1 | Staff can sign in, sign out, and view today’s, upcoming, and past bookings. |
| F2 | Staff can create a booking with a group name, group size, room, date, and start and end times. |
| F3 | Staff can edit a booking on the current schedule and delete a booking after confirmation. |
| F4 | A booking must use an existing room, fit its capacity, use today or a later date, and have a positive duration within 08:00–20:00. |
| F5 | A room may have only one booking at any given time. Consecutive bookings may share an end and start time. |
| F6 | The form shows why a submission failed. A missing booking returns a 404 and a failed database operation returns a 503. |

| ID | Non-functional requirement |
| --- | --- |
| N1 | Persist bookings in a relational database with a foreign key and integrity checks. |
| N2 | Require staff authentication, protect write forms against CSRF, bind SQL parameters, and escape user-entered text in HTML. |
| N3 | Use keyboard-accessible native forms and a responsive schedule that works on narrow screens. |
| N4 | Keep database credentials in environment variables and bind the local demonstration to the loopback address. |
| N5 | Keep booking writes consistent when two staff requests reach the server at the same time. |

## System architecture

```mermaid
flowchart LR
    browser["Front end<br/>Browser, HTML and CSS"]
    tomcat["Web server<br/>Embedded Tomcat"]
    mvc["Application layer<br/>Spring MVC, Security and Thymeleaf"]
    service["Business logic<br/>BookingService"]
    repository["Data access<br/>BookingRepository and JdbcTemplate"]
    db[("Database server<br/>PostgreSQL")]
    browser <-->|HTTP forms and HTML| tomcat
    tomcat <--> mvc
    mvc <--> service
    service <--> repository
    repository <-->|JDBC| db
```

The browser sends a POST to embedded Tomcat. Spring Security checks the session and the form token. Spring MVC binds submitted values to `BookingForm` and checks required fields. `BookingService` checks the rules and starts a database transaction for a create or update. `BookingRepository` sends SQL to the database through the PostgreSQL JDBC driver. On success, the controller redirects to the schedule and Thymeleaf renders the updated list. On validation failure, the controller redisplays the form and keeps the entered values.

The web server and Java application run together in the Spring Boot process. PostgreSQL runs as a separate process. The default local profile uses an H2 database file inside the application process. Spring MVC and Thymeleaf are the project’s presentation stack. A transactional Spring service implements the responsibility described for EJB in the brief.

## Database design

```mermaid
erDiagram
    ROOMS ||--o{ BOOKINGS : has
    ROOMS {
        bigint id PK
        varchar name UK
        varchar location
        integer capacity
    }
    BOOKINGS {
        bigint id PK
        bigint room_id FK
        varchar group_name
        integer attendee_count
        date booking_date
        time start_time
        time end_time
    }
```

The `rooms` table stores room names, locations, and capacities once. Each row in `bookings` points to one room. The database enforces the foreign key, positive numeric values, and chronological time bounds. An index on `(room_id, booking_date)` supports the conflict query. The [schema](../src/main/resources/schema.sql) and [seed data](../src/main/resources/data.sql) contain the SQL.

## Implementation and integration

| Component | Source |
| --- | --- |
| Presentation | [Templates](../src/main/resources/templates) and [stylesheet](../src/main/resources/static/css/site.css) |
| Requests and validation | [BookingController](../src/main/java/cz/studyrooms/BookingController.java) and [BookingForm](../src/main/java/cz/studyrooms/BookingForm.java) |
| Business rules | [BookingService](../src/main/java/cz/studyrooms/BookingService.java) |
| Database operations | [BookingRepository](../src/main/java/cz/studyrooms/BookingRepository.java) |
| Authentication | [SecurityConfig](../src/main/java/cz/studyrooms/SecurityConfig.java) |
| Database connection | [Default configuration](../src/main/resources/application.properties) and [PostgreSQL profile](../src/main/resources/application-postgres.properties) |

Two intervals overlap when the existing start is before the requested end and the existing end is after the requested start. Strict comparisons allow a booking from 10:00 to 11:00 to be followed by one from 11:00 to 12:00. During an edit the query excludes the booking being edited.

An overlap check followed by a separate write would leave a window for another request to book the same slot. The service locks the selected room row and keeps the lock until the write commits or rolls back. The next request for that room waits, then checks the bookings again. Requests for different rooms can use different room locks.

The app handles a single staff account in memory. It stores room and booking data in the database. Groups are identified by their names and sizes. Calendar dates follow Europe/Prague, and a booking stays in the current schedule for its whole calendar day. The prototype targets a single local library desk. It has no self-service accounts or room administration.

## Evaluation

The [test record](testing.md) covers sign-in, reservation management, rejected input, concurrent booking requests, and history. The tests use a small fixture and do not establish throughput for a large deployment. The [demonstration](demo.md) walks through the conflict rule and explains the request path from HTML to JDBC. Installation, credentials, the database profiles, and usage are documented in the [README](../README.md).
