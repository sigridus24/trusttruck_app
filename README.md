# TrustTruck — Valentine's Garage Management App

A collaborative truck servicing application built for **Valentine's Garage**. The app enables vehicle check-in, real-time task tracking by multiple mechanics, KM misuse detection, and admin reporting.

## Features

### For Valentine (Admin)
- **Truck Check-In** — Register vehicles with plate, driver, KM, condition, and fuel level. Features animated validation feedback.
- **Truck Check-Out** — Record exit KM and fuel; automatically flag vehicles with high KM delta (>500 km).
- **Visual Evidence** — Capture up to 8 high-resolution condition photos per check-in to document damage.
- **Job Card Numbers** — Auto-generated sequential IDs (e.g. `JC-000042`).
- **Reports** — Filter check-ins by plate, date range, or mechanic.
- **KM History** — Full odometer timeline for any vehicle across all visits.
- **Mechanic Registration** — Create new mechanic accounts from the app.
- **Real-Time Dashboard** — Live view of all active job cards with zero-latency Room caching.

### For Mechanics
- **Service Task Board** — 12 default inspection tasks per vehicle (oil change, brakes, tyres, etc.).
- **Collaborative Ticking** — Any mechanic can tick off tasks; the system records who completed each one with eager UI updates.
- **Per-Task Notes** — Add detailed notes to individual tasks.
- **My Activity** — View personal history of all completed tasks.
- **Profile** — Edit name, phone number, and bio.

### Shared
- **Smooth Navigation** — Consistent 350ms slide transitions and animated top-bar titles.
- **Status Workflow** — PENDING → IN_PROGRESS → AWAITING_PARTS → COMPLETE → CHECKED_OUT.
- **Pull-to-Refresh** — Swipe down on dashboard to refresh.
- **Plate Lookup** — Search by plate to auto-fill returning vehicle details.
- **Offline Support** — Room-first architecture ensures the app remains fully functional without an internet connection.

## Architecture

The project uses a **3-layer Clean Architecture** with a **Room-first Single Source of Truth (SSOT)** pattern:

```
UI Layer (Compose Screens + ViewModels)
    ↓
Domain Layer (Use Cases with validation)
    ↓
Data Layer (Repositories + Room Cache + Firebase)
```

See [ARCHITECTURE.md](ARCHITECTURE.md) for full details on data synchronization, animation optimizations, and camera reliability.

## Tech Stack

| Component | Technology |
|-----------|------------|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose |
| Local Database | Room 2.8.4 |
| Backend | Firebase Firestore |
| Auth | Firebase Authentication |
| Image Loading | Coil |
| Logging | Timber |
| Testing | JUnit 4 (40+ unit tests) |

## Project Structure

```
com.valentinesgarage/
├── data/
│   ├── local/          # Room DB, DAOs, and Entities (SSOT)
│   ├── model/          # TruckCheckIn, ServiceTask, User, FilterParams
│   └── repository/     # AuthRepository, TruckRepository (Sync Logic)
├── domain/
│   └── usecase/        # CheckInTruckUseCase, CheckOutTruckUseCase, etc.
├── ui/
│   ├── auth/           # LoginScreen, RegisterScreen
│   ├── checkin/        # CheckInScreen (Animated intake form)
│   ├── checkout/       # CheckOutScreen (Release form)
│   ├── dashboard/      # DashboardScreen, CheckInCard (Observable list)
│   ├── service/        # ServiceScreen, TaskCard (Real-time updates)
│   ├── reports/        # ReportsScreen, KmHistoryScreen, MyActivityScreen
│   ├── main/           # MainActivity, NavGraph (Animated transitions)
│   ├── viewmodel/      # AuthViewModel, TruckViewModel
│   ├── components/     # ShimmerList, EmptyState
│   └── theme/          # Color.kt, Theme.kt
├── util/               # Resource, AppConstants
└── ValentinesGarageApp.kt
```

## Testing

```bash
./gradlew test
```

40+ unit tests covering:
- Model defaults and copy semantics
- Filter parameter validation
- Check-in / check-out KM validation
- Status transition state machine
- Auth flow and user role logic
- Task update validation

## Team

MAP711S Group Assignment — Valentine's Garage Truck Management System

## License

MIT License — see [LICENSE](LICENSE)
