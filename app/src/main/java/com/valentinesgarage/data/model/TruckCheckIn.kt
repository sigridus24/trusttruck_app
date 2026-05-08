package com.valentinesgarage.data.model
 
import com.google.firebase.Timestamp
 
data class TruckCheckIn(
    val id: String = "",
    val truckPlate: String = "",
    val driverName: String = "",
    val kmDriven: Long = 0L,
    val condition: String = "",      // e.g. "Good", "Fair", "Poor"
    val conditionNotes: String = "", // detailed description
    val checkInTime: Timestamp = Timestamp.now(),
    val checkedInBy: String = "",    // User uid
    val checkedInByName: String = "",
    val status: String = "PENDING"  // "PENDING", "IN_PROGRESS", "COMPLETED"
)
