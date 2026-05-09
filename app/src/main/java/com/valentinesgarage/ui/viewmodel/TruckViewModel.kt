package com.valentinesgarage.ui.viewmodel
 
import androidx.lifecycle.*
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.TruckRepository
import com.valentinesgarage.util.AppConstants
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
            val current = repository.getCheckInById(checkInId)
            if (current is Resource.Success) {
                val currentStatus = current.data.status
                if (isValidTransition(currentStatus, newStatus)) {
                    _statusUpdateState.value = repository.updateStatus(checkInId, newStatus)
                } else {
                    _statusUpdateState.value = Resource.Error("Invalid status transition from $currentStatus to $newStatus")
                }
            } else if (current is Resource.Error) {
                _statusUpdateState.value = Resource.Error(current.message)
            }
        }
    }

    private fun isValidTransition(current: String, next: String): Boolean {
        return when (current) {
            AppConstants.Status.PENDING.value -> next == AppConstants.Status.IN_PROGRESS.value
            AppConstants.Status.IN_PROGRESS.value -> next == AppConstants.Status.AWAITING_PARTS.value || next == AppConstants.Status.COMPLETE.value
            AppConstants.Status.AWAITING_PARTS.value -> next == AppConstants.Status.IN_PROGRESS.value || next == AppConstants.Status.COMPLETE.value
            AppConstants.Status.COMPLETE.value -> next == AppConstants.Status.CHECKED_OUT.value
            else -> false
        }
    }

    fun updateCheckOut(id: String, km: Long, fuel: String, notes: String) {
        _checkOutState.value = Resource.Loading
        viewModelScope.launch {
            _checkOutState.value = repository.completeCheckOut(id, km, fuel, notes)
        }
    }

    fun applyFilters(params: FilterParams) {
        filterParams.value = params
    }

    fun clearFilters() {
        filterParams.value = FilterParams()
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
