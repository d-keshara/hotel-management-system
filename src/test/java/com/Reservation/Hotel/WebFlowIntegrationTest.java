package com.Reservation.Hotel;

import com.Reservation.Hotel.model.Booking;
import com.Reservation.Hotel.model.Hotel;
import com.Reservation.Hotel.model.Room;
import com.Reservation.Hotel.repository.AppUserRepository;
import com.Reservation.Hotel.repository.BookingRepository;
import com.Reservation.Hotel.repository.HotelRepository;
import com.Reservation.Hotel.repository.RoomRepository;
import com.Reservation.Hotel.service.RoomService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Runs the whole application against an in-memory H2 database (see src/test/resources). */
@SpringBootTest
@AutoConfigureMockMvc
class WebFlowIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired HotelRepository hotelRepository;
    @Autowired RoomRepository roomRepository;
    @Autowired BookingRepository bookingRepository;
    @Autowired AppUserRepository userRepository;
    @Autowired RoomService roomService;

    // ---------------- access rules ----------------

    @Test
    void visitorsCanBrowseButNotBook() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/hotels")).andExpect(status().isOk());
        mvc.perform(get("/bookings")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/hotels/new")).andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void touristCannotReachAdminOrManagerPages() throws Exception {
        mvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
        mvc.perform(get("/admin/users")).andExpect(status().isForbidden());
        mvc.perform(get("/hotels/new")).andExpect(status().isForbidden());
        mvc.perform(get("/reports/bookings.csv")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminSeesDashboard() throws Exception {
        mvc.perform(get("/admin/dashboard")).andExpect(status().isOk());
    }

    @Test
    void demoAccountsAreSeeded() {
        for (String u : new String[]{"admin", "manager", "agent", "user"}) {
            assertTrue(userRepository.existsByUsernameIgnoreCase(u), u + " exists");
        }
    }

    // ---------------- registration ----------------

    @Test
    void registrationCreatesAccountWithHashedPassword() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("role", "USER").param("fullName", "Jane Traveller").param("username", "jane")
                        .param("email", "jane@example.com").param("phone", "")
                        .param("password", "travel123").param("confirmPassword", "travel123")
                        .param("securityQuestion", "In which city were you born?").param("securityAnswer", "Galle"))
                .andExpect(redirectedUrl("/login"));
        var jane = userRepository.findByUsernameIgnoreCase("jane").orElseThrow();
        assertNotEquals("travel123", jane.getPassword(), "password is hashed");
        assertEquals("USER", jane.getRole());
    }

    @Test
    void registrationCannotCreateAdmins() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("role", "ADMIN").param("fullName", "Mallory").param("username", "mallory")
                        .param("email", "m@example.com")
                        .param("password", "travel123").param("confirmPassword", "travel123")
                        .param("securityQuestion", "In which city were you born?").param("securityAnswer", "x"))
                .andExpect(status().isOk());   // form shown again with an error
        assertFalse(userRepository.existsByUsernameIgnoreCase("mallory"));
    }

    // ---------------- date-based availability (PBI-06) ----------------

    @Test
    void roomIsOnlyBlockedForOverlappingNights() {
        Hotel hotel = new Hotel("Overlap Inn", "Galle", Hotel.APPROVED, "test", "Free WiFi");
        hotel.setManagerUsername("manager");
        hotelRepository.save(hotel);
        Room room = new Room("1", "Deluxe", 100.0, true, hotel);
        roomRepository.save(room);

        LocalDate in = LocalDate.now().plusDays(10), out = in.plusDays(3);
        Booking b = new Booking();
        b.setHotel(hotel);
        b.setRoom(room);
        b.setUsername("user");
        b.setCheckInDate(in);
        b.setCheckOutDate(out);
        b.setStatus("APPROVED");
        bookingRepository.save(b);

        assertFalse(roomService.isRoomFree(room.getId(), in, out, null), "same dates");
        assertFalse(roomService.isRoomFree(room.getId(), in.plusDays(1), out.plusDays(1), null), "partial overlap");
        assertTrue(roomService.isRoomFree(room.getId(), out, out.plusDays(2), null), "starts on check-out day");
        assertTrue(roomService.isRoomFree(room.getId(), in.minusDays(2), in, null), "ends on check-in day");
        assertTrue(roomService.isRoomFree(room.getId(), in, out, b.getId()), "a booking does not clash with itself");

        b.setStatus("PENDING");
        bookingRepository.save(b);
        assertTrue(roomService.isRoomFree(room.getId(), in, out, null), "pending requests do not block the room");
    }
}
