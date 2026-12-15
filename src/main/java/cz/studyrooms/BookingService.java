package cz.studyrooms;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@Service
class BookingService {
    static final LocalTime OPENS = LocalTime.of(8, 0);
    static final LocalTime CLOSES = LocalTime.of(20, 0);

    private final BookingRepository repository;

    BookingService(BookingRepository repository) {
        this.repository = repository;
    }

    LocalDate today() {
        return LocalDate.now(ZoneId.of("Europe/Prague"));
    }

    List<Room> rooms() {
        return repository.rooms();
    }

    List<Booking> list(boolean past) {
        return repository.list(today(), past);
    }

    Booking find(long id) {
        return repository.find(id).orElseThrow(BookingService::missing);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void create(BookingForm form) {
        check(form, 0);
        repository.insert(form);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void update(long id, BookingForm form) {
        if (!repository.lockBooking(id)) {
            throw missing();
        }
        check(form, id);
        repository.update(id, form);
    }

    void delete(long id) {
        if (!repository.delete(id)) {
            throw missing();
        }
    }

    private void check(BookingForm form, long excludedId) {
        if (form.date().isBefore(today())) {
            throw new RuleViolation("date", "Choose today or a future date.");
        }
        if (!form.endTime().isAfter(form.startTime())) {
            throw new RuleViolation("endTime", "End time must be after start time.");
        }
        if (form.startTime().isBefore(OPENS) || form.endTime().isAfter(CLOSES)) {
            throw new RuleViolation(null, "Bookings must be between 08:00 and 20:00.");
        }
        // Hold the room lock through the conflict check and write.
        Room room = repository.lockRoom(form.roomId())
                .orElseThrow(() -> new RuleViolation("roomId", "Choose a room from the list."));
        if (form.attendeeCount() > room.capacity()) {
            throw new RuleViolation("attendeeCount", room.name() + " has " + room.capacity() + " seats.");
        }
        if (repository.overlaps(form, excludedId)) {
            throw new RuleViolation(null, "This room already has a booking during that time.");
        }
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    static class RuleViolation extends RuntimeException {
        private final String field;

        RuleViolation(String field, String message) {
            super(message);
            this.field = field;
        }

        String field() {
            return field;
        }
    }
}
