package com.valentinesgarage.domain.usecase

import com.valentinesgarage.data.repository.TruckRepository
import com.valentinesgarage.util.Resource

/**
 * Use case for completing the check-out of a vehicle.
 */
class CheckOutTruckUseCase(private val repository: TruckRepository) {

    /**
     * Validates and persists check-out data.
     */
    suspend operator fun invoke(
        checkInId: String,
        checkOutKm: Long,
        checkOutFuelLevel: String,
        checkOutNotes: String,
        checkInKm: Long
    ): Resource<Unit> {
        if (checkOutKm < checkInKm) {
            return Resource.Error(
                "Check-out KM ($checkOutKm) cannot be lower than check-in KM ($checkInKm)"
            )
        }
        if (checkOutFuelLevel.isBlank()) {
            return Resource.Error("Fuel level at check-out is required")
        }
        return repository.updateCheckOut(checkInId, checkOutKm, checkOutFuelLevel, checkOutNotes, checkInKm)
    }
}
