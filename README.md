# ParkEase

Find, book and pay for parking — your slot is reserved before you arrive.

> **Revival note:** ParkEase began as a student project in April 2025 (two
> half-finished attempts: a booking-flow app and an explore/maps app). In
> December 2026 it was revived and merged into one production-level app.
> This repository is that revival.

<!-- Screenshots: add docs/screenshots/*.png from a device/emulator run and
     reference them here. None are committed yet — no fake mockups. -->

## Features

- **Auth** — local accounts (salted SHA-256 password hashes in Room) or guest mode. No hardcoded demo login.
- **Explore** — search, filter (EV charging, price cap) and sort (rating / price / distance) seeded Delhi NCR parking lots.
- **Lot detail** — OpenStreetMap map (osmdroid, free, **no API key or billing account**), directions via the device Maps app, date/time/duration picker, live slot grid with real availability.
- **Booking** — slot held for 10 minutes during payment, fare with 18% GST, vehicle selection, double-booking prevented in the repository (and by an exclusion constraint in the optional cloud schema).
- **Payment (demo)** — simulated UPI/card checkout, clearly labelled. No gateway, no real money.
- **Ticket** — locally generated QR code (ZXing) with booking details.
- **My bookings** — upcoming/active/completed/cancelled with live countdown, extend by an hour, cancel with demo refund.
- **Vehicles, alerts, profile/settings** — saved vehicles, in-app notifications, demo-data reset.
- **Favourites, onboarding, help** — heart any lot and filter by favourites; 3-page first-launch onboarding; in-app Help & FAQ.
- **Offline-first** — everything works with no account, no network and no keys. Map tiles need network; the rest does not.

## Design

Premium mobility UI, dark-first. Deep green / near-black surfaces with a
vivid lime-to-emerald gradient, glassmorphism cards over an aurora
background, and a floating glass pill navigation bar. Light mode is the
same identity on soft mint paper; the system setting is respected.

- **Design system** (`ui/Theme.kt`, `ui/Components.kt`) — full Material 3
  colour schemes, large-radius shapes, Space Grotesk (display) + Inter
  (body) as downloadable Google Fonts with platform-font fallback, and
  reusable components: `GlassCard`, `GradientButton`, `ParkChip`,
  `StatPill`, `SlotGrid`, `CountdownRing`, Canvas empty states, shimmer
  loading, and per-lot Canvas artwork (seeded skyline/road scenes — no
  network imagery, so no image-loading library is needed).
- **Explore** — map-forward hero, floating glass search with real blur
  (Haze) once the bottom-sheet lot list scrolls beneath it, filter chips,
  lot cards with rating/distance/amenity pills.
- **Lot detail** — OpenStreetMap hero with glass controls, typical-
  occupancy chart (hand-drawn Canvas), time/duration chips, custom
  parking-bay slot grid, sticky glass booking bar.
- **Booking flow** — step indicator, fare break-up, vehicle cards, demo
  payment with a live hold-countdown ring, and a perforated QR ticket
  with notch cutouts and barcode stripes.
- **Bookings** — active-booking hero with countdown ring, status filters,
  extend/cancel dialogs. **Profile** — identity hero with stats, vehicles,
  favourite lots, settings. **Onboarding/auth/help** — animated pages,
  expandable FAQ, hand-authored Lottie pin/success animations in
  `assets/lottie/` (no network, no account).
- No emoji anywhere in the UI; all iconography is Material Icons Extended.
  Touch targets are at least 48dp and interactive elements carry
  content descriptions / button roles.

UI libraries: Haze 1.2.1 (glass blur), Lottie Compose 6.6.0,
`ui-text-google-fonts` (Compose BOM), Material Icons Extended.

## Architecture

Single-activity Jetpack Compose (Material 3) + Room, manual dependency
container (no DI framework), explicit navigation state.

```
app/src/main/java/com/krishnalatwal/parkease/
├── MainActivity.kt          # routes + bottom navigation
├── ParkEaseApplication.kt   # manual DI container, osmdroid config, seeding
├── domain/
│   ├── Pricing.kt           # fare + GST, paise arithmetic (unit-tested)
│   └── BookingRules.kt      # state machine, overlap, hold expiry (unit-tested)
├── data/
│   ├── Entities.kt / Daos.kt / ParkEaseDatabase.kt   # Room
│   ├── SeedData.kt          # labelled demo catalogue
│   └── ParkEaseRepository.kt# auth, booking invariants, notifications
└── ui/                      # Compose screens + ViewModel
```

Booking lifecycle: `HELD → BOOKED → ACTIVE → COMPLETED`, with
`HELD/BOOKED → CANCELLED`. ACTIVE/COMPLETED/expired-HELD are derived from
time in `BookingRules.effectiveStatus`, so stored status can never go stale.
Slot availability is always derived from bookings, never stored on the slot.

## Toolchain

Matched set, verified together on the author's Vault app — do not bump one
in isolation: **AGP 8.13.2 · Kotlin/KSP 2.2.10 · Room 2.7.2 · compileSdk 36 ·
targetSdk 35 · minSdk 26 · Gradle 8.14.3 · JDK 17**.

## Setup

1. Open this folder in Android Studio (latest stable).
2. Let Gradle sync (downloads dependencies from Google Maven / Maven Central).
3. Run on an emulator or device (Android 8.0+). Demo lots seed automatically.
4. Register, log in, or continue as guest. Book a slot end-to-end — payment is simulated.

Run unit tests: `./gradlew testDebugUnitTest`

## Optional cloud sync (Supabase)

Not required. The app is complete offline. When shared lots/bookings across
devices are wanted:

1. Create a free Supabase project (no card needed for the free tier).
2. Run [`supabase/schema.sql`](supabase/schema.sql) in the SQL editor. It
   creates lots/slots/bookings, enables RLS (public read for lots/slots,
   owner-only bookings), adds grants, and a database-level exclusion
   constraint that makes double-booking impossible.
3. Mirror repository writes to Supabase behind `ParkEaseRepository`;
   the UI does not change. Never ship the service-role/secret key in the app —
   only the publishable key, with RLS doing the protection.

## Security notes (demo scope)

- Local account passwords are salted SHA-256 hashes. That is fine for an
  on-device demo, **not** a substitute for real auth — the cloud phase uses
  Supabase Auth.
- Payments are simulated. A real gateway (e.g. Razorpay/UPI intent) is a
  separate integration with its own compliance requirements.

## Roadmap

- Supabase sync (schema ready) + Supabase Auth
- Real payment gateway behind the existing demo checkout UI
- Lot-owner dashboard (add lots, pricing, occupancy)
- Push reminders before booking start/end
- Play Store release (needs Play Console + closed testing)

## Licence

Personal portfolio project. Map data © OpenStreetMap contributors.
