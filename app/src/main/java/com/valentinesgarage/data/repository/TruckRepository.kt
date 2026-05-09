package com.valentinesgarage.data.repository
 
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.valentinesgarage.data.model.DefaultTasks
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.model.User
import com.valentinesgarage.util.AppConstants
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber
 
class TruckRepository {
 
    private val db = FirebaseFirestore.getInstance()
    private val checkInsRef = db.collection("checkIns")
    private val tasksRef = db.collection("tasks")
    private val usersRef = db.collection("users")
 
    /** Check in a truck and auto-generate default service tasks */
    suspend fun checkInTruck(checkIn: TruckCheckIn): Resource<String> {
        return try {
            val ref = checkInsRef.document()
            val withId = checkIn.copy(id = ref.id)
            ref.set(withId).await()

            DefaultTasks.tasks.forEach { taskName ->
                val taskRef = tasksRef.document()
                val task = ServiceTask(
                    id = taskRef.id,
                    checkInId = ref.id,
                    taskName = taskName
                )
                taskRef.set(task).await()
            }
            Resource.Success(ref.id)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to check in truck")
        }
    }
 
    /** Real-time flow of filtered check-ins, newest first */
    fun getCheckInsFlow(params: FilterParams = FilterParams()): Flow<List<TruckCheckIn>> = callbackFlow {
        var query: Query = checkInsRef.orderBy("checkInTime", Query.Direction.DESCENDING)
        
        params.startDate?.let { query = query.whereGreaterThanOrEqualTo("checkInTime", it) }
        params.endDate?.let { query = query.whereLessThanOrEqualTo("checkInTime", it) }
        params.employeeId?.let { query = query.whereEqualTo("checkedInBy", it) }
        params.plate?.let { query = query.whereEqualTo("truckPlate", it.uppercase()) }

        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) { 
                Timber.e(err, "Error fetching check-ins")
                close(err)
                return@addSnapshotListener 
            }
            val list = snap?.documents?.mapNotNull {
                it.toObject(TruckCheckIn::class.java)
            } ?: emptyList()
            trySend(list)
        }
        awaitClose { listener.remove() }
    }
 
    /** Real-time flow of tasks for a specific check-in */
    fun getTasksFlow(checkInId: String): Flow<List<ServiceTask>> = callbackFlow {
        val listener = tasksRef
            .whereEqualTo("checkInId", checkInId)
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                val list = snap?.documents?.mapNotNull {
                    it.toObject(ServiceTask::class.java)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }
 
    /** Mark a task complete / incomplete and record who did it */
    suspend fun updateTask(task: ServiceTask): Resource<Unit> {
        return try {
            val updates = mapOf(
                "isCompleted" to task.isCompleted,
                "notes" to task.notes,
                "completedBy" to task.completedBy,
                "completedByName" to task.completedByName,
                "completedAt" to if (task.isCompleted) Timestamp.now() else null
            )
            tasksRef.document(task.id).update(updates).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to update task")
        }
    }

    suspend fun getCheckInById(id: String): Resource<TruckCheckIn> {
        return try {
            val doc = checkInsRef.document(id).get().await()
            val checkIn = doc.toObject(TruckCheckIn::class.java)
            if (checkIn != null) Resource.Success(checkIn)
            else Resource.Error("Job card not found")
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to fetch job card")
        }
    }

    suspend fun getLatestCheckInByPlate(plate: String): Resource<TruckCheckIn> {
        return try {
            val snap = checkInsRef
                .whereEqualTo("truckPlate", plate.uppercase())
                .orderBy("checkInTime", Query.Direction.DESCENDING)
                .limit(1)
                .get().await()
            val doc = snap.documents.firstOrNull()
            val checkIn = doc?.toObject(TruckCheckIn::class.java)
            if (checkIn != null) Resource.Success(checkIn)
            else Resource.Error("No previous record found for this plate")
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Error looking up plate")
        }
    }

    suspend fun updateStatus(id: String, status: String): Resource<Unit> {
        return try {
            checkInsRef.document(id).update("status", status).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to update status")
        }
    }

    suspend fun completeCheckOut(id: String, km: Long, fuel: String, notes: String): Resource<Unit> {
        return try {
            val updates = mapOf(
                "checkOutKm" to km,
                "checkOutFuel" to fuel,
                "checkOutConditionNotes" to notes,
                "checkOutTime" to Timestamp.now(),
                "status" to AppConstants.Status.CHECKED_OUT.value
            )
            checkInsRef.document(id).update(updates).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to check out truck")
        }
    }

    suspend fun getMechanics(): Resource<List<User>> {
        return try {
            val snap = usersRef.whereEqualTo("role", "MECHANIC").get().await()
            val list = snap.documents.mapNotNull { it.toObject(User::class.java) }
            Resource.Success(list)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to fetch mechanics")
        }
    }
 
    /** Get all check-ins once (for reports) */
    suspend fun getAllCheckIns(): Resource<List<TruckCheckIn>> {
        return try {
            val snap = checkInsRef
                .orderBy("checkInTime", Query.Direction.DESCENDING)
                .get().await()
            val list = snap.documents.mapNotNull { it.toObject(TruckCheckIn::class.java) }
            Resource.Success(list)
        } catch (e: Exception) { Resource.Error(e.message ?: "Error") }
    }
 
    /** Get all tasks once (for reports) */
    suspend fun getAllTasks(): Resource<List<ServiceTask>> {
        return try {
            val snap = tasksRef.get().await()
            val list = snap.documents.mapNotNull { it.toObject(ServiceTask::class.java) }
            Resource.Success(list)
        } catch (e: Exception) { Resource.Error(e.message ?: "Error") }
    }
}
