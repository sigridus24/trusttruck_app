package com.valentinesgarage.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.valentinesgarage.data.model.TruckCheckIn
import com.google.firebase.Timestamp

@Entity(tableName = "check_ins")
data class CheckInEntity(
    @PrimaryKey val id: String,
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
    // Timestamp stored as epoch seconds
    val checkInTimeSecs: Long = 0L,
    val checkInTimeNanos: Int = 0,
    val checkedInBy: String = "",
    val checkedInByName: String = "",
    val status: String = "PENDING",
    // Photo URIs (Firebase Storage download URLs), pipe-separated
    val photoUrisRaw: String = "",
    // Check-out fields
    val checkOutKm: Long? = null,
    val checkOutFuelLevel: String? = null,
    val checkOutNotes: String = "",
    val checkOutTimeSecs: Long? = null,
    val kmDelta: Long? = null,
    val kmFlagged: Boolean = false
) {
    val photoUris: List<String>
        get() = if (photoUrisRaw.isBlank()) emptyList()
                else photoUrisRaw.split("|").filter { it.isNotBlank() }

    fun toModel(): TruckCheckIn = TruckCheckIn(
        id = id,
        jobCardNumber = jobCardNumber,
        truckPlate = truckPlate,
        make = make,
        model = model,
        driverName = driverName,
        ownerPhone = ownerPhone,
        kmDriven = kmDriven,
        fuelLevel = fuelLevel,
        condition = condition,
        conditionNotes = conditionNotes,
        estimatedTime = estimatedTime,
        checkInTime = Timestamp(checkInTimeSecs, checkInTimeNanos),
        checkedInBy = checkedInBy,
        checkedInByName = checkedInByName,
        status = status,
        photoUris = photoUris,
        checkOutKm = checkOutKm,
        checkOutFuelLevel = checkOutFuelLevel,
        checkOutNotes = checkOutNotes,
        checkOutTime = checkOutTimeSecs?.let { Timestamp(it, 0) },
        kmDelta = kmDelta,
        kmFlagged = kmFlagged
    )

    companion object {
        fun fromModel(m: TruckCheckIn): CheckInEntity = CheckInEntity(
            id = m.id,
            jobCardNumber = m.jobCardNumber,
            truckPlate = m.truckPlate,
            make = m.make,
            model = m.model,
            driverName = m.driverName,
            ownerPhone = m.ownerPhone,
            kmDriven = m.kmDriven,
            fuelLevel = m.fuelLevel,
            condition = m.condition,
            conditionNotes = m.conditionNotes,
            estimatedTime = m.estimatedTime,
            checkInTimeSecs = m.checkInTime.seconds,
            checkInTimeNanos = m.checkInTime.nanoseconds,
            checkedInBy = m.checkedInBy,
            checkedInByName = m.checkedInByName,
            status = m.status,
            photoUrisRaw = m.photoUris.joinToString("|"),
            checkOutKm = m.checkOutKm,
            checkOutFuelLevel = m.checkOutFuelLevel,
            checkOutNotes = m.checkOutNotes,
            checkOutTimeSecs = m.checkOutTime?.seconds,
            kmDelta = m.kmDelta,
            kmFlagged = m.kmFlagged
        )
    }
}
