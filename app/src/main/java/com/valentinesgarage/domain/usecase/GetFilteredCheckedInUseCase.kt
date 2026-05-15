package com.valentinesgarage.domain.usecase

import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.repository.TruckRepository
import com.valentinesgarage.util.Resource

/**
 * Use case for retrieving a filtered list of check-in records for the Reports screen.
 */
class GetFilteredCheckInsUseCase(private val repository: TruckRepository) {

    /**
     * Fetches check-ins that match the provided filter criteria.
     */
    suspend operator fun invoke(params: FilterParams): Resource<List<TruckCheckIn>> {
        return if (params.isEmpty()) {
            repository.getAllCheckIns()
        } else {
            repository.getFilteredCheckIns(params)
        }
    }
}
