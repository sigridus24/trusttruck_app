# TrustTruck — Valentine's Garage Management App

A collaborative truck servicing application built for **Valentine's Garage**. The app enables vehicle check-in, real-time task tracking by multiple mechanics, KM misuse detection, and admin reporting.

## Features

### For Valentine (Admin)
- **Truck Check-In** — Register vehicles with plate, driver, KM, condition, and fuel level
- **Truck Check-Out** — Record exit KM and fuel; automatically flag vehicles with high KM delta (>500 km)
- **Job Card Numbers** — Auto-generated sequential IDs (e.g. `JC-000042`)
- **Reports** — Filter check-ins by plate, date range, or mechanic
- **KM History** — Full odometer timeline for any vehicle across all visits
- **Mechanic Registration** — Create new mechanic accounts from the app
- **Real-Time Dashboard** — Live view of all active job cards with status chips

### For Mechanics
- **Service Task Board** — 12 default inspection tasks per vehicle (oil change, brakes, tyres, etc.)
- **Collaborative Ticking** — Any mechanic can tick off tasks; the system records who completed each one
- **Per-Task Notes** — Add detailed notes to individual tasks
- **My Activity** — View personal history of all completed tasks
- **Profile** — Edit name, phone number, and bio

### Shared
- **Status Workflow** — PENDING → IN_PROGRESS → AWAITING_PARTS → COMPLETE → CHECKED_OUT
- **Pull-to-Refresh** — Swipe down on dashboard to refresh
- **Plate Lookup** — Search by plate to auto-fill returning vehicle details
- **Offline Support** — Firestore persistence for offline-first operation

## Architecture

The project uses a **3-layer Clean Architecture**:

```
UI Layer (Compose Screens + ViewModels)
    ↓
Domain Layer (Use Cases with validation)
    ↓
Data Layer (Repositories + Firebase Firestore)
```

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for full details.

## Tech Stack

| Component | Technology |
|-----------|------------|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose |
| Backend | Firebase Firestore |
| Auth | Firebase Authentication |
| Async | Kotlin Coroutines + Flow |
| Logging | Timber |
| Testing | JUnit 4 (40+ unit tests) |

## Project Structure

```
com.valentinesgarage/
├── data/
│   ├── model/          # TruckCheckIn, ServiceTask, User, FilterParams
│   └── repository/     # AuthRepository, TruckRepository
├── domain/
│   └── usecase/        # CheckInTruckUseCase, CheckOutTruckUseCase, etc.
├── ui/
│   ├── auth/           # LoginScreen, RegisterScreen
│   ├── checkin/        # CheckInScreen
│   ├── checkout/       # CheckOutScreen
│   ├── dashboard/      # DashboardScreen, CheckInCard, StatusChip
│   ├── service/        # ServiceScreen, TaskCard
│   ├── reports/        # ReportsScreen, KmHistoryScreen, MyActivityScreen
│   ├── main/           # MainActivity, NavGraph, ProfileScreen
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
