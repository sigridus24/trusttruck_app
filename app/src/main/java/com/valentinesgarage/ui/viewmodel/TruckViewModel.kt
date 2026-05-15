package com.valentinesgarage.ui.viewmodel
 
import androidx.lifecycle.*
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.TruckRepository
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
 
class TruckViewModel(private val repository: TruckRepository) : ViewModel() {
 
    private val _checkInState = MutableStateFlow<Resource<String>?>(null)
    val checkInState: StateFlow<Resource<String>?> = _checkInState.asStateFlow()
 
    private val _updateTaskState = MutableStateFlow<Resource<Unit>?>(null)
    val updateTaskState: StateFlow<Resource<Unit>?> = _updateTaskState.asStateFlow()

    private val _statusUpdateState = MutableStateFlow<Resource<Unit>?>(null)
    val statusUpdateState: StateFlow<Resource<Unit>?> = _statusUpdateState.asStateFlow()

    private val _checkOutState = MutableStateFlow<Resource<Unit>?>(null)
    val checkOutState: StateFlow<Resource<Unit>?> = _checkOutState.asStateFlow()

    private val _singleCheckIn = MutableStateFlow<Resource<TruckCheckIn>?>(null)
    val singleCheckIn: StateFlow<Resource<TruckCheckIn>?> = _singleCheckIn.asStateFlow()

    private val _lookupState = MutableStateFlow<Resource<TruckCheckIn>?>(null)
    val lookupState: StateFlow<Resource<TruckCheckIn>?> = _lookupState.asStateFlow()

    private val _mechanics = MutableStateFlow<Resource<List<User>>>(Resource.Loading)
    val mechanics: StateFlow<Resource<List<User>>> = _mechanics.asStateFlow()
 
    private val _reportData = MutableStateFlow<Resource<Pair<List<TruckCheckIn>,
                                                            List<ServiceTask>>>>(Resource.Loading)
    val reportData: StateFlow<Resource<Pair<List<TruckCheckIn>,
                                          List<ServiceTask>>>> = _reportData.asStateFlow()

    private val _filteredCheckIns = MutableStateFlow<Resource<List<TruckCheckIn>>>(Resource.Loading)
    val filteredCheckIns: StateFlow<Resource<List<TruckCheckIn>>> = _filteredCheckIns.asStateFlow()

    private val _kmHistory = MutableStateFlow<Resource<List<TruckCheckIn>>>(Resource.Loading)
    val kmHistory: StateFlow<Resource<List<TruckCheckIn>>> = _kmHistory.asStateFlow()

    private val _filterParams = MutableStateFlow(FilterParams())
 
    /** Observe live check-in list with filters */
    @OptIn(ExperimentalCoroutinesApi::class)
    val checkIns: StateFlow<Resource<List<TruckCheckIn>>> = _filterParams.flatMapLatest { params ->
        repository.getCheckInsFlow(params)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Resource.Loading)
 
    /** Observe tasks for a check-in */
    fun getTasksForCheckIn(checkInId: String): Flow<List<ServiceTask>> = repository.getTasksFlow(checkInId)
 
    fun checkInTruck(checkIn: TruckCheckIn) {
        _checkInState.value = Resource.Loading
        viewModelScope.launch {
            _checkInState.value = repository.checkInTruck(checkIn)
        }
    }
 
    fun updateTask(task: ServiceTask) {
        viewModelScope.launch {
            _updateTaskState.value = repository.updateTask(task)
        }
    }

    fun getCheckInById(id: String) {
        _singleCheckIn.value = Resource.Loading
        viewModelScope.launch {
            _singleCheckIn.value = repository.getCheckInById(id)
        }
    }

    fun lookupPlate(plate: String) {
        if (plate.isBlank()) return
        _lookupState.value = Resource.Loading
        viewModelScope.launch {
            _lookupState.value = repository.getLatestCheckInByPlate(plate)
        }
    }

    fun updateStatus(checkInId: String, newStatus: String) {
        _statusUpdateState.value = Resource.Loading
        viewModelScope.launch {
            _statusUpdateState.value = repository.updateStatus(checkInId, newStatus)
        }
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

    fun loadKmHistory(plate: String) {
        _kmHistory.value = Resource.Loading
        viewModelScope.launch {
            _kmHistory.value = repository.getCheckInsByPlate(plate)
        }
    }

    fun loadMechanics() {
        _mechanics.value = Resource.Loading
        viewModelScope.launch {
            _mechanics.value = repository.getMechanics()
        }
    }
 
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

    private val _addTaskState = MutableStateFlow<Resource<Unit>?>(null)
    val addTaskState: StateFlow<Resource<Unit>?> = _addTaskState.asStateFlow()

    fun addCustomTask(checkInId: String, taskName: String) {
        if (taskName.isBlank()) return
        viewModelScope.launch {
            _addTaskState.value = repository.addCustomTask(checkInId, taskName)
        }
    }
}
