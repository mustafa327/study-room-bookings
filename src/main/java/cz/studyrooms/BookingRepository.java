package cz.studyrooms;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
class BookingRepository {
    private static final String SELECT_BOOKINGS = """
            SELECT b.id, b.room_id, r.name AS room_name, b.group_name, b.attendee_count,
                   b.booking_date, b.start_time, b.end_time
            FROM bookings b JOIN rooms r ON r.id = b.room_id
            """;
    private static final RowMapper<Room> ROOM = (row, index) -> new Room(row.getLong("id"),
            row.getString("name"), row.getString("location"), row.getInt("capacity"));
    private static final RowMapper<Booking> BOOKING = (row, index) -> new Booking(
            row.getLong("id"), row.getLong("room_id"), row.getString("room_name"),
            row.getString("group_name"), row.getInt("attendee_count"),
            row.getObject("booking_date", LocalDate.class),
            row.getObject("start_time", LocalTime.class), row.getObject("end_time", LocalTime.class));

    private final JdbcTemplate jdbc;

    BookingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    List<Room> rooms() {
        return jdbc.query("SELECT id, name, location, capacity FROM rooms ORDER BY name", ROOM);
    }

    Optional<Room> lockRoom(long id) {
        return jdbc.query("SELECT id, name, location, capacity FROM rooms WHERE id = ? FOR UPDATE",
                ROOM, id).stream().findFirst();
    }

    List<Booking> list(LocalDate today, boolean showPast) {
        if (showPast) {
            return jdbc.query(SELECT_BOOKINGS + """
                    WHERE b.booking_date < ? ORDER BY b.booking_date DESC, b.start_time, b.id
                    """, BOOKING, today);
        }
        return jdbc.query(SELECT_BOOKINGS + """
                WHERE b.booking_date >= ? ORDER BY b.booking_date, b.start_time, b.id
                """, BOOKING, today);
    }

    Optional<Booking> find(long id) {
        return jdbc.query(SELECT_BOOKINGS + "WHERE b.id = ?", BOOKING, id).stream().findFirst();
    }

    boolean lockBooking(long id) {
        return !jdbc.queryForList("SELECT id FROM bookings WHERE id = ? FOR UPDATE", Long.class, id).isEmpty();
    }

    boolean overlaps(BookingForm form, long excludedId) {
        Integer total = jdbc.queryForObject("""
                SELECT COUNT(*) FROM bookings
                WHERE room_id = ? AND booking_date = ? AND id <> ?
                  AND start_time < ? AND end_time > ?
                """, Integer.class, form.roomId(), form.date(), excludedId, form.endTime(), form.startTime());
        return total != null && total > 0;
    }

    void insert(BookingForm form) {
        jdbc.update("""
                INSERT INTO bookings (room_id, group_name, attendee_count, booking_date, start_time, end_time)
                VALUES (?, ?, ?, ?, ?, ?)
                """, form.roomId(), form.groupName().strip(), form.attendeeCount(),
                form.date(), form.startTime(), form.endTime());
    }

    void update(long id, BookingForm form) {
        jdbc.update("""
                UPDATE bookings SET room_id = ?, group_name = ?, attendee_count = ?,
                       booking_date = ?, start_time = ?, end_time = ?
                WHERE id = ?
                """, form.roomId(), form.groupName().strip(), form.attendeeCount(),
                form.date(), form.startTime(), form.endTime(), id);
    }

    boolean delete(long id) {
        return jdbc.update("DELETE FROM bookings WHERE id = ?", id) > 0;
    }
}
