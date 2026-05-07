# Valentine's Garage App Architecture

This document describes the architectural design of the Valentine's Garage Android application, demonstrating compliance with the MAP711S Assignment requirements.

## 1. Architectural Pattern
The application follows the **Model-View-ViewModel (MVVM)** architectural pattern recommended by Google. This ensures a clear separation of concerns, making the app modular, easier to test, and maintainable.

### 1.1 Model (Data Layer)
Located in `com.valentinesgarage.data.model`, this layer contains the data classes that represent the core business entities:
- `User`: Represents an application user (Admin or Mechanic).
- `TruckCheckIn`: Represents a vehicle's check-in record, including condition, kilometers driven, and check-in time.
- `ServiceTask`: Represents a specific repair or service task associated with a check-in.

### 1.2 Repository Layer
Located in `com.valentinesgarage.data.repository`, this layer abstracts the data sources (Firebase Authentication and Firestore Database). ViewModels communicate with Repositories rather than directly with Firebase.
- `AuthRepository`: Handles user authentication, registration, and profile retrieval.
- `TruckRepository`: Handles fetching check-ins, tasks, and pushing updates back to Firestore in real-time.

### 1.3 ViewModel Layer
Located in `com.valentinesgarage.ui.viewmodel`, ViewModels hold the UI state and handle business logic. They use Kotlin Coroutines and `LiveData` to asynchronously communicate with the Repository layer.
- `AuthViewModel`: Manages authentication state and current user profile.
- `TruckViewModel`: Manages the state of check-ins, tasks, and handles report data aggregation.

### 1.4 View (UI Layer)
Located in `com.valentinesgarage.ui.*`, the UI layer observes the ViewModels and updates the interface accordingly using ViewBinding.
- Organised by feature modules: `auth`, `checkin`, `dashboard`, `main`, `reports`, `service`.
- Uses Navigation Component (`nav_graph.xml`) for managing fragment transactions and passing safe arguments.
- Leverages Material Design 3 components (`MaterialCardView`, `TextInputLayout`, `BottomNavigationView`).

## 2. Resources and Modularisation
- **Resources**: UI elements are abstracted into XML layout files, strings, colors, and navigation graphs in the `res/` directory.
- **Utility Classes**: `Resource.kt` acts as a generic sealed class wrapper for managing UI states (Loading, Success, Error).
- **Separation of Concerns**: Adapters (`CheckInAdapter`, `TaskAdapter`) are isolated in the `ui.adapter` package, ensuring the Fragments only handle UI rendering logic.

## 3. Real-Time Collaboration
The application relies on Firebase Firestore's real-time listeners (`addSnapshotListener`) implemented as Kotlin `Flows` inside the `TruckRepository`. This fulfills the requirement that mechanics can collaboratively tick off tasks and see updates seamlessly.

## 4. Testing
Unit tests are implemented in `ModelTest.kt` to verify business logic rules, such as default statuses and correct data updating, ensuring high code quality and reliability.
