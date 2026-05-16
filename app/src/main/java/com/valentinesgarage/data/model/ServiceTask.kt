package com.valentinesgarage.data.model
 
import com.google.firebase.Timestamp
import com.google.firebase.firestore.PropertyName
 
data class ServiceTask(
    var id: String = "",
    var checkInId: String = "",
    var taskName: String = "",
    @get:PropertyName("isCompleted") @set:PropertyName("isCompleted")
    var isCompleted: Boolean = false,
    var notes: String = "",
    var completedBy: String = "",
    var completedByName: String = "",
    var completedAt: Timestamp? = null
) {
    // Alias for Firestore if it uses 'completed' instead of 'isCompleted'
    @PropertyName("completed")
    fun setCompletedAlias(value: Boolean) {
        this.isCompleted = value
    }
}
 

object DefaultTasks {
    val tasks = listOf(
        "Engine Oil Change",
        "Oil Filter Replacement",
        "Air Filter Check/Replace",
        "Brake Inspection",
        "Tyre Pressure & Condition",
        "Battery Check",
        "Coolant Level Check",
        "Lights & Electrical Check",
        "Windscreen & Wipers",
        "Transmission Fluid Check",
        "Wheel Alignment Check",
        "Exhaust System Inspection"
    )
}
