package com.Reservation.Hotel.controller;

import com.Reservation.Hotel.dto.HotelSearchCriteria;
import com.Reservation.Hotel.dto.HotelSearchResult;
import com.Reservation.Hotel.model.AppUser;
import com.Reservation.Hotel.model.Attraction;
import com.Reservation.Hotel.model.Hotel;
import com.Reservation.Hotel.model.Promotion;
import com.Reservation.Hotel.service.AgentService;
import com.Reservation.Hotel.service.AttractionService;
import com.Reservation.Hotel.service.HotelService;
import com.Reservation.Hotel.service.HotelSearchService;
import com.Reservation.Hotel.service.PromotionService;
import com.Reservation.Hotel.service.ReviewService;
import com.Reservation.Hotel.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class HomeController {

    /** A destination tile on the home page. */
    public static class Destination {
        private final String name, region, tagline, image;
        private final long stays;

        public Destination(String name, String region, String tagline, String image, long stays) {
            this.name = name;
            this.region = region;
            this.tagline = tagline;
            this.image = image;
            this.stays = stays;
        }

        public String getName() { return name; }
        public String getRegion() { return region; }
        public String getTagline() { return tagline; }
        public String getImage() { return image; }
        public long getStays() { return stays; }
    }

    /** Featured destinations (name used as the search keyword) with the photo that represents them. */
    private static final List<String[]> DESTINATIONS = List.of(
            new String[]{"Galle", "Southern coast", "Dutch fort, sunsets & boutique villas", "/images/stays/sunset-pool.jpg"},
            new String[]{"Mirissa", "Southern coast", "Whale watching & palm-lined bays", "/images/stays/beach-deck.jpg"},
            new String[]{"Ella", "Hill country", "Tea hills, trails & the Nine Arch Bridge", "/images/stays/hillside-terrace.jpg"},
            new String[]{"Sigiriya", "Cultural triangle", "The Lion Rock & jungle hideaways", "/images/stays/rock-view-pool.jpg"},
            new String[]{"Nuwara Eliya", "Hill country", "Colonial charm in 'Little England'", "/images/stays/hill-country-hotel.jpg"},
            new String[]{"Arugam Bay", "East coast", "World-class surf & laid-back beaches", "/images/stays/surf-beach.jpg"}
    );

    /** Photo used behind an attraction card, by category. */
    public static final Map<String, String> CATEGORY_IMAGES = Map.of(
            "Beach", "/images/stays/beach-resort-lawn.jpg",
            "Nature", "/images/stays/hillside-terrace.jpg",
            "Culture & Heritage", "/images/stays/rock-view-pool.jpg",
            "Wildlife", "/images/stays/coast-aerial.jpg",
            "Adventure", "/images/stays/surf-beach.jpg",
            "Food & Drink", "/images/stays/local-cuisine.jpg",
            "Shopping", "/images/stays/lakeside-dining.jpg",
            "Wellness", "/images/stays/deck-infinity-pool.jpg"
    );

    private final HotelService hotelService;
    private final HotelSearchService hotelSearchService;
    private final PromotionService promotionService;
    private final AttractionService attractionService;
    private final AgentService agentService;
    private final ReviewService reviewService;
    private final UserService userService;

    public HomeController(HotelService hotelService, HotelSearchService hotelSearchService,
                          PromotionService promotionService, AttractionService attractionService,
                          AgentService agentService, ReviewService reviewService, UserService userService) {
        this.userService = userService;
        this.hotelService = hotelService;
        this.hotelSearchService = hotelSearchService;
        this.promotionService = promotionService;
        this.attractionService = attractionService;
        this.agentService = agentService;
        this.reviewService = reviewService;
    }

    /** Public landing page - anyone can browse before signing up (PBI-09). */
    @GetMapping("/")
    public String home(Authentication authentication, Model model) {
        List<Hotel> approved = hotelService.filterAndSearchHotels(Hotel.APPROVED, null);

        // Featured hotels: best rated first (same ranking as the search page)
        HotelSearchCriteria criteria = new HotelSearchCriteria();
        criteria.setSort("rating");
        List<HotelSearchResult> featured = hotelSearchService.search(criteria).stream().limit(6).collect(Collectors.toList());
        model.addAttribute("featured", featured);

        // Destinations with the number of verified stays in each
        List<Destination> destinations = DESTINATIONS.stream().map(d -> new Destination(d[0], d[1], d[2], d[3],
                approved.stream().filter(h -> h.getLocation() != null
                        && h.getLocation().toLowerCase(Locale.ROOT).contains(d[0].toLowerCase(Locale.ROOT))).count()))
                .collect(Collectors.toList());
        model.addAttribute("destinations", destinations);

        // Live numbers for the stats strip (only real figures are shown)
        long towns = approved.stream().map(h -> h.getLocation() == null ? "" : h.getLocation().split(",")[0].trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty()).distinct().count();
        List<Attraction> attractions = attractionService.all();
        model.addAttribute("hotelCount", approved.size());
        model.addAttribute("townCount", towns);
        model.addAttribute("experienceCount", attractions.size());
        model.addAttribute("agentCount", agentService.getAllApprovedAgents().size());

        // One experience per category for variety
        Map<String, Attraction> byCategory = new LinkedHashMap<>();
        for (Attraction a : attractions) byCategory.putIfAbsent(a.getCategory(), a);
        model.addAttribute("experiences", byCategory.values().stream().limit(6).collect(Collectors.toList()));
        model.addAttribute("categoryImages", CATEGORY_IMAGES);

        // Offers that are running right now
        List<Promotion> offers = new ArrayList<>(promotionService.getActiveCouponsForUser());
        offers.addAll(promotionService.getActiveDiscountsForUser());
        offers.sort(Comparator.comparing((Promotion p) -> p.getDiscountPercentage() == null ? 0 : p.getDiscountPercentage()).reversed());
        model.addAttribute("offers", offers.stream().limit(3).collect(Collectors.toList()));

        // Personal recommendations from the tourist's travel preferences (Phase 13.3)
        AppUser me = authentication == null ? null : userService.findByUsername(authentication.getName()).orElse(null);
        if (me != null && AppUser.ROLE_USER.equals(me.getRole())) {
            model.addAttribute("showPreferencePrompt", !me.hasPreferences());
            if (me.hasPreferences()) {
                String town = me.getPreferredDestination() == null ? null : me.getPreferredDestination().toLowerCase(Locale.ROOT);
                List<HotelSearchResult> recHotels = hotelSearchService.search(criteria).stream()
                        .filter(r -> town == null || (r.getHotel().getLocation() != null
                                && r.getHotel().getLocation().toLowerCase(Locale.ROOT).contains(town)))
                        .filter(r -> me.getBudgetPerNight() == null || (r.getFromPrice() != null && r.getFromPrice() <= me.getBudgetPerNight()))
                        .limit(3).collect(Collectors.toList());
                List<Attraction> recExperiences = attractions.stream()
                        .filter(a -> me.getInterestList().isEmpty() || me.getInterestList().contains(a.getCategory()))
                        .filter(a -> town == null || (a.getCity() != null && a.getCity().toLowerCase(Locale.ROOT).contains(town)))
                        .limit(3).collect(Collectors.toList());
                if (recExperiences.isEmpty() && town != null) {
                    // nothing in that town matches the interests - fall back to the interests anywhere
                    recExperiences = attractions.stream()
                            .filter(a -> me.getInterestList().contains(a.getCategory())).limit(3).collect(Collectors.toList());
                }
                model.addAttribute("recHotels", recHotels);
                model.addAttribute("recExperiences", recExperiences);
                model.addAttribute("me", me);
            }
        }

        // Real guest reviews only
        model.addAttribute("testimonials", reviewService.highlights());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("tomorrow", LocalDate.now().plusDays(1));
        return "home";
    }

    /** Where users land after logging in, depending on their role. */
    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication) {
        if (hasRole(authentication, "ROLE_ADMIN")) return "redirect:/admin/dashboard";
        if (hasRole(authentication, "ROLE_AGENT")) return "redirect:/agents/portal";
        return "redirect:/hotels";
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(role));
    }
}
