package com.Reservation.Hotel.controller;

import com.Reservation.Hotel.model.Booking;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The bookings list puts new bookings on top by default and can also be read as an upcoming-stays agenda. */
class BookingSortTest {

    private static Booking booking(long id, LocalDateTime made, LocalDate in, LocalDate out) {
        Booking b = new Booking();
        b.setId(id);
        b.setCreatedAt(made);
        b.setCheckInDate(in);
        b.setCheckOutDate(out);
        return b;
    }

    private static List<Long> ids(List<Booking> list) {
        return list.stream().map(Booking::getId).collect(Collectors.toList());
    }

    @Test
    void sortsByWhenBookedOrByUpcomingStay() {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        List<Booking> all = List.of(
                booking(1, now.minusDays(9), today.plusDays(20), today.plusDays(22)),
                booking(2, now.minusDays(1), today.plusDays(2), today.plusDays(4)),
                booking(3, null, today.minusDays(6), today.minusDays(3)),          // old row without a timestamp, stay over
                booking(4, now.minusHours(1), today.plusDays(10), today.plusDays(12)));

        assertEquals(List.of(4L, 2L, 1L, 3L), ids(BookingController.sortBookings(all, "newest")), "newest booked first");
        assertEquals(List.of(3L, 1L, 2L, 4L), ids(BookingController.sortBookings(all, "oldest")));
        assertEquals(List.of(2L, 4L, 1L, 3L), ids(BookingController.sortBookings(all, "upcoming")), "soonest stay first, past stays last");
        assertEquals(List.of(4L, 2L, 1L, 3L), ids(BookingController.sortBookings(all, "nonsense")), "unknown sort falls back to newest");
    }
}
