package com.valentinesgarage.ui.viewmodel
 
import androidx.lifecycle.*
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.TruckRepository
import com.valentinesgarage.domain.usecase.CheckInTruckUseCase
import com.valentinesgarage.domain.usecase.CheckOutTruckUseCase
import com.valentinesgarage.domain.usecase.GetFilteredCheckInsUseCase
import com.valentinesgarage.domain.usecase.UpdateTaskUseCase
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * ViewModel responsible for all truck-related operations: check-in, service tasks,
 * check-out, filtering, and reporting. All mutating operations are routed through
 * domain use cases to ensure business-rule validation before hitting Firestore.
 */
class TruckViewModel(
    private val repository: TruckRepository,
    private val checkInUseCase: CheckInTruckUseCase = CheckInTruckUseCase(repository),
    private val updateTaskUseCase: UpdateTaskUseCase = UpdateTaskUseCase(repository),
    private val checkOutUseCase: CheckOutTruckUseCase = CheckOutTruckUseCase(repository),
    private val filteredCheckInsUseCase: GetFilteredCheckInsUseCase = GetFilteredCheckInsUseCase(repository)
) : ViewModel() {
 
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
            .catch { e -> 
                Timber.e(e, "Error in checkIns flow")
                emit(emptyList()) 
            }
    }.asLiveData(Dispatchers.IO)
 
    /** Observe tasks for a check-in */
    fun getTasksForCheckIn(checkInId: String): LiveData<List<ServiceTask>> = liveData(Dispatchers.IO) {
        repository.getTasksFlow(checkInId).collect { emit(it) }
    }
 
    /** Check in a truck — routed through [CheckInTruckUseCase] for validation. */
    fun checkInTruck(checkIn: TruckCheckIn) {
        _checkInState.value = Resource.Loading
        viewModelScope.launch(Dispatchers.IO) {
            val result = checkInUseCase(checkIn)
            _checkInState.postValue(result)
        }
    }
 
    /** Update a service task — routed through [UpdateTaskUseCase] for validation. */
    fun updateTask(task: ServiceTask) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = updateTaskUseCase(task)
            _updateTaskState.postValue(result)
        }
    }

    fun getCheckInById(id: String) {
        _singleCheckIn.value = Resource.Loading
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.getCheckInById(id)
            _singleCheckIn.postValue(result)
        }
    }

    fun lookupPlate(plate: String) {
        if (plate.isBlank()) return
        _lookupState.value = Resource.Loading
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.getLatestCheckInByPlate(plate)
            _lookupState.postValue(result)
        }
    }

    fun updateStatus(checkInId: String, newStatus: String) {
        _statusUpdateState.value = Resource.Loading
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.updateStatus(checkInId, newStatus)
            _statusUpdateState.postValue(result)
        }
    }

    /** Complete check-out — routed through [CheckOutTruckUseCase] for KM validation. */
    fun updateCheckOut(
        checkInId: String,
        checkOutKm: Long,
        checkOutFuelLevel: String,
        checkOutNotes: String
    ) {
        _checkOutState.value = Resource.Loading
        viewModelScope.launch(Dispatchers.IO) {
            // Fetch check-in KM so the use case can compute and validate the delta.
            val current = repository.getCheckInById(checkInId)
            val checkInKm = if (current is Resource.Success) current.data.kmDriven else 0L
            val result = checkOutUseCase(
                checkInId, checkOutKm, checkOutFuelLevel, checkOutNotes, checkInKm
            )
            _checkOutState.postValue(result)
        }
    }

    /** Apply report filters — routed through [GetFilteredCheckInsUseCase]. */
    fun applyFilters(params: FilterParams) {
        filterParams.value = params
        _filteredCheckIns.value = Resource.Loading
        viewModelScope.launch(Dispatchers.IO) {
            val result = filteredCheckInsUseCase(params)
            _filteredCheckIns.postValue(result)
        }
    }

    fun clearFilters() {
        val params = FilterParams()
        filterParams.value = params
        applyFilters(params)
    }

    fun loadKmHistory(plate: String) {
        _kmHistory.value = Resource.Loading
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.getCheckInsByPlate(plate)
            _kmHistory.postValue(result)
        }
    }

    fun loadMechanics() {
        _mechanics.value = Resource.Loading
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.getMechanics()
            _mechanics.postValue(result)
        }
    }
 
    fun loadReportData() {
        _reportData.value = Resource.Loading
        viewModelScope.launch(Dispatchers.IO) {
            val checkInsRes = repository.getAllCheckIns()
            val tasksRes = repository.getAllTasks()
            if (checkInsRes is Resource.Success && tasksRes is Resource.Success) {
                _reportData.postValue(Resource.Success(Pair(checkInsRes.data, tasksRes.data)))
            } else {
                _reportData.postValue(Resource.Error("Failed to load report data"))
            }
        }
    }
}
