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
    private val countersRef = db.collection("counters")

    /**
     * generates the next sequential job card number using a Firestore atomic counter.
     * returns a formatted string such as "JC-000042".
     */
    private suspend fun nextJobCardNumber(): String {
        return try {
            val counterDoc = countersRef.document("jobCards")
            var nextNum = 1L
            db.runTransaction { tx ->
                val snap = tx.get(counterDoc)
                nextNum = (snap.getLong("count") ?: 0L) + 1L
                tx.set(counterDoc, mapOf("count" to nextNum))
            }.await()
            "JC-%06d".format(nextNum)
        } catch (e: Exception) {
            Timber.e(e, "Failed to generate job card number, using timestamp fallback")
            "JC-${System.currentTimeMillis()}"
        }
    }
 
    /** Check in a truck and auto-generate default service tasks */
    suspend fun checkInTruck(checkIn: TruckCheckIn): Resource<String> {
        return try {
            val jobCardNumber = nextJobCardNumber()
            val ref = checkInsRef.document()
            val withId = checkIn.copy(id = ref.id, jobCardNumber = jobCardNumber)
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
                Timber.e(err, "Error fetching check-ins. If this is a 'FAILED_PRECONDITION', you likely need to create a Firestore index. Check the logcat for a URL.")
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

    /**
     * Records the check-out details for a vehicle, including odometer reading, fuel level,
     * condition notes, and computes the KM delta. Flags the record if the delta exceeds
     * [KM_FLAG_THRESHOLD] kilometres, indicating possible vehicle misuse.
     */
    suspend fun updateCheckOut(
        checkInId: String,
        checkOutKm: Long,
        checkOutFuelLevel: String,
        checkOutNotes: String,
        checkInKm: Long
    ): Resource<Unit> {
        return try {
            val delta = checkOutKm - checkInKm
            val flagged = delta > KM_FLAG_THRESHOLD
            if (flagged) {
                Timber.w("KM flag triggered on $checkInId: delta=$delta km (threshold=$KM_FLAG_THRESHOLD)")
            }
            val updates = mapOf(
                "checkOutKm" to checkOutKm,
                "checkOutFuelLevel" to checkOutFuelLevel,
                "checkOutNotes" to checkOutNotes,
                "checkOutTime" to Timestamp.now(),
                "kmDelta" to delta,
                "kmFlagged" to flagged,
                "status" to AppConstants.Status.CHECKED_OUT.value
            )
            checkInsRef.document(checkInId).update(updates).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to complete check-out")
        }
    }

    /**
     * Returns all check-ins for a specific vehicle plate, ordered by check-in time ascending.
     */
    suspend fun getCheckInsByPlate(plate: String): Resource<List<TruckCheckIn>> {
        return try {
            val snap = checkInsRef
                .whereEqualTo("truckPlate", plate.uppercase())
                .orderBy("checkInTime", Query.Direction.ASCENDING)
                .get().await()
            val list = snap.documents.mapNotNull { it.toObject(TruckCheckIn::class.java) }
            Resource.Success(list)
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch vehicle history. Check index requirements.")
            Resource.Error(e.message ?: "Failed to fetch vehicle history")
        }
    }

    /**
     * Fetches check-ins matching the given [FilterParams]. Supports filtering by:
     * - Date range (startDate / endDate)
     * - Vehicle plate (exact match, uppercase)
     * - Employee UID (checkedInBy)
     *
     * Filters that are null or blank are ignored. When no filters are set,
     * returns all check-ins ordered by check-in time descending.
     */
    suspend fun getFilteredCheckIns(params: FilterParams): Resource<List<TruckCheckIn>> {
        return try {
            var query: Query = checkInsRef.orderBy("checkInTime", Query.Direction.DESCENDING)

            params.startDate?.let { query = query.whereGreaterThanOrEqualTo("checkInTime", it) }
            params.endDate?.let   { query = query.whereLessThanOrEqualTo("checkInTime", it) }
            if (!params.plate.isNullOrBlank()) {
                query = query.whereEqualTo("truckPlate", params.plate.uppercase())
            }
            if (!params.employeeId.isNullOrBlank()) {
                query = query.whereEqualTo("checkedInBy", params.employeeId)
            }

            val snap = query.get().await()
            val list = snap.documents.mapNotNull { it.toObject(TruckCheckIn::class.java) }
            Resource.Success(list)
        } catch (e: Exception) {
            Timber.e(e, "Failed to filter check-ins. If this is a 'FAILED_PRECONDITION', you likely need to create a Firestore index. Check the logcat for a URL.")
            Resource.Error(e.message ?: "Failed to filter check-ins")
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

    companion object {
        /**
         * KM delta threshold above which a check-out is flagged for possible vehicle misuse.
         * Default is 500 km.
         */
        const val KM_FLAG_THRESHOLD = 500L
    }
}
