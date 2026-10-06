# Hotel Reservation System – Upgrade Roadmap

Source documents: `SE Proposal Report Update.pdf` (functional requirements),
`Agile framework report.pdf` (product backlog PBI-01 … PBI-24, sprint plan) and
`SE2030_Group Project Specification.pdf` (marking rubric - phases 9-12).

Each phase compiles and runs on its own. The status column is updated as phases finish.

| Phase | Theme | Backlog items | Status |
|-------|-------|---------------|--------|
| 1 | User accounts & authentication | PBI-09, PBI-10, PBI-12, PBI-15, minor fn: login/logout, password reset, profile | Done |
| 2 | Hotel & room management (ownership, approval, safe removal, hotel detail page) | PBI-13, PBI-16, PBI-17 | Done |
| 3 | Search & booking (price/facility/date search, date-based availability, multi-room, references, real coupons, emails) | PBI-01, PBI-02, PBI-05, PBI-06, PBI-18 | Done |
| 4 | Reviews, inquiries & in-app notifications | PBI-08, PBI-11, PBI-20 | Done |
| 5 | Itinerary & local experiences (attractions, versioned proposals, agent public profile) | PBI-03, PBI-07, PBI-21, PBI-22, PBI-23, PBI-24 | Done |
| 6 | Promotions (hotel-scoped offers, emailed coupons, promo alerts) | PBI-04, PBI-19 | Done |
| 7 | Admin dashboard, activity log & reports | PBI-14 | Done |
| 8 | Quality: error pages, tests, README | NFR: reliability, usability, security | Done |
| 9 | Design patterns integrated in the code (Strategy, Observer, Template Method) | Spec: "Application of minimum 1 design pattern" (5 marks) | Done |
| 10 | CRUD & input-validation audit across every module | Spec: "CRUD Operations & Input Validation" (12 marks) | Done |
| 11 | Report support: design-pattern write-up, class & ER diagrams | Spec: Design document / final report | Done |
| 12 | Final verification and test-data cleanup | Spec: "Integration & Stability" (10 marks) | Done |
| 13 | Full proposal fit: online payment, hotel staff, travel preferences, activities on bookings, data protection | Proposal gaps | Done |

## Phase 1 – User accounts & authentication
- `AppUser` entity stored in MySQL (BCrypt passwords, role, enabled flag, security question).
- Registration for Tourist / Hotel Manager / Travel Agent. Admins are seeded, not self-registered.
- Custom login page; role-based landing page after login.
- Forgot password using the user's security question (as specified in T-03.2/T-03.3).
- Profile page: edit name, email, phone; change password.
- Admin user management: search, suspend/activate, delete.
- Public pages (home, hotel list, hotel rooms) can be browsed without logging in.
- Demo accounts (`user`, `manager`, `agent`, `admin` – passwords `<name>123`) are seeded on first start.

## Phase 2 – Hotel & room management
- Every hotel belongs to the manager who registered it; managers only see and edit their own hotels and rooms.
- Admin approve / reject (with reason) newly registered hotels.
- Removing a hotel never destroys booking records: open bookings are cancelled (refund pending when paid) and the hotel is hidden.
- Public hotel detail page (gallery, amenities, rooms, from-price).

## Phase 3 – Search & booking
- Search by location/name, price range, amenities, dates and guest count; sorting.
- Availability is date-based: a room is unavailable only for dates overlapping an approved booking.
- Book several rooms in one go (family traveller); bookings share a group reference.
- Human-readable booking reference (e.g. `BK-7F3A21C9`).
- Coupons validated against the Promotions table instead of hard-coded codes.
- Confirmation emails go to the guest's real email address.

## Phase 4 – Reviews, inquiries & notifications
- Guests review a hotel (1–5 stars) after a completed stay; one review per booking.
- Average rating shown on hotel lists and detail pages; managers reply to reviews.
- Inquiries are addressed to a specific hotel and routed to its manager; ticket numbers.
- In-app notification centre (navbar bell) for booking, hotel, inquiry, review and itinerary events.

## Phase 5 – Itinerary & local experiences
- Attractions (with distance and cost) linked to hotels; shown on the hotel page, sortable by distance or cost.
- Agents recommend attractions and attach them to itinerary proposals.
- Proposal revisions are versioned; the tourist sees the change history.
- Public agent profile page (bio, expertise, sample itineraries, featured experiences).
- Fixes: agents can no longer approve themselves via the profile form; per-agent performance metrics.

## Phase 6 – Promotions
- Promotions may be platform-wide (admin) or for one hotel (its manager).
- Managers/admins can email a coupon (value, terms, expiry) to opted-in tourists.
- Tourists opt in/out of promotional alerts on their profile.

## Phase 7 – Admin dashboard & reports
- KPIs: users by role, hotels by status, bookings by status, revenue, open inquiries.
- Charts for bookings and revenue per month.
- Activity log of important actions (approvals, removals, suspensions…).
- CSV export of bookings.

## Phase 8 – Quality
- Friendly error pages; no stack traces shown to users.
- Unit and web tests for the core rules (availability, pricing, access control).
- README with setup and demo accounts.

## Phase 9 - Design patterns
The final-presentation rubric gives full marks for at least two patterns that are implemented, integrated
across modules and justified with code references. Patterns are applied where they solve a real problem:
- **Strategy** - discount pricing: each discount source (coupon, standard discount) is a strategy; the
  pricing service picks the best one. New discount types plug in without touching booking code.
- **Observer** - domain events (booking created/approved/cancelled, hotel approved/removed, review posted...)
  are published once; independent listeners send notifications/emails and write the audit log.
- **Template Method** - hotel and room photo storage share one validation/storage algorithm in an abstract
  base class; subclasses only supply the folder and limits (removes duplicated code).
- (Framework-provided, explained in the write-up: Singleton beans and Dependency Injection, Repository.)

## Phase 10 - CRUD & validation audit
Every module offers create, read, update and delete in the UI, and every form is validated on the server
(bean validation + business rules) with messages shown next to the fields.

## Phase 11 - Report support
`docs/DESIGN_PATTERNS.md` (where / why / benefit with file references), `docs/DIAGRAMS.md` (class and ER
diagrams in Mermaid), CRUD/validation matrix.

## Phase 12 - Final verification
Full regression, visual check of key screens, and removal of the test records created while upgrading.

## Phase 13 - Full fit with the proposal
Closes the gaps found in the proposal review:
1. **Online card payment** ("book rooms with online payment", "secure payment processing", "confirms bookings instantly")
   - simulated payment gateway: card number (Luhn), expiry and CVV checks; only brand + last 4 digits stored
   - paying online confirms the booking instantly; bank-transfer receipts still work as before
2. **Hotel staff management** ("manage their property details, amenities, and staff") - full CRUD per hotel
3. **Travel preferences** ("personalized offers based on tourist preferences") - interests, preferred destination
   and budget on the profile; promotion alerts are targeted; "Recommended for you" on the home page
4. **Suggested activities alongside bookings** - nearby experiences shown for each upcoming stay
5. **Data protection** ("payments and personal data are encrypted") - AES-GCM encryption of personal fields at
   rest, optional HTTPS profile
