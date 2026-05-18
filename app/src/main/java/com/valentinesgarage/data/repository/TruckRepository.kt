package com.valentinesgarage.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.valentinesgarage.data.local.AppDatabase
import com.valentinesgarage.data.local.CheckInEntity
import com.valentinesgarage.data.local.ServiceTaskEntity
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.model.User
import com.valentinesgarage.util.AppConstants
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Single source of truth: Room database.
 *
 * Firestore snapshot listeners write incoming changes directly into Room.
 * All UI reads come from Room Flows — this is why animations are smooth
 * even on first load; Room delivers data in a single synchronous recompose.
 *
 * Write operations (checkIn, updateTask, etc.) write to Firestore first,
 * then the snapshot listener propagates the change back into Room automatically.
 */
class TruckRepository(private val db: AppDatabase) {

    private val firestore = FirebaseFirestore.getInstance()
    private val checkInsRef = firestore.collection("checkIns")
    private val tasksRef = firestore.collection("tasks")
    private val usersRef = firestore.collection("users")
    private val countersRef = firestore.collection("counters")

    // Background scope for Firestore→Room sync that survives ViewModel clearing
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ─────────────────────────────────────────────────────────────────────────
    // Firestore → Room real-time sync
    // Call once from the ViewModel; the listener writes into Room automatically.
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Starts a Firestore snapshot listener that keeps Room up-to-date.
     * Returns a [Flow] that emits [Resource.Loading] once, then stays alive.
     * Cancel the returned flow to stop syncing.
     */
    fun startCheckInSync(): Flow<Resource<Unit>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = checkInsRef
            .orderBy("checkInTime", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Timber.e(err, "Firestore sync error")
                    return@addSnapshotListener
                }
                val models = snap?.documents?.mapNotNull {
                    it.toObject(TruckCheckIn::class.java)
                } ?: emptyList()

                syncScope.launch {
                    db.checkInDao().insertAll(models.map { CheckInEntity.fromModel(it) })
                    trySend(Resource.Success(Unit))
                }
            }
        awaitClose { listener.remove() }
    }

    /**
     * Starts a Firestore snapshot listener for tasks of a specific check-in,
     * writing changes directly into Room.
     */
    fun startTaskSync(checkInId: String): Flow<Resource<Unit>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = tasksRef
            .whereEqualTo("checkInId", checkInId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Timber.e(err, "Task sync error")
                    return@addSnapshotListener
                }
                val tasks = snap?.documents?.mapNotNull {
                    it.toObject(ServiceTask::class.java)
                } ?: emptyList()

                syncScope.launch {
                    db.serviceTaskDao().insertAll(tasks.map { ServiceTaskEntity.fromModel(it) })
                    trySend(Resource.Success(Unit))
                }
            }
        awaitClose { listener.remove() }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Room reads (used by ViewModels — always instant, always smooth)
    // ─────────────────────────────────────────────────────────────────────────

    fun getCheckInsFlow(params: FilterParams = FilterParams()): Flow<Resource<List<TruckCheckIn>>> {
        val baseFlow = if (!params.plate.isNullOrBlank()) {
            db.checkInDao().searchByPlate(params.plate)
        } else {
            db.checkInDao().getAllCheckIns()
        }
        return baseFlow.map { entities ->
            var list = entities.map { it.toModel() }
            // Apply in-memory date/employee filters (rare, no index needed)
            params.startDate?.let { start -> list = list.filter { it.checkInTime >= start } }
            params.endDate?.let { end -> list = list.filter { it.checkInTime <= end } }
            params.employeeId?.let { empId -> list = list.filter { it.checkedInBy == empId } }
            Resource.Success(list) as Resource<List<TruckCheckIn>>
        }
    }

    fun getTasksFlow(checkInId: String): Flow<List<ServiceTask>> =
        db.serviceTaskDao()
            .getTasksForCheckIn(checkInId)
            .map { entities -> entities.map { it.toModel() } }

    fun getCheckInByIdFlow(id: String): Flow<Resource<TruckCheckIn>> =
        db.checkInDao()
            .getCheckInById(id)
            .map { entity ->
                if (entity != null) Resource.Success(entity.toModel())
                else Resource.Error("Job card not found") as Resource<TruckCheckIn>
            }

    // ─────────────────────────────────────────────────────────────────────────
    // Write operations — Firestore first, Room updated via sync listener
    // ─────────────────────────────────────────────────────────────────────────

    private suspend fun nextJobCardNumber(): String {
        return try {
            val counterDoc = countersRef.document("jobCards")
            var nextNum = 1L
            firestore.runTransaction { tx ->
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

    /**
     * Check in a truck. Creates the check-in document + selected service task documents.
     * [selectedTasks] contains only the task names chosen by the admin at check-in time.
     * [photoUris] are Firebase Storage download URLs (already uploaded before calling this).
     */
    suspend fun checkInTruck(
        checkIn: TruckCheckIn,
        selectedTasks: List<String>,
        photoUris: List<String> = emptyList()
    ): Resource<String> {
        return try {
            val jobCardNumber = nextJobCardNumber()
            val ref = checkInsRef.document()
            val withId = checkIn.copy(
                id = ref.id,
                jobCardNumber = jobCardNumber,
                photoUris = photoUris
            )
            ref.set(withId).await()

            // Eagerly write to Room so the dashboard updates before Firestore sync round-trip
            db.checkInDao().insert(CheckInEntity.fromModel(withId))

            selectedTasks.forEach { taskName ->
                val taskRef = tasksRef.document()
                val task = ServiceTask(
                    id = taskRef.id,
                    checkInId = ref.id,
                    taskName = taskName
                )
                taskRef.set(task).await()
                db.serviceTaskDao().insert(ServiceTaskEntity.fromModel(task))
            }
            Resource.Success(ref.id)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to check in truck")
        }
    }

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
            // Eagerly update Room
            db.serviceTaskDao().insert(ServiceTaskEntity.fromModel(task))
            Resource.Success(Unit)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to update task")
        }
    }

    suspend fun updateStatus(id: String, status: String): Resource<Unit> {
        return try {
            checkInsRef.document(id).update("status", status).await()
            // Eagerly update Room — fetch existing and update status
            val existing = db.checkInDao().getCheckInByIdOnce(id)
            if (existing != null) {
                db.checkInDao().insert(existing.copy(status = status))
            }
            Resource.Success(Unit)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to update status")
        }
    }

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
            val now = Timestamp.now()
            val updates = mapOf(
                "checkOutKm" to checkOutKm,
                "checkOutFuelLevel" to checkOutFuelLevel,
                "checkOutNotes" to checkOutNotes,
                "checkOutTime" to now,
                "kmDelta" to delta,
                "kmFlagged" to flagged,
                "status" to AppConstants.Status.CHECKED_OUT.value
            )
            checkInsRef.document(checkInId).update(updates).await()
            
            // Eagerly update Room
            val existing = db.checkInDao().getCheckInByIdOnce(checkInId)
            if (existing != null) {
                db.checkInDao().insert(existing.copy(
                    checkOutKm = checkOutKm,
                    checkOutFuelLevel = checkOutFuelLevel,
                    checkOutNotes = checkOutNotes,
                    checkOutTimeSecs = now.seconds,
                    kmDelta = delta,
                    kmFlagged = flagged,
                    status = AppConstants.Status.CHECKED_OUT.value
                ))
            }
            Resource.Success(Unit)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to complete check-out")
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // One-shot fetches (used for lookup / reports — not UI-critical path)
    // ─────────────────────────────────────────────────────────────────────────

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

    suspend fun getCheckInsByPlate(plate: String): Resource<List<TruckCheckIn>> {
        return try {
            val snap = checkInsRef
                .whereEqualTo("truckPlate", plate.uppercase())
                .orderBy("checkInTime", Query.Direction.ASCENDING)
                .get().await()
            val list = snap.documents.mapNotNull { it.toObject(TruckCheckIn::class.java) }
            Resource.Success(list)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Failed to fetch vehicle history")
        }
    }

    suspend fun getFilteredCheckIns(params: FilterParams): Resource<List<TruckCheckIn>> {
        return try {
            var query: Query = checkInsRef.orderBy("checkInTime", Query.Direction.DESCENDING)
            params.startDate?.let { query = query.whereGreaterThanOrEqualTo("checkInTime", it) }
            params.endDate?.let { query = query.whereLessThanOrEqualTo("checkInTime", it) }
            if (!params.plate.isNullOrBlank()) {
                query = query.whereEqualTo("truckPlate", params.plate.uppercase())
            }
            if (!params.employeeId.isNullOrBlank()) {
                query = query.whereEqualTo("checkedInBy", params.employeeId)
            }
            val snap = query.get().await()
            val list = snap.documents.mapNotNull { it.toObject(TruckCheckIn::class.java) }
            Resource.Success(list)
        } catch (e: FirebaseFirestoreException) {
            Timber.e(e)
            if (e.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                Resource.Error("Index required! Check Logcat for the URL to create a composite index for this filter.")
            } else {
                Resource.Error(e.message ?: "Database error")
            }
        } catch (e: Exception) {
            Timber.e(e)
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

    suspend fun getAllCheckIns(): Resource<List<TruckCheckIn>> {
        return try {
            val snap = checkInsRef
                .orderBy("checkInTime", Query.Direction.DESCENDING)
                .get().await()
            val list = snap.documents.mapNotNull { it.toObject(TruckCheckIn::class.java) }
            Resource.Success(list)
        } catch (e: Exception) { Resource.Error(e.message ?: "Error") }
    }

    suspend fun getAllTasks(): Resource<List<ServiceTask>> {
        return try {
            val list = db.serviceTaskDao().getAllTasksOnce().map { it.toModel() }
            Resource.Success(list)
        } catch (e: Exception) { Resource.Error(e.message ?: "Error") }
    }

    suspend fun addCustomTask(checkInId: String, taskName: String): Resource<Unit> {
        return try {
            val taskRef = tasksRef.document()
            val task = ServiceTask(
                id = taskRef.id,
                checkInId = checkInId,
                taskName = taskName
            )
            taskRef.set(task).await()
            db.serviceTaskDao().insert(ServiceTaskEntity.fromModel(task))
            Resource.Success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to add custom task")
            Resource.Error(e.message ?: "Failed to add task")
        }
    }

    companion object {
        const val KM_FLAG_THRESHOLD = 500L
    }
}
