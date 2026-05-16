# TrustTruck — Architecture Overview

## Layered Architecture

The application follows a **Clean Architecture** pattern with three distinct layers.
No single class mixes UI, business logic, and data-access concerns.

```
┌─────────────────────────────────────────────────┐
│                  UI Layer                       │
│  Compose Screens  ←  ViewModels  ←  Navigation  │
├─────────────────────────────────────────────────┤
│               Domain Layer                      │
│               Use Cases                         │
├─────────────────────────────────────────────────┤
│                Data Layer                       │
│  Repositories  ←  Firebase Firestore / Auth     │
│  Models (data classes)                          │
└─────────────────────────────────────────────────┘
```

### Data Layer (`data/`)

| Package | Purpose |
|---------|---------|
| `data.model` | Immutable data classes (`TruckCheckIn`, `ServiceTask`, `User`, `FilterParams`) |
| `data.repository` | `AuthRepository` (Firebase Auth + Firestore user profiles), `TruckRepository` (Firestore CRUD for check-ins, tasks, counters) |

- All Firestore operations use `kotlinx.coroutines` (`await()`) for non-blocking I/O.
- Real-time data is exposed via `callbackFlow` wrapping Firestore `SnapshotListener`.
- Results are wrapped in a sealed `Resource<T>` class (`Success`, `Error`, `Loading`).

### Domain Layer (`domain/`)

| Use Case | Responsibility |
|----------|----------------|
| `CheckInTruckUseCase` | Validates plate, driver, KM, condition before persisting |
| `CheckOutTruckUseCase` | Validates check-out KM ≥ check-in KM and fuel level |
| `UpdateTaskUseCase` | Ensures a mechanic is assigned before marking a task complete |
| `GetFilteredCheckInsUseCase` | Delegates to `getAllCheckIns` when no filters are set |
| `LoginUseCase` | Wraps the Firebase Auth login flow |

All use cases follow the `operator fun invoke(...)` convention and return `Resource<T>`.

### UI Layer (`ui/`)

| Package | Contents |
|---------|----------|
| `ui.auth` | `LoginScreen`, `RegisterScreen` |
| `ui.checkin` | `CheckInScreen` (vehicle intake form) |
| `ui.checkout` | `CheckOutScreen` (vehicle release form) |
| `ui.dashboard` | `DashboardScreen`, `CheckInCard`, `StatusChip` |
| `ui.service` | `ServiceScreen`, `TaskCard`, `StatusActionButtons` |
| `ui.reports` | `ReportsScreen`, `KmHistoryScreen`, `MyActivityScreen` |
| `ui.main` | `MainActivity`, `NavGraph`, `Screen`, `ProfileScreen` |
| `ui.viewmodel` | `AuthViewModel`, `TruckViewModel` |
| `ui.components` | `ShimmerItem`, `ShimmerList`, `EmptyState` |
| `ui.theme` | `Color.kt`, `Theme.kt` (M3 colour scheme, typography, shapes) |

### Utilities (`util/`)

- `Resource.kt` — Sealed class for loading/success/error state
- `AppConstants.kt` — Status enum (`PENDING`, `IN_PROGRESS`, `AWAITING_PARTS`, `COMPLETE`, `CHECKED_OUT`)

---

## Technology Stack

| Component | Technology |
|-----------|------------|
| Language | Kotlin |
| UI Framework | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose (typed routes) |
| Backend | Firebase Firestore (NoSQL) |
| Auth | Firebase Authentication |
| Async | Kotlin Coroutines + Flow |
| State Management | LiveData + StateFlow |
| Logging | Timber |
| Testing | JUnit 4 + Mockito |

## Data Flow

```
User Action → Composable Screen → ViewModel → Use Case → Repository → Firestore
                                       ↑                      ↓
                                  LiveData/Flow  ←  Resource<T> / callbackFlow
```

## Role-Based Access

| Feature | ADMIN | MECHANIC |
|---------|-------|----------|
| View Dashboard | ✅ | ✅ |
| Check-In Truck | ✅ | ❌ |
| Check-Out Truck | ✅ | ❌ |
| Register Mechanic | ✅ | ❌ |
| View Reports | ✅ | ❌ |
| Service Tasks | ✅ | ✅ |
| My Activity | ✅ | ✅ |
| Profile Edit | ✅ | ✅ |
