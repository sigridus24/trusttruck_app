package com.valentinesgarage.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.*
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.PhotoRepository
import com.valentinesgarage.data.repository.TruckRepository
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TruckViewModel(
    private val repository: TruckRepository,
    private val photoRepository: PhotoRepository = PhotoRepository()
) : ViewModel() {

    // ── Sync lifecycle ────────────────────────────────────────────────────────
    // Start Firestore→Room sync as soon as the ViewModel is created
    private val _syncState = MutableStateFlow<Resource<Unit>>(Resource.Loading)
    val syncState: StateFlow<Resource<Unit>> = _syncState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.startCheckInSync().collect { _syncState.value = it }
        }
    }

    // ── Check-In ──────────────────────────────────────────────────────────────
    private val _checkInState = MutableStateFlow<Resource<String>?>(null)
    val checkInState: StateFlow<Resource<String>?> = _checkInState.asStateFlow()

    /**
     * Checks in a truck. If [photoUris] is non-empty, uploads the photos to
     * Firebase Storage first (showing loading state throughout), then creates
     * the Firestore documents with the returned download URLs.
     */
    fun checkInTruck(
        checkIn: TruckCheckIn,
        selectedTasks: List<String>,
        photoUris: List<Uri> = emptyList()
    ) {
        _checkInState.value = Resource.Loading
        viewModelScope.launch {
            // 1. Upload photos → get download URLs
            val downloadUrls = if (photoUris.isNotEmpty()) {
                // Use a temporary ID for the storage path; will be replaced with real doc ID
                val tempId = "tmp_${System.currentTimeMillis()}"
                photoRepository.uploadPhotos(tempId, photoUris)
            } else emptyList()

            // 2. Write check-in + tasks to Firestore (and eagerly to Room)
            _checkInState.value = repository.checkInTruck(checkIn, selectedTasks, downloadUrls)
        }
    }

    // ── Task Sync ─────────────────────────────────────────────────────────────
    private val _currentCheckInId = MutableStateFlow<String?>(null)

    /** Call when navigating to a service screen to begin syncing its tasks. */
    fun startSyncingTasksFor(checkInId: String) {
        if (_currentCheckInId.value == checkInId) return
        _currentCheckInId.value = checkInId
        viewModelScope.launch {
            repository.startTaskSync(checkInId).collect { /* keeps sync alive */ }
        }
    }

    // ── Live data streams (Room-backed) ───────────────────────────────────────
    private val _filterParams = MutableStateFlow(FilterParams())

    @OptIn(ExperimentalCoroutinesApi::class)
    val checkIns: StateFlow<Resource<List<TruckCheckIn>>> = _filterParams
        .flatMapLatest { params -> repository.getCheckInsFlow(params) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Resource.Loading)

    fun getTasksForCheckIn(checkInId: String): Flow<List<ServiceTask>> =
        repository.getTasksFlow(checkInId)

    @OptIn(ExperimentalCoroutinesApi::class)
    val singleCheckIn: StateFlow<Resource<TruckCheckIn>> = _currentCheckInId
        .filterNotNull()
        .flatMapLatest { id -> repository.getCheckInByIdFlow(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Resource.Loading)

    // ── Task updates ──────────────────────────────────────────────────────────
    private val _updateTaskState = MutableStateFlow<Resource<Unit>?>(null)
    val updateTaskState: StateFlow<Resource<Unit>?> = _updateTaskState.asStateFlow()

    fun updateTask(task: ServiceTask) {
        viewModelScope.launch {
            // Eagerly update Room first for UI responsiveness
            repository.updateTask(task)
        }
    }

    // ── Status updates ────────────────────────────────────────────────────────
    private val _statusUpdateState = MutableStateFlow<Resource<Unit>?>(null)
    val statusUpdateState: StateFlow<Resource<Unit>?> = _statusUpdateState.asStateFlow()

    fun updateStatus(checkInId: String, newStatus: String) {
        _statusUpdateState.value = Resource.Loading
        viewModelScope.launch {
            _statusUpdateState.value = repository.updateStatus(checkInId, newStatus)
        }
    }

    // ── Check-Out ─────────────────────────────────────────────────────────────
    private val _checkOutState = MutableStateFlow<Resource<Unit>?>(null)
    val checkOutState: StateFlow<Resource<Unit>?> = _checkOutState.asStateFlow()

    fun getCheckInById(id: String) {
        startSyncingTasksFor(id)
    }

    fun updateCheckOut(
        checkInId: String,
        checkOutKm: Long,
        checkOutFuelLevel: String,
        checkOutNotes: String
    ) {
        _checkOutState.value = Resource.Loading
        viewModelScope.launch {
            val current = repository.getCheckInById(checkInId)
            val checkInKm = if (current is Resource.Success) current.data.kmDriven else 0L
            _checkOutState.value = repository.updateCheckOut(
                checkInId, checkOutKm, checkOutFuelLevel, checkOutNotes, checkInKm
            )
        }
    }

    // ── Plate lookup ──────────────────────────────────────────────────────────
    private val _lookupState = MutableStateFlow<Resource<TruckCheckIn>?>(null)
    val lookupState: StateFlow<Resource<TruckCheckIn>?> = _lookupState.asStateFlow()

    fun lookupPlate(plate: String) {
        if (plate.isBlank()) return
        _lookupState.value = Resource.Loading
        viewModelScope.launch {
            _lookupState.value = repository.getLatestCheckInByPlate(plate)
        }
    }

    // ── Filters ───────────────────────────────────────────────────────────────
    private val _filteredCheckIns = MutableStateFlow<Resource<List<TruckCheckIn>>>(Resource.Loading)
    val filteredCheckIns: StateFlow<Resource<List<TruckCheckIn>>> = _filteredCheckIns.asStateFlow()

    fun applyFilters(params: FilterParams) {
        _filterParams.value = params
        _filteredCheckIns.value = Resource.Loading
        viewModelScope.launch {
            _filteredCheckIns.value = repository.getFilteredCheckIns(params)
        }
    }

    fun clearFilters() {
        val params = FilterParams()
        _filterParams.value = params
        applyFilters(params)
    }

    // ── KM History ────────────────────────────────────────────────────────────
    private val _kmHistory = MutableStateFlow<Resource<List<TruckCheckIn>>>(Resource.Loading)
    val kmHistory: StateFlow<Resource<List<TruckCheckIn>>> = _kmHistory.asStateFlow()

    fun loadKmHistory(plate: String) {
        _kmHistory.value = Resource.Loading
        viewModelScope.launch {
            _kmHistory.value = repository.getCheckInsByPlate(plate)
        }
    }

    // ── Mechanics ─────────────────────────────────────────────────────────────
    private val _mechanics = MutableStateFlow<Resource<List<User>>>(Resource.Loading)
    val mechanics: StateFlow<Resource<List<User>>> = _mechanics.asStateFlow()

    fun loadMechanics() {
        _mechanics.value = Resource.Loading
        viewModelScope.launch {
            _mechanics.value = repository.getMechanics()
        }
    }

    // ── Reports ───────────────────────────────────────────────────────────────
    private val _reportData = MutableStateFlow<Resource<Pair<List<TruckCheckIn>, List<ServiceTask>>>>(Resource.Loading)
    val reportData: StateFlow<Resource<Pair<List<TruckCheckIn>, List<ServiceTask>>>> = _reportData.asStateFlow()

    fun loadReportData() {
        _reportData.value = Resource.Loading
        viewModelScope.launch {
            val checkInsRes = repository.getAllCheckIns()
            val tasksRes = repository.getAllTasks()
            if (checkInsRes is Resource.Success && tasksRes is Resource.Success) {
                _reportData.value = Resource.Success(Pair(checkInsRes.data, tasksRes.data))
            } else {
                _reportData.value = Resource.Error("Failed to load report data")
            }
        }
    }

    // ── Custom Tasks ──────────────────────────────────────────────────────────
    private val _addTaskState = MutableStateFlow<Resource<Unit>?>(null)
    val addTaskState: StateFlow<Resource<Unit>?> = _addTaskState.asStateFlow()

    fun addCustomTask(checkInId: String, taskName: String) {
        if (taskName.isBlank()) return
        viewModelScope.launch {
            _addTaskState.value = repository.addCustomTask(checkInId, taskName)
        }
    }
}
