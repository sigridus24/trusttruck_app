package com.valentinesgarage.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.firebase.Timestamp
import com.valentinesgarage.data.model.TruckCheckIn

@Entity(tableName = "check_ins")
data class CheckInEntity(
    @PrimaryKey val id: String,
    val jobCardNumber: String,
    val truckPlate: String,
    val make: String,
    val model: String,
    val driverName: String,
    val ownerPhone: String,
    val kmDriven: Long,
    val fuelLevel: String,
    val condition: String,
    val conditionNotes: String,
    val estimatedTime: String,
    val checkInTimeSecs: Long,
    val checkedInBy: String,
    val checkedInByName: String,
    val status: String,
    val photoUris: List<String>,
    val checkOutKm: Long?,
    val checkOutFuelLevel: String?,
    val checkOutNotes: String,
    val checkOutTimeSecs: Long?,
    val kmDelta: Long?,
    val kmFlagged: Boolean
) {
    fun toModel() = TruckCheckIn(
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
        checkInTime = Timestamp(checkInTimeSecs, 0),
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
        fun fromModel(model: TruckCheckIn) = CheckInEntity(
            id = model.id,
            jobCardNumber = model.jobCardNumber,
            truckPlate = model.truckPlate,
            make = model.make,
            model = model.model,
            driverName = model.driverName,
            ownerPhone = model.ownerPhone,
            kmDriven = model.kmDriven,
            fuelLevel = model.fuelLevel,
            condition = model.condition,
            conditionNotes = model.conditionNotes,
            estimatedTime = model.estimatedTime,
            checkInTimeSecs = model.checkInTime.seconds,
            checkedInBy = model.checkedInBy,
            checkedInByName = model.checkedInByName,
            status = model.status,
            photoUris = model.photoUris,
            checkOutKm = model.checkOutKm,
            checkOutFuelLevel = model.checkOutFuelLevel,
            checkOutNotes = model.checkOutNotes,
            checkOutTimeSecs = model.checkOutTime?.seconds,
            kmDelta = model.kmDelta,
            kmFlagged = model.kmFlagged
        )
    }
}
