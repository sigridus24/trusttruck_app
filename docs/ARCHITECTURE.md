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
│  Repositories  ←  Room (Local)  ←  Firestore    │
│  Models (data classes)                          │
└─────────────────────────────────────────────────┘
```

### Data Layer (`data/`)

| Package | Purpose |
|---------|---------|
| `data.model` | Immutable data classes (`TruckCheckIn`, `ServiceTask`, `User`, `FilterParams`) |
| `data.local` | Room Persistence Layer (`AppDatabase`, `DAOs`, `Entities`) — The Single Source of Truth |
| `data.repository` | `AuthRepository`, `TruckRepository` (Coordinates sync between Room and Firestore) |

- **Room-First SSOT**: UI screens observe Room via observable `Flow`s. This ensures data is delivered instantly from local storage, eliminating UI lag.
- **Real-Time Sync**: Background snapshot listeners in the repositories detect Firestore changes and immediately persist them into Room.
- **Eager Writes**: When a user performs an action, the repository updates Room *before* the network call completes, making the app feel "instant."

### Domain Layer (`domain/`)

| Use Case | Responsibility |
|----------|----------------|
| `CheckInTruckUseCase` | Validates plate, driver, KM, condition before persisting |
| `CheckOutTruckUseCase` | Validates check-out KM ≥ check-in KM and fuel level |
| `UpdateTaskUseCase` | Ensures a mechanic is assigned before marking a task complete |
| `GetFilteredCheckInsUseCase` | Delegates to `getAllCheckIns` when no filters are set |
| `LoginUseCase` | Wraps the Firebase Auth login flow |

### UI Layer (`ui/`)

| Package | Contents |
|---------|----------|
| `ui.auth` | `LoginScreen`, `RegisterScreen` |
| `ui.checkin` | `CheckInScreen` (Vehicle intake with animated valid state and FAB) |
| `ui.checkout` | `CheckOutScreen` (Release form with animated summary cards) |
| `ui.dashboard` | `DashboardScreen` (Instant-load card list via Room Flow) |
| `ui.service` | `ServiceScreen` (Real-time task tracking with animated FAB and bottom bar) |
| `ui.reports` | `ReportsScreen`, `KmHistoryScreen`, `MyActivityScreen` |
| `ui.main` | `MainActivity` (Animated top-bar titles), `NavGraph` (Consistent slide transitions) |

### Reliability & Performance Patterns

- **Camera Resilience**: `CheckInScreen` uses `rememberSaveable` with a custom `listSaver` to ensure captured photos survive activity recreation (OOM safety).
- **Animation Optimization**: Animation specs and complex modifiers are wrapped in `remember` blocks to guarantee a smooth 60fps experience.
- **Synchronized Transitions**: Bottom action bars are synchronized with the system navigation bar animations for a professional feel.

---

## Technology Stack

| Component | Technology |
|-----------|------------|
| Language | Kotlin |
| UI Framework | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose (consistent 350ms transitions) |
| Local DB | Room 2.8.4 (SSOT) |
| Backend | Firebase Firestore (Cloud Sync) |
| Auth | Firebase Authentication |
| Image Loading | Coil (Memory-optimized thumbnails) |
| Logging | Timber |

## Data Flow

```
User Action → Composable Screen → ViewModel → Use Case → Repository → Room (SSOT)
                                       ↑                      ↓           ↕
                                  StateFlow / Flow    ←      Eager Update ← Firestore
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
