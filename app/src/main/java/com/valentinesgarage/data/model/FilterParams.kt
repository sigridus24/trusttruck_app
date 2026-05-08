package com.valentinesgarage.data.model
 
import com.google.firebase.Timestamp
 
data class FilterParams(
    val startDate: Timestamp? = null,
    val endDate: Timestamp? = null,
    val plate: String? = null,
    val employeeId: String? = null
) {
    fun isEmpty(): Boolean = startDate == null && endDate == null && plate.isNullOrBlank() && employeeId.isNullOrBlank()
}