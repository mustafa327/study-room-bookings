package cz.studyrooms;

import java.time.LocalDate;
import java.time.LocalTime;

public record Booking(long id, long roomId, String roomName, String groupName, int attendeeCount,
                      LocalDate date, LocalTime startTime, LocalTime endTime) {}
