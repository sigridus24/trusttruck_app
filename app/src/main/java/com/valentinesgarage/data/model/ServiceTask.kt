package com.valentinesgarage.data.model
 
import com.google.firebase.Timestamp
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.Exclude
 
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
    /**
     * Legacy support for "completed" field in Firestore.
     * Maps "completed" -> "isCompleted".
     */
    @get:Exclude
    @set:PropertyName("completed")
    var completedLegacy: Boolean
        get() = isCompleted
        set(value) { isCompleted = value }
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
