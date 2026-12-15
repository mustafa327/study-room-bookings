# Live demonstration

Allow about three minutes. Use the PostgreSQL profile when demonstrating a separate database server. Start the application using the [README](../README.md) and pick a future date with no existing bookings in Room A.

| Step | What to show |
| --- | --- |
| 1 | Sign in as `librarian`. Show the schedule and the three room capacities. |
| 2 | Reserve Room A for **Database study**, four people, 10:00–11:00. Show the confirmation and the new schedule row. |
| 3 | Try Room A for **Java revision**, two people, 10:30–11:30 on the same date. Show the overlap message. Change the time to 11:00–12:00 and submit again. Both bookings should appear. |
| 4 | Try to edit **Database study** to five people. Show the capacity message. Save with three people and check the new group size on the schedule. |
| 5 | Open the delete confirmation for **Java revision**. Delete it and show that the other record is still on the schedule. |
| 6 | Show the architecture and database diagrams from the [report](project-report.md), then sign out. |

Trace the failed overlapping booking when explaining the code. Spring MVC binds the form, the service locks Room A, and the repository searches that date for another overlapping booking. The controller displays the rule message on the form. If the time is available, the transaction saves the booking and the schedule reads it back.
