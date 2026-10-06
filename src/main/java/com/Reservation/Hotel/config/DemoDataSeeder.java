package com.Reservation.Hotel.config;

import com.Reservation.Hotel.model.Hotel;
import com.Reservation.Hotel.model.Room;
import com.Reservation.Hotel.model.StaffMember;
import com.Reservation.Hotel.repository.HotelRepository;
import com.Reservation.Hotel.repository.RoomRepository;
import com.Reservation.Hotel.repository.StaffRepository;
import com.Reservation.Hotel.service.HotelImageStorageService;
import com.Reservation.Hotel.service.RoomImageStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Demo hotels for presentations: six approved properties around Sri Lanka, owned by the demo
 * "manager" account, with rooms and photos (copied from static/images/stays into ./uploads).
 * Each hotel also gets a small demo staff team. Runs only when there are no hotels at all;
 * disable with app.demo-data=false (DEMO_DATA=false).
 * No reviews or bookings are invented - those come from real use of the system.
 */
@Component
@Order(2)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private record RoomSpec(String number, String type, double price, int guests, int beds, String bedType, String photo) {}

    private record HotelSpec(String name, String location, String description, String amenities, String phone,
                             List<String> photos, List<RoomSpec> rooms) {}

    private static final List<HotelSpec> HOTELS = List.of(
            new HotelSpec("Lagoon Breeze Villa", "Galle",
                    "Colonial-style villa a short walk from Galle Fort, with an ocean-facing pool and sunset terrace.",
                    "Free WiFi,Swimming Pool,Beach Access,Restaurant,Air Conditioning,24/7 Front Desk", "+94 91 222 3344",
                    List.of("sunset-pool", "white-villa", "balcony-ocean-view"),
                    List.of(new RoomSpec("101", "Deluxe Ocean View", 140, 2, 1, "King", "balcony-ocean-view"),
                            new RoomSpec("102", "Garden Twin", 110, 2, 2, "Single", "white-villa"),
                            new RoomSpec("201", "Family Suite", 220, 4, 2, "Queen", "sunset-pool"))),
            new HotelSpec("Palm Cove Resort", "Mirissa",
                    "Beachfront resort on Mirissa bay - whale-watching trips, cabanas on the sand and a spa.",
                    "Free WiFi,Swimming Pool,Spa & Wellness,Rooftop Bar,Beach Access,Room Service", "+94 41 225 6677",
                    List.of("beach-deck", "palm-pool-villa", "beach-resort-lawn"),
                    List.of(new RoomSpec("11", "Beach Cabana", 120, 2, 1, "Queen", "beach-deck"),
                            new RoomSpec("12", "Pool Villa", 190, 3, 1, "King", "palm-pool-villa"),
                            new RoomSpec("21", "Family Bungalow", 210, 5, 3, "Double", "beach-resort-lawn"))),
            new HotelSpec("Misty Hills Retreat", "Ella",
                    "Tea-country hideaway with valley views, hiking trails to Little Adam's Peak and home-cooked curries.",
                    "Free WiFi,Restaurant,Garden,Free Parking,Laundry Service", "+94 57 222 8899",
                    List.of("hillside-terrace", "infinity-pool-sunset"),
                    List.of(new RoomSpec("A1", "Valley View Double", 95, 2, 1, "Double", "hillside-terrace"),
                            new RoomSpec("A2", "Infinity Pool Suite", 175, 2, 1, "King", "infinity-pool-sunset"))),
            new HotelSpec("Lion Rock Lodge", "Sigiriya",
                    "Jungle lodge with a pool facing the Sigiriya rock fortress; safaris and village tours arranged.",
                    "Free WiFi,Swimming Pool,Airport Shuttle,Restaurant,Garden,Concierge", "+94 66 228 1122",
                    List.of("rock-view-pool", "resort-garden-pool"),
                    List.of(new RoomSpec("L1", "Rock View Chalet", 110, 2, 1, "Queen", "rock-view-pool"),
                            new RoomSpec("L2", "Garden Family Room", 160, 4, 2, "Double", "resort-garden-pool"))),
            new HotelSpec("Grand Tea Country Hotel", "Nuwara Eliya",
                    "Heritage hotel in 'Little England' - fireplaces, high tea on the lawn and Gregory Lake nearby.",
                    "Free WiFi,Restaurant,Room Service,Garden,Conference Hall,Free Parking", "+94 52 222 4455",
                    List.of("hill-country-hotel", "lakeside-dining"),
                    List.of(new RoomSpec("301", "Heritage Double", 160, 2, 1, "Double", "hill-country-hotel"),
                            new RoomSpec("302", "Colonial Suite", 240, 3, 1, "King", "lakeside-dining"))),
            new HotelSpec("Surf Point Cabanas", "Arugam Bay",
                    "Laid-back cabanas steps from the point break, with surf lessons, board hire and a deck pool.",
                    "Free WiFi,Beach Access,Free Parking,Swimming Pool", "+94 63 224 7788",
                    List.of("surf-beach", "deck-infinity-pool", "ocean-infinity-pool"),
                    List.of(new RoomSpec("S1", "Surf Cabana", 70, 2, 1, "Double", "surf-beach"),
                            new RoomSpec("S2", "Ocean Deck Room", 105, 2, 1, "King", "deck-infinity-pool")))
    );

    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final StaffRepository staffRepository;
    private final HotelImageStorageService hotelImages;
    private final RoomImageStorageService roomImages;

    @Value("${app.demo-data:true}")
    private boolean enabled;

    public DemoDataSeeder(HotelRepository hotelRepository, RoomRepository roomRepository, StaffRepository staffRepository,
                          HotelImageStorageService hotelImages, RoomImageStorageService roomImages) {
        this.staffRepository = staffRepository;
        this.hotelRepository = hotelRepository;
        this.roomRepository = roomRepository;
        this.hotelImages = hotelImages;
        this.roomImages = roomImages;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!enabled || hotelRepository.count() > 0) return;
        try {
            for (HotelSpec spec : HOTELS) {
                Hotel hotel = new Hotel(spec.name(), spec.location(), Hotel.APPROVED, spec.description(), spec.amenities());
                hotel.setManagerUsername("manager");
                hotel.setContactPhone(spec.phone());
                hotel.setContactEmail("reservations@" + spec.name().toLowerCase().replaceAll("[^a-z]", "") + ".lk");
                hotel.setCreatedAt(LocalDateTime.now());
                List<String> paths = new ArrayList<>();
                for (String photo : spec.photos()) paths.add(hotelImages.storeJpeg(photo(photo)));
                hotel.setImagePaths(paths);
                hotelRepository.save(hotel);

                for (RoomSpec r : spec.rooms()) {
                    Room room = new Room(r.number(), r.type(), r.price(), true, hotel);
                    room.setMaxGuests(r.guests());
                    room.setBedCount(r.beds());
                    room.setBedType(r.bedType());
                    room.setImagePaths(new ArrayList<>(List.of(roomImages.storeJpeg(photo(r.photo())))));
                    roomRepository.save(room);
                }
                seedStaff(hotel, spec.name());
            }
            log.info("Demo data: created {} hotels (set DEMO_DATA=false to disable)", HOTELS.size());
        } catch (IOException e) {
            log.warn("Demo data could not be created: {}", e.getMessage());
        }
    }

    /** A small demo team per hotel so the staff-management page has content. */
    private void seedStaff(Hotel hotel, String hotelName) {
        String domain = hotelName.toLowerCase().replaceAll("[^a-z]", "") + ".lk";
        String[][] team = {
                {"Front Desk", "MORNING", "Kasun Perera"},
                {"Chef", "EVENING", "Dilani Fernando"},
                {"Housekeeping", "ROTATING", "Saman Kumara"}
        };
        int i = 0;
        for (String[] t : team) {
            StaffMember s = new StaffMember();
            s.setHotel(hotel);
            s.setRole(t[0]);
            s.setShift(t[1]);
            s.setFullName(t[2]);
            s.setEmail(t[2].split(" ")[0].toLowerCase() + "@" + domain);
            s.setStartDate(LocalDate.now().minusMonths(6L + 7L * i++));
            s.setActive(true);
            staffRepository.save(s);
        }
    }

    private static byte[] photo(String name) throws IOException {
        try (InputStream in = new ClassPathResource("static/images/stays/" + name + ".jpg").getInputStream()) {
            return in.readAllBytes();
        }
    }
}
