package cz.studyrooms;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

public record BookingForm(
        @NotNull(message = "Choose a room.") Long roomId,
        @NotBlank(message = "Enter a group name.")
        @Size(max = 80, message = "Use 80 characters or fewer.") String groupName,
        @NotNull(message = "Enter the group size.")
        @Min(value = 1, message = "Enter at least one person.") Integer attendeeCount,
        @NotNull(message = "Choose a date.")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @NotNull(message = "Enter a start time.")
        @DateTimeFormat(pattern = "HH:mm") LocalTime startTime,
        @NotNull(message = "Enter an end time.")
        @DateTimeFormat(pattern = "HH:mm") LocalTime endTime) {

    static BookingForm from(Booking booking) {
        return new BookingForm(booking.roomId(), booking.groupName(), booking.attendeeCount(),
                booking.date(), booking.startTime(), booking.endTime());
    }
}
