# Diagrams

Diagrams are written in [Mermaid](https://mermaid.js.org). They render on GitHub, in IntelliJ (Mermaid
plugin) and at https://mermaid.live - paste a block there and export a PNG/SVG for the report.
They are generated from the current code, so they match what the system actually does.

---

## 1. ER diagram (database)

Tables are created by Hibernate from the `model/` entities. Solid lines are real foreign keys.
Users are linked to their data by **username** (a logical link, not a foreign key), so deleting a user
keeps their booking and review history.

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar username UK
        varchar password "BCrypt hash"
        varchar full_name
        varchar email UK
        varchar phone
        varchar role "USER | MANAGER | AGENT | ADMIN"
        bit enabled
        varchar security_question
        varchar security_answer "BCrypt hash"
        bit promo_alerts
        datetime created_at
        datetime last_login_at
    }
    HOTELS {
        bigint id PK
        varchar name
        varchar location
        varchar status "PENDING | APPROVED | REJECTED | REMOVED"
        varchar status_note
        varchar manager_username "-> users.username"
        varchar contact_phone
        varchar contact_email
        varchar description
        varchar amenities "comma separated"
        datetime created_at
    }
    HOTEL_IMAGES {
        bigint hotel_id FK
        varchar image_path
    }
    ROOMS {
        bigint id PK
        bigint hotel_id FK
        varchar room_number
        varchar room_type
        double price
        bit available
        int max_guests
        int bed_count
        varchar bed_type
    }
    ROOM_IMAGES {
        bigint room_id FK
        varchar image_path
    }
    BOOKINGS {
        bigint id PK
        bigint hotel_id FK
        bigint room_id FK
        varchar username "-> users.username"
        varchar reference UK
        varchar group_reference
        date check_in_date
        date check_out_date
        int adults
        int children
        double original_amount
        double discount_amount
        double final_amount
        varchar promo_code
        varchar applied_discount
        double amount_paid
        double balance_due
        varchar status
        varchar refund_id
        bit room_released
    }
    REVIEWS {
        bigint id PK
        bigint hotel_id FK
        bigint booking_id FK "unique"
        varchar username
        int rating "1-5"
        varchar title
        varchar comment
        varchar manager_reply
        bit hidden
    }
    INQUIRIES {
        bigint id PK
        bigint hotel_id FK "null = platform support"
        varchar ticket_number
        varchar created_with_username
        varchar subject
        varchar message
        varchar priority "HIGH | MEDIUM | LOW"
        varchar target_role
        varchar status "PENDING | RESOLVED | IGNORED"
        varchar response
    }
    PROMOTIONS {
        bigint id PK
        bigint hotel_id FK "null = all hotels"
        varchar type "COUPON | DISCOUNT"
        varchar code
        double discount_percentage
        bit active
        datetime valid_from
        datetime valid_until
        varchar terms
    }
    ATTRACTIONS {
        bigint id PK
        bigint hotel_id FK "optional"
        varchar name
        varchar category
        varchar city
        double estimated_cost
        double distance_km
        varchar created_by
    }
    AGENT_PROFILES {
        bigint id PK
        varchar username "-> users.username"
        varchar agency_name
        varchar status "PENDING | NEEDS_INFO | APPROVED"
        int completed_jobs
        int reward_points
        double ranking_score
    }
    ITINERARY_PLANS {
        bigint id PK
        bigint agent_profile_id FK
        varchar title
        int duration_days
        double estimated_cost
    }
    VACATION_REQUESTS {
        bigint id PK
        bigint agent_id FK
        varchar user_username
        varchar status "PENDING_PROPOSAL | PROPOSED | RE_REQUESTED | ACCEPTED | REJECTED"
        date travel_start
        date travel_end
        int travellers
        double budget
        varchar booking_reference
    }
    ITINERARY_REVISIONS {
        bigint id PK
        bigint request_id FK
        int version
        varchar plan
        double price
        varchar change_note
    }
    ITINERARY_REVISION_ATTRACTIONS {
        bigint revision_id FK
        bigint attraction_id FK
    }
    HOTEL_STAFF {
        bigint id PK
        bigint hotel_id FK
        varchar full_name
        varchar role
        varchar email "encrypted"
        varchar phone "encrypted"
        varchar shift
        date start_date
        bit active
    }
    PAYMENTS {
        bigint id PK
        varchar transaction_id UK
        varchar username
        varchar booking_references
        double amount
        varchar card_brand
        varchar card_last4
        varchar card_holder "encrypted"
        varchar status "SUCCEEDED | DECLINED"
    }
    NOTIFICATIONS {
        bigint id PK
        varchar username
        varchar title
        varchar message
        varchar link
        bit read_flag
    }
    ACTIVITY_LOG {
        bigint id PK
        varchar actor
        varchar action
        varchar details
        datetime created_at
    }

    HOTELS ||--o{ HOTEL_IMAGES : has
    HOTELS ||--o{ ROOMS : has
    HOTELS ||--o{ HOTEL_STAFF : employs
    ROOMS ||--o{ ROOM_IMAGES : has
    HOTELS ||--o{ BOOKINGS : receives
    ROOMS ||--o{ BOOKINGS : "booked in"
    HOTELS ||--o{ REVIEWS : "is reviewed in"
    BOOKINGS ||--o| REVIEWS : "reviewed by"
    HOTELS |o--o{ INQUIRIES : "asked about"
    HOTELS |o--o{ PROMOTIONS : "offers"
    HOTELS |o--o{ ATTRACTIONS : "near"
    AGENT_PROFILES ||--o{ ITINERARY_PLANS : publishes
    AGENT_PROFILES ||--o{ VACATION_REQUESTS : receives
    VACATION_REQUESTS ||--o{ ITINERARY_REVISIONS : "has versions"
    ITINERARY_REVISIONS ||--o{ ITINERARY_REVISION_ATTRACTIONS : recommends
    ATTRACTIONS ||--o{ ITINERARY_REVISION_ATTRACTIONS : "recommended in"
```

---

## 2. Class diagram (domain model)

```mermaid
classDiagram
    direction LR
    class AppUser {
        Long id
        String username
        String fullName
        String email
        String role
        boolean enabled
        boolean promoAlerts
        +getRoleLabel() String
    }
    class Hotel {
        Long id
        String name
        String location
        String status
        String managerUsername
        List~String~ imagePaths
        +isApproved() boolean
        +getFromPrice() Double
        +getAmenityList() List~String~
    }
    class Room {
        Long id
        String roomNumber
        String roomType
        Double price
        boolean available
        Integer maxGuests
        +getBedSummary() String
    }
    class Booking {
        Long id
        String reference
        String groupReference
        LocalDate checkInDate
        LocalDate checkOutDate
        double finalAmount
        double amountPaid
        String appliedDiscount
        String status
        +isRoomHeld() boolean
        +getGuestSummary() String
    }
    class Review {
        int rating
        String title
        String comment
        String managerReply
        boolean hidden
    }
    class Inquiry {
        String ticketNumber
        String subject
        String priority
        String status
        String response
    }
    class Promotion {
        PromotionType type
        String code
        Double discountPercentage
        LocalDateTime validUntil
        +getScopeLabel() String
    }
    class Attraction {
        String name
        String category
        String city
        Double estimatedCost
        Double distanceKm
        +isFree() boolean
    }
    class AgentProfile {
        String agencyName
        String status
        int completedJobs
        int rewardPoints
        double rankingScore
    }
    class ItineraryPlan {
        String title
        int durationDays
        double estimatedCost
    }
    class VacationRequest {
        String status
        LocalDate travelStart
        LocalDate travelEnd
        Integer travellers
        +getCurrentRevision() ItineraryRevision
        +isOpenForProposal() boolean
    }
    class ItineraryRevision {
        int version
        String plan
        double price
        String changeNote
    }
    class Notification {
        String username
        String title
        boolean readFlag
    }
    class ActivityLog {
        String actor
        String action
        String details
    }

    Hotel "1" *-- "0..*" Room
    Hotel "1" o-- "0..*" Booking
    Room "1" o-- "0..*" Booking
    Booking "1" -- "0..1" Review
    Hotel "1" o-- "0..*" Review
    Hotel "0..1" -- "0..*" Inquiry
    Hotel "0..1" -- "0..*" Promotion
    Hotel "0..1" -- "0..*" Attraction
    AgentProfile "1" *-- "0..*" ItineraryPlan
    AgentProfile "1" -- "0..*" VacationRequest
    VacationRequest "1" *-- "1..*" ItineraryRevision
    ItineraryRevision "0..*" -- "0..*" Attraction
    AppUser ..> Hotel : manages (managerUsername)
    AppUser ..> Booking : makes (username)
    AppUser ..> Notification : receives
```

---

## 3. Class diagram (design patterns)

```mermaid
classDiagram
    direction TB
    class DiscountStrategy {
        <<interface>>
        +evaluate(Booking) Optional~AppliedDiscount~
    }
    class CouponDiscountStrategy
    class StandardDiscountStrategy
    class PricingService {
        -List~DiscountStrategy~ strategies
        +bestDiscount(Booking) AppliedDiscount
    }
    class BookingService {
        +recalculatePricingForEdit(Booking, Room)
    }
    DiscountStrategy <|.. CouponDiscountStrategy
    DiscountStrategy <|.. StandardDiscountStrategy
    PricingService o-- DiscountStrategy : Strategy
    BookingService --> PricingService

    class BookingEvent {
        <<record>>
        List~Booking~ bookings
        Type type
        String actor
    }
    class HotelEvent {
        <<record>>
    }
    class ReviewEvent {
        <<record>>
    }
    class ApplicationEventPublisher {
        <<Spring>>
        +publishEvent(Object)
    }
    class NotificationListener {
        +onBooking(BookingEvent)
        +onHotel(HotelEvent)
        +onReview(ReviewEvent)
    }
    class AuditLogListener {
        +onBooking(BookingEvent)
        +onHotel(HotelEvent)
        +onReview(ReviewEvent)
    }
    class BookingController
    class HotelService
    class ReviewService
    BookingController --> ApplicationEventPublisher : publishes BookingEvent
    HotelService --> ApplicationEventPublisher : publishes HotelEvent
    ReviewService --> ApplicationEventPublisher : publishes ReviewEvent
    ApplicationEventPublisher ..> NotificationListener : Observer
    ApplicationEventPublisher ..> AuditLogListener : Observer

    class ImageStorageService {
        <<abstract>>
        #folder()* String
        +maxImages()* int
        #itemName()* String
        +validate(files, kept) String
        +store(files) List~String~
        +delete(path)
    }
    class HotelImageStorageService
    class RoomImageStorageService
    ImageStorageService <|-- HotelImageStorageService : Template Method
    ImageStorageService <|-- RoomImageStorageService : Template Method
```

---

## 4. Booking status (state diagram)

```mermaid
stateDiagram-v2
    [*] --> PENDING : guest submits (BookingEvent CREATED)
    PENDING --> APPROVED : manager approves (no date overlap)
    PENDING --> REFUND_PENDING : manager rejects
    PENDING --> CANCELLED : guest / manager cancels (nothing paid)
    APPROVED --> PENDING : guest edits to a dearer stay (top-up needed)
    APPROVED --> REFUND_PENDING : rejected / cancelled after payment / cheaper edit
    REFUND_PENDING --> REFUND_COMPLETED : manager pays refund
    REFUND_COMPLETED --> REFUND_ACCEPTED : guest confirms
    CANCELLED --> [*]
    REFUND_ACCEPTED --> [*]
    APPROVED --> [*] : stay completed (guest can review)
```
