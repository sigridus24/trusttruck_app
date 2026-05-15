package com.valentinesgarage.ui.viewmodel
 
import androidx.lifecycle.*
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.TruckRepository
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
 
class TruckViewModel(private val repository: TruckRepository) : ViewModel() {
 
    private val _checkInState = MutableLiveData<Resource<String>>()
    val checkInState: LiveData<Resource<String>> = _checkInState
 
    private val _updateTaskState = MutableLiveData<Resource<Unit>>()
    val updateTaskState: LiveData<Resource<Unit>> = _updateTaskState

    private val _statusUpdateState = MutableLiveData<Resource<Unit>>()
    val statusUpdateState: LiveData<Resource<Unit>> = _statusUpdateState

    private val _checkOutState = MutableLiveData<Resource<Unit>>()
    val checkOutState: LiveData<Resource<Unit>> = _checkOutState

    private val _singleCheckIn = MutableLiveData<Resource<TruckCheckIn>>()
    val singleCheckIn: LiveData<Resource<TruckCheckIn>> = _singleCheckIn

    private val _lookupState = MutableLiveData<Resource<TruckCheckIn>>()
    val lookupState: LiveData<Resource<TruckCheckIn>> = _lookupState

    private val _mechanics = MutableLiveData<Resource<List<User>>>()
    val mechanics: LiveData<Resource<List<User>>> = _mechanics
 
    private val _reportData = MutableLiveData<Resource<Pair<List<TruckCheckIn>,
                                                            List<ServiceTask>>>>()
    val reportData: LiveData<Resource<Pair<List<TruckCheckIn>,
                                          List<ServiceTask>>>> = _reportData

    private val _filteredCheckIns = MutableLiveData<Resource<List<TruckCheckIn>>>()
    val filteredCheckIns: LiveData<Resource<List<TruckCheckIn>>> = _filteredCheckIns

    private val _kmHistory = MutableLiveData<Resource<List<TruckCheckIn>>>()
    val kmHistory: LiveData<Resource<List<TruckCheckIn>>> = _kmHistory

    private val filterParams = MutableStateFlow(FilterParams())
 
    /** Observe live check-in list with filters */
    @OptIn(ExperimentalCoroutinesApi::class)
    val checkIns: LiveData<List<TruckCheckIn>> = filterParams.flatMapLatest { params ->
        repository.getCheckInsFlow(params)
    }.asLiveData()
 
    /** Observe tasks for a check-in */
    fun getTasksForCheckIn(checkInId: String): LiveData<List<ServiceTask>> = liveData {
        repository.getTasksFlow(checkInId).collect { emit(it) }
    }
 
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
            // We need the check-in KM to compute the delta.
            val current = repository.getCheckInById(checkInId)
            val checkInKm = if (current is Resource.Success) current.data.kmDriven else 0L
            _checkOutState.value = repository.updateCheckOut(
                checkInId, checkOutKm, checkOutFuelLevel, checkOutNotes, checkInKm
            )
        }
    }

    fun applyFilters(params: FilterParams) {
        filterParams.value = params
        _filteredCheckIns.value = Resource.Loading
        viewModelScope.launch {
            _filteredCheckIns.value = repository.getFilteredCheckIns(params)
        }
    }

    fun clearFilters() {
        val params = FilterParams()
        filterParams.value = params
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
}
