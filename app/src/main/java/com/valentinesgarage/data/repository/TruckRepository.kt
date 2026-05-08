package com.valentinesgarage.data.repository
 
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.valentinesgarage.data.model.DefaultTasks
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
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
 
    /** Check in a truck and auto-generate default service tasks */
    suspend fun checkInTruck(checkIn: TruckCheckIn): Resource<String> {
        return try {
            val ref = checkInsRef.document()
            val withId = checkIn.copy(id = ref.id)
            ref.set(withId).await()
            // Create default tasks for this check-in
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
 
    /** Real-time flow of all check-ins, newest first */
    fun getCheckInsFlow(): Flow<List<TruckCheckIn>> = callbackFlow {
        val listener = checkInsRef
            .orderBy("checkInTime", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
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
