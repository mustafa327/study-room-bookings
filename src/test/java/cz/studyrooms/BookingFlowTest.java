package cz.studyrooms;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${BOOKING_TEST_URL:jdbc:h2:mem:booking-flow;DB_CLOSE_DELAY=-1}",
        "spring.datasource.username=${BOOKING_TEST_USER:sa}",
        "spring.datasource.password=${BOOKING_TEST_PASSWORD:}",
        "spring.security.user.password=booking-flow-test-only"
})
@AutoConfigureMockMvc
class BookingFlowTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired BookingService service;
    private LocalDate date;

    @BeforeEach
    void reset() {
        jdbc.update("DELETE FROM bookings");
        date = service.today().plusDays(1);
    }

    @Test
    void scheduleRequiresSignInAndValidCredentials() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Staff sign in")));
        mvc.perform(formLogin().user("librarian").password("wrong"))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin().user("librarian").password("booking-flow-test-only"))
                .andExpect(authenticated().withUsername("librarian"));
    }

    @Test
    @WithMockUser
    void createReadEditAndDeleteBooking() throws Exception {
        mvc.perform(get("/bookings/new").param("room", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("bookingForm",
                        new BookingForm(2L, "", 1, service.today(), null, null)))
                .andExpect(content().string(containsString("selected=\"selected\"")));
        mvc.perform(submit("/bookings", "Databases <Lab>", "2", "6", "10:00", "11:00"))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("notice", "Booking created."));
        long id = jdbc.queryForObject("SELECT id FROM bookings", Long.class);
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Databases &lt;Lab&gt;")))
                .andExpect(content().string(containsString("10:00–11:00")));
        mvc.perform(get("/bookings/" + id + "/edit"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"10:00\"")));
        mvc.perform(submit("/bookings/" + id, "SQL practice", "2", "5", "10:30", "11:30"))
                .andExpect(redirectedUrl("/"));
        assertThat(service.find(id).groupName()).isEqualTo("SQL practice");
        mvc.perform(get("/bookings/" + id + "/delete"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Keep booking")));
        assertThat(total()).isEqualTo(1);
        mvc.perform(post("/bookings/" + id + "/delete").with(csrf()))
                .andExpect(redirectedUrl("/"));
        assertThat(total()).isZero();
        mvc.perform(get("/bookings/" + id + "/edit")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void rejectingOverlapsStillAllowsAdjacentSlotsAndDifferentRooms() throws Exception {
        mvc.perform(submit("/bookings", "First group", "1", "3", "10:00", "11:00"))
                .andExpect(redirectedUrl("/"));
        mvc.perform(submit("/bookings", "Clash", "1", "3", "10:30", "11:30"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("already has a booking")));
        mvc.perform(submit("/bookings", "Next group", "1", "4", "11:00", "12:00"))
                .andExpect(redirectedUrl("/"));
        mvc.perform(submit("/bookings", "Different room", "2", "4", "10:00", "11:00"))
                .andExpect(redirectedUrl("/"));
        assertThat(total()).isEqualTo(3);
    }

    @Test
    @WithMockUser
    void rejectsInvalidInputAndMissingCsrf() throws Exception {
        mvc.perform(submit("/bookings", "", "1", "3", "10:00", "11:00"))
                .andExpect(content().string(containsString("Enter a group name.")));
        mvc.perform(submit("/bookings", "Large group", "1", "5", "10:00", "11:00"))
                .andExpect(content().string(containsString("Room A has 4 seats.")));
        mvc.perform(submit("/bookings", "Missing room", "99", "2", "10:00", "11:00"))
                .andExpect(content().string(containsString("Choose a room from the list.")));
        mvc.perform(submit("/bookings", "Reverse time", "1", "2", "11:00", "10:00"))
                .andExpect(content().string(containsString("End time must be after start time.")));
        mvc.perform(submit("/bookings", "Early", "1", "2", "07:00", "08:00"))
                .andExpect(content().string(containsString("08:00 and 20:00")));
        mvc.perform(post("/bookings").with(csrf()).param("roomId", "1").param("groupName", "Yesterday")
                        .param("attendeeCount", "2").param("date", service.today().minusDays(1).toString())
                        .param("startTime", "10:00").param("endTime", "11:00"))
                .andExpect(content().string(containsString("Choose today or a future date.")));
        mvc.perform(post("/bookings")).andExpect(status().isForbidden());
        assertThat(total()).isZero();
    }

    @Test
    @WithMockUser
    void pastBookingsAppearInHistory() throws Exception {
        jdbc.update("""
                INSERT INTO bookings (room_id, group_name, attendee_count, booking_date, start_time, end_time)
                VALUES (1, 'Yesterday group', 2, ?, ?, ?)
                """, service.today().minusDays(1), LocalTime.of(10, 0), LocalTime.of(11, 0));
        mvc.perform(get("/")).andExpect(content().string(not(containsString("Yesterday group"))));
        mvc.perform(get("/").param("past", "true"))
                .andExpect(content().string(containsString("Yesterday group")));
    }

    @Test
    void concurrentRequestsCannotReserveTheSameRoomAndTime() throws Exception {
        BookingForm form = new BookingForm(1L, "Simultaneous booking", 2, date,
                LocalTime.of(10, 0), LocalTime.of(11, 0));
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> tryToBook(start, form));
            var second = pool.submit(() -> tryToBook(start, form));
            start.countDown();
            assertThat(first.get(8, TimeUnit.SECONDS)).isNotEqualTo(second.get(8, TimeUnit.SECONDS));
        }
        assertThat(total()).isEqualTo(1);
    }

    private boolean tryToBook(CountDownLatch start, BookingForm form) throws InterruptedException {
        start.await();
        try {
            service.create(form);
            return true;
        } catch (BookingService.RuleViolation violation) {
            assertThat(violation.getMessage()).contains("already has a booking");
            return false;
        }
    }

    private MockHttpServletRequestBuilder submit(String path, String group, String room,
                                                 String size, String start, String end) {
        return post(path).with(csrf())
                .param("roomId", room)
                .param("groupName", group)
                .param("attendeeCount", size)
                .param("date", date.toString())
                .param("startTime", start)
                .param("endTime", end);
    }

    private int total() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM bookings", Integer.class);
    }
}
