package com.Reservation.Hotel;

import com.Reservation.Hotel.model.Booking;
import com.Reservation.Hotel.model.Hotel;
import com.Reservation.Hotel.model.Review;
import com.Reservation.Hotel.model.Room;
import com.Reservation.Hotel.repository.AppUserRepository;
import com.Reservation.Hotel.repository.BookingRepository;
import com.Reservation.Hotel.repository.HotelRepository;
import com.Reservation.Hotel.repository.ReviewRepository;
import com.Reservation.Hotel.repository.RoomRepository;
import com.Reservation.Hotel.service.RoomService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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
    @Autowired ReviewRepository reviewRepository;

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
        mvc.perform(get("/admin/dashboard")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("System health")));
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
                        .param("securityQuestion", "In which city were you born?").param("securityAnswer", "Galle")
                        .param("acceptPrivacy", "true"))
                .andExpect(redirectedUrl("/login"));
        var jane = userRepository.findByUsernameIgnoreCase("jane").orElseThrow();
        assertNotEquals("travel123", jane.getPassword(), "password is hashed");
        assertEquals("USER", jane.getRole());
        assertFalse(jane.isPromoAlerts(), "promotional emails are opt-in");
    }

    @Test
    void registrationNeedsPrivacyConsent() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("role", "USER").param("fullName", "No Consent").param("username", "noconsent")
                        .param("email", "nc@example.com")
                        .param("password", "travel123").param("confirmPassword", "travel123")
                        .param("securityQuestion", "In which city were you born?").param("securityAnswer", "x"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("accept the privacy notice")));
        assertFalse(userRepository.existsByUsernameIgnoreCase("noconsent"));

        mvc.perform(post("/register").with(csrf())
                        .param("role", "USER").param("fullName", "Deal Lover").param("username", "deals")
                        .param("email", "deals@example.com")
                        .param("password", "travel123").param("confirmPassword", "travel123")
                        .param("securityQuestion", "In which city were you born?").param("securityAnswer", "x")
                        .param("acceptPrivacy", "true").param("promoAlerts", "true"))
                .andExpect(redirectedUrl("/login"));
        assertTrue(userRepository.findByUsernameIgnoreCase("deals").orElseThrow().isPromoAlerts());

        mvc.perform(get("/privacy")).andExpect(status().isOk());
    }

    @Test
    void registrationCannotCreateAdmins() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("role", "ADMIN").param("fullName", "Mallory").param("username", "mallory")
                        .param("email", "m@example.com")
                        .param("password", "travel123").param("confirmPassword", "travel123")
                        .param("securityQuestion", "In which city were you born?").param("securityAnswer", "x")
                        .param("acceptPrivacy", "true"))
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

    // ---------------- payment receipts are private ----------------

    @Test
    void receiptsAreOnlyVisibleToGuestHotelManagerAndAdmin() throws Exception {
        Hotel hotel = new Hotel("Receipt Resort", "Galle", Hotel.APPROVED, "test", "Free WiFi");
        hotel.setManagerUsername("manager");
        hotelRepository.save(hotel);
        Room room = new Room("R1", "Deluxe", 100.0, true, hotel);
        roomRepository.save(room);

        java.nio.file.Path dir = java.nio.file.Paths.get("uploads", "receipts");
        java.nio.file.Files.createDirectories(dir);
        java.nio.file.Path file = dir.resolve("test-" + java.util.UUID.randomUUID() + ".pdf");
        java.nio.file.Files.writeString(file, "%PDF-1.4 test receipt");
        try {
            Booking b = new Booking();
            b.setHotel(hotel);
            b.setRoom(room);
            b.setUsername("user");
            b.setCheckInDate(LocalDate.now().plusDays(5));
            b.setCheckOutDate(LocalDate.now().plusDays(6));
            b.setStatus("PENDING");
            b.setReceiptImagePath("/uploads/receipts/" + file.getFileName());
            bookingRepository.save(b);
            String url = "/bookings/" + b.getId() + "/receipt-file";

            mvc.perform(get(url).with(user("user").roles("USER"))).andExpect(status().isOk())
                    .andExpect(content().contentType("application/pdf"));
            mvc.perform(get(url).with(user("manager").roles("MANAGER"))).andExpect(status().isOk());
            mvc.perform(get(url).with(user("admin").roles("ADMIN"))).andExpect(status().isOk());

            mvc.perform(get(url).with(user("someoneelse").roles("USER"))).andExpect(status().isForbidden());
            mvc.perform(get(url).with(user("othermanager").roles("MANAGER"))).andExpect(status().isForbidden());
            mvc.perform(get(url)).andExpect(status().is3xxRedirection()); // not logged in -> login page

            // The old direct URL no longer works for anyone
            mvc.perform(get(b.getReceiptImagePath()).with(user("user").roles("USER"))).andExpect(status().isForbidden());
        } finally {
            java.nio.file.Files.deleteIfExists(file);
        }
    }

    // ---------------- reviews (T-14.2: paginate reviews per hotel) ----------------

    @Test
    void hotelReviewsArePaginated() throws Exception {
        Hotel hotel = new Hotel("Review Lodge", "Ella", Hotel.APPROVED, "test", "Free WiFi");
        hotel.setManagerUsername("manager");
        hotelRepository.save(hotel);
        for (int i = 1; i <= 7; i++) {
            Review r = new Review();
            r.setHotel(hotel);
            r.setUsername("user");
            r.setRating(5);
            r.setTitle("Stay number " + i);
            r.setCreatedAt(LocalDateTime.now().minusDays(10 - i)); // newest = 7
            reviewRepository.save(r);
        }

        mvc.perform(get("/hotels/" + hotel.getId())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Stay number 7")))
                .andExpect(content().string(containsString("Stay number 3")))
                .andExpect(content().string(not(containsString("Stay number 2"))))
                .andExpect(content().string(containsString("reviewPage=2")))
                .andExpect(content().string(containsString("7 verified reviews")));

        mvc.perform(get("/hotels/" + hotel.getId()).param("reviewPage", "2")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Stay number 1")))
                .andExpect(content().string(not(containsString("Stay number 7"))));

        // Out-of-range pages are clamped instead of failing
        mvc.perform(get("/hotels/" + hotel.getId()).param("reviewPage", "99")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Stay number 1")));
    }
}
