# Aura Grand Luxe - Hotel Reservation System

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F?logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-templates-005F0F?logo=thymeleaf&logoColor=white)
![Bootstrap](https://img.shields.io/badge/Bootstrap-5-7952B3?logo=bootstrap&logoColor=white)

A full-stack web application where tourists search and book hotels across Sri Lanka, hotel managers run their
properties, travel agents plan itineraries and administrators oversee the platform.

Built with Spring Boot, Spring Security, JPA/Hibernate and MySQL, with server-rendered Thymeleaf pages.
It started as a university software engineering group project (SE2030) and grew into a complete system.

---

## Highlights

- **Five user roles** (visitor, tourist, hotel manager, travel agent, administrator), each with its own dashboard and permissions
- **Date-based availability** with row-level locking, so the same room can never be double-booked, even when several guests confirm at the same moment
- **Online card payments** through a built-in demo gateway that uses the same redirect flow as real providers, including a one-time code step, simulated declines and fraud throttling
- **Multi-room bookings**, coupons and discounts, cancellations and refunds
- **Personal data encrypted at rest** with AES-256-GCM; passwords and security answers stored as BCrypt hashes
- **Admin analytics:** KPIs, charts, system health, an activity log and CSV reports
- **In-app and email notifications** driven by domain events
- **Design patterns:** Strategy (pricing), Observer (events and notifications) and Template Method (photo storage)

## Features by role

| Role | What they can do |
|------|------------------|
| **Visitor** | Browse and search hotels, read reviews, view agent profiles, register, reset password |
| **Tourist** | Search by location, price, facilities, dates and party size; book one or several rooms with a coupon or discount; pay online by card for instant confirmation (or by bank transfer); edit or cancel bookings; see things to do near each upcoming stay; review a stay; ask a hotel a question; request and refine an itinerary from a travel agent; set travel preferences for targeted offers |
| **Hotel manager** | Register hotels (approved by an admin); manage rooms, photos, pricing and staff; approve or decline bookings; handle refunds; reply to inquiries and reviews; add nearby attractions; run offers and email coupons; export bookings |
| **Travel agent** | Public profile with sample itineraries, local experience recommendations, versioned itinerary proposals, performance dashboard |
| **Administrator** | KPI dashboard and charts, system health, activity log, hotel approval and safe removal, agent verification, user suspension, review moderation, platform-wide offers, CSV reports |

## Tech stack

| Layer | Technology |
|-------|------------|
| Backend | Java 17, Spring Boot 3.3 (Web, Data JPA, Security, Validation, Mail) |
| Frontend | Thymeleaf, Bootstrap 5, vanilla JavaScript |
| Database | MySQL 8 (H2 in-memory for tests) |
| Testing | JUnit 5, Spring Boot Test, Spring Security Test |
| Build | Maven (wrapper included) |

## Getting started

### Prerequisites

- JDK 17 or newer
- MySQL 8 running on `localhost:3306`

### Setup

1. **Clone the repository**
   ```
   git clone https://github.com/d-keshara/hotel-management-system.git
   cd hotel-management-system
   ```
2. **Configure secrets.** Copy `secrets.properties.example` to `src/main/resources/secrets.properties` and fill in
   your MySQL password and an encryption key (`openssl rand -base64 32`). That file is git-ignored, so passwords and
   keys never reach GitHub. The environment variables `DB_USERNAME`, `DB_PASSWORD` and `CRYPTO_KEY` override it.
3. **Run the app**
   ```
   mvnw spring-boot:run
   ```
   Then open http://localhost:8080. The `hotel_db` schema and all tables are created automatically on first start.

### Demo accounts

These accounts are created on first start:

| Username | Password | Role |
|----------|----------|------|
| `admin` | `admin123` | Administrator |
| `manager` | `manager123` | Hotel manager |
| `agent` | `agent123` | Travel agent |
| `user` | `user123` | Tourist |

The security answer for all demo accounts is `demo`. Change these passwords before exposing the app publicly.

**Demo data:** on an empty database, six showcase hotels (Galle, Mirissa, Ella, Sigiriya, Nuwara Eliya,
Arugam Bay) with rooms and photos are created for the `manager` account, along with the coupons `SAVE10` (10%) and
`WELCOME20` (20%) and a set of well-known Sri Lankan attractions. Set `DEMO_DATA=false` to start with an empty catalogue.

### Test payments

Online payments use **AuraPay**, a built-in demo gateway. No real money moves. The guest is redirected to the hosted
payment page, enters a card, confirms a one-time code (shown on the page as a "demo bank SMS") and is redirected back
with the result.

| Card number | Result |
|-------------|--------|
| `4242 4242 4242 4242` | Success |
| `4000 0000 0000 0002` | Declined |
| `4000 0000 0000 9995` | Insufficient funds |
| `4000 0000 0000 0127` | Wrong CVV |
| `4000 0000 0000 0069` | Expired card |
| `4000 0000 0000 0119` | Bank error |

Use any future expiry date and any CVV. After 5 failed attempts in 15 minutes, checkout pauses for that user.
Only the card brand and last four digits are stored.

### Email

By default, emails are only written to the log (`app.mail.enabled=false`), so no mail server is needed.
To send real email (for example through Gmail with an app password):

```
set MAIL_ENABLED=true
set MAIL_HOST=smtp.gmail.com
set MAIL_PORT=587
set MAIL_USERNAME=you@gmail.com
set MAIL_PASSWORD=your-app-password
set MAIL_SMTP_AUTH=true
set MAIL_STARTTLS=true
```

### HTTPS

Create a development certificate once, then start the app with the `https` profile (port 8443):

```
keytool -genkeypair -alias hotel -keyalg RSA -keysize 2048 -storetype PKCS12 -keystore hotel-keystore.p12 -validity 365 -dname "CN=localhost"
set SSL_KEYSTORE_PASSWORD=<the password you chose>
mvnw spring-boot:run -Dspring-boot.run.profiles=https
```

The keystore file is git-ignored.

## Running the tests

```
mvnw test
```

Tests run against an in-memory H2 database (`src/test/resources/application.properties`) and never touch MySQL.

## Key business rules

- **Availability is date-based.** An approved booking blocks its room only for the nights it covers (check-in up to,
  but not including, check-out). Pending requests don't block a room, and approving a booking that overlaps another
  approved one is refused.
- **No double booking, even at the same instant.** Every confirmation (card payment, manager approval, or an edit that
  stays approved) locks the room's database row before re-checking for a clash. When several guests confirm the same
  room at once, exactly one succeeds and the others are not charged.
- **Multi-room bookings** share a group reference, and the party is spread over the rooms by capacity.
- **Coupons** are validated against the promotions table and can be limited to one hotel. A coupon and a standard
  discount are never combined; the better one applies.
- **Removing a hotel never deletes booking history.** Open bookings are cancelled (paid ones go to refund) and the
  guests are notified.
- **Reviews** require a completed, approved stay, with one review per booking.
- **Ownership:** managers only see and change their own hotels, rooms, bookings, inquiries and offers.

## Data protection

Personal data (phone numbers, card holder names, inquiry and trip-request contact details, staff contacts) is encrypted
in the database with AES-256-GCM, using the key from `secrets.properties` or `CRYPTO_KEY`. Keep that key safe: data
encrypted with one key can't be read with another. Existing plain-text values are encrypted automatically on start-up.

## Project structure

```
src/main/java/com/Reservation/Hotel
  config/       security, password encoder, demo data seeder, static uploads
  controller/   web controllers (one per feature area)
  dto/          form and search objects
  events/       domain events and listeners (Observer pattern)
  model/        JPA entities
  payment/      card checks, payment gateway interface, demo gateway, payment service
  pricing/      discount strategies (Strategy pattern)
  repository/   Spring Data repositories
  security/     field encryption (AES-GCM converter) and data-protection start-up tasks
  service/      business logic
src/main/resources/templates   Thymeleaf pages (fragments/ holds the shared navbar, alerts, reviews...)
uploads/                       hotel and room photos and payment receipts (created at runtime, git-ignored)
```

## Documentation

| Document | Contents |
|---|---|
| [`docs/DESIGN_PATTERNS.md`](docs/DESIGN_PATTERNS.md) | Strategy, Observer and Template Method: where they are used, why, and their benefits |
| [`docs/DIAGRAMS.md`](docs/DIAGRAMS.md) | ER, class, state, use case and activity diagrams (Mermaid) |
| [`docs/CRUD_AND_VALIDATION.md`](docs/CRUD_AND_VALIDATION.md) | CRUD matrix per module and every server-side validation rule |
| [`docs/ETHICAL_CONSIDERATIONS.md`](docs/ETHICAL_CONSIDERATIONS.md) | Data privacy, consent, fairness, accountability and accessibility |
| [`docs/REQUIREMENTS_TRACEABILITY.md`](docs/REQUIREMENTS_TRACEABILITY.md) | Each requirement, where it is implemented and how it was verified |
| [`UPGRADE_ROADMAP.md`](UPGRADE_ROADMAP.md) | The phase-by-phase plan that brought the project to its current state |

## Author

**d-keshara** ([GitHub](https://github.com/d-keshara))

Originally developed for the SE2030 Software Engineering module (group 2026-Y2-S1-MLB-B3G1-06).
