package com.valentinesgarage.ui.viewmodel
 
import androidx.lifecycle.*
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.repository.TruckRepository
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.launch
 
class TruckViewModel : ViewModel() {
 
    private val repository = TruckRepository()
 
    private val _checkInState = MutableLiveData<Resource<String>>()
    val checkInState: LiveData<Resource<String>> = _checkInState
 
    private val _updateTaskState = MutableLiveData<Resource<Unit>>()
    val updateTaskState: LiveData<Resource<Unit>> = _updateTaskState
 
    private val _reportData = MutableLiveData<Resource<Pair<List<TruckCheckIn>,
                                                            List<ServiceTask>>>>()
    val reportData: LiveData<Resource<Pair<List<TruckCheckIn>,
                                          List<ServiceTask>>>> = _reportData
 
    /** Observe live check-in list */
    val checkIns: LiveData<List<TruckCheckIn>> = liveData {
        repository.getCheckInsFlow().collect { emit(it) }
    }
 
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
 
    fun loadReportData() {
        _reportData.value = Resource.Loading
        viewModelScope.launch {
            val checkIns = repository.getAllCheckIns()
            val tasks = repository.getAllTasks()
            if (checkIns is Resource.Success && tasks is Resource.Success) {
                _reportData.value = Resource.Success(Pair(checkIns.data, tasks.data))
            } else {
                _reportData.value = Resource.Error("Failed to load report data")
            }
        }
    }
}
