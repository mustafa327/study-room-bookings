# Test record

Run the integration suite with `./mvnw clean verify`. It submits requests through Spring MVC and renders the real Thymeleaf views. The default tests use an isolated in-memory H2 database and reset the booking table before each case.

To run the same suite against PostgreSQL, supply `BOOKING_TEST_URL`, `BOOKING_TEST_USER`, and `BOOKING_TEST_PASSWORD` for a dedicated empty test database. The suite clears its bookings table before every test.

| Test case | Expected behavior |
| --- | --- |
| Sign-in and access control | An anonymous visitor is redirected to login. A wrong password fails and valid staff credentials succeed. |
| Create, read, edit, and delete | A booking is visible in the schedule, can be edited in place, and is removed only after the confirmation POST. Group text containing angle brackets is escaped in the schedule. |
| Conflicts and adjacent slots | A same-room overlap is rejected. An adjacent slot and an overlapping reservation in a different room are accepted. |
| Invalid input and CSRF | A blank group name, unknown room, excess capacity, reversed times, closed hours, and a past date are rejected. A POST without a valid form token is forbidden. No booking is stored. |
| Booking history | A booking dated yesterday appears in the past tab and is excluded from the current schedule. |
| Concurrent requests | Two simultaneous attempts at the same room and time store one booking and reject the other request. |

## Observed results

All six tests passed on H2 and on PostgreSQL 17.12. The packaged jar also passed two separate HTTP checks.

- **H2 file profile:** Signed in, submitted two bookings, stopped the server, restarted it, and confirmed both bookings were still on the schedule.
- **PostgreSQL profile:** Started the jar against a fresh database, signed in, submitted two bookings, and confirmed that both records existed in PostgreSQL.
- **Layout:** Rendered the schedule in Firefox at 1280 and 390 pixels wide. Both layouts showed the booking information and exposed the edit and delete links.

The first test run found that Thymeleaf rejected the booking form’s title expression. The page now passes a fixed title to the shared template and uses the form heading to distinguish new bookings from edits. The complete suites above passed after the correction.
