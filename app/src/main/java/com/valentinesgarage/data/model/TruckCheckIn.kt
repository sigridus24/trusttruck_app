package com.valentinesgarage.data.model
 
import com.google.firebase.Timestamp
 
data class TruckCheckIn(
    val id: String = "",
    val jobCardNumber: String = "",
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

    /** Firebase Storage download URLs for condition photos captured at check-in. */
    val photoUris: List<String> = emptyList(),

    // Check-out fields — null until the vehicle is checked out
    val checkOutKm: Long? = null,
    val checkOutFuelLevel: String? = null,
    val checkOutNotes: String = "",
    val checkOutTime: Timestamp? = null,

    // KM analysis — populated on check-out
    val kmDelta: Long? = null,
    val kmFlagged: Boolean = false
)
