package com.valentinesgarage.data.model
 
import com.google.firebase.Timestamp
 
data class ServiceTask(
    val id: String = "",
    val checkInId: String = "",
    val taskName: String = "",
    val isCompleted: Boolean = false,
    val notes: String = "",
    val completedBy: String = "",     // mechanic uid
    val completedByName: String = "", // mechanic display name
    val completedAt: Timestamp? = null
)
 
// Default tasks for every truck service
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