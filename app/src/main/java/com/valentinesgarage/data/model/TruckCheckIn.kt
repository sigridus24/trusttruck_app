package com.valentinesgarage.data.model
 
import com.google.firebase.Timestamp
 
data class TruckCheckIn(
    val id: String = "",
    val truckPlate: String = "",
    val make: String = "",
    val model: String = "",
    val driverName: String = "",
    val ownerPhone: String = "",
    val kmDriven: Long = 0L,
    val fuelLevel: String = "",
    val condition: String = "",
    val conditionNotes: String = "",
    val estimatedTime: String = "",
    val checkInTime: Timestamp = Timestamp.now(),
    val checkedInBy: String = "",
    val checkedInByName: String = "",
    val status: String = "PENDING",
    val checkOutKm: Long? = null,
    val checkOutFuel: String? = null,
    val checkOutConditionNotes: String? = null,
    val checkOutTime: Timestamp? = null
)
