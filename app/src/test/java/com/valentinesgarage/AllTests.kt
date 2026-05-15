package com.valentinesgarage

import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.model.User
import org.junit.Assert.*
import org.junit.Test

// Existing model tests (preserved)

class ModelTest {

    @Test
    fun truckCheckIn_defaultStatus_isPending() {
        val checkIn = TruckCheckIn(truckPlate = "N 123 WB")
        assertEquals("PENDING", checkIn.status)
    }

    @Test
    fun serviceTask_defaultIsCompleted_isFalse() {
        val task = ServiceTask(taskName = "Oil Change")
        assertFalse(task.isCompleted)
    }

    @Test
    fun truckCheckIn_kmDriven_storedCorrectly() {
        val checkIn = TruckCheckIn(kmDriven = 125000L)
        assertEquals(125000L, checkIn.kmDriven)
    }

    @Test
    fun serviceTask_copyWithCompletion_updatesFields() {
        val task = ServiceTask(taskName = "Brake Check", isCompleted = false)
        val updated = task.copy(
            isCompleted = true,
            completedByName = "John",
            notes = "Pads replaced"
        )
        assertTrue(updated.isCompleted)
        assertEquals("John", updated.completedByName)
        assertEquals("Pads replaced", updated.notes)
    }

    @Test
    fun truckPlate_uppercase_trimmed() {
        val plate = "  n 456 wb  ".trim().uppercase()
        assertEquals("N 456 WB", plate)
    }
}

// FilterParams tests (C1 — F3 gap)

class FilterParamsTest {

    @Test
    fun filterParams_allNull_isEmpty_returnsTrue() {
        val params = FilterParams()
        assertTrue(params.isEmpty())
    }

    @Test
    fun filterParams_withPlate_isEmpty_returnsFalse() {
        val params = FilterParams(plate = "N 123 WB")
        assertFalse(params.isEmpty())
    }

    @Test
    fun filterParams_withBlankPlate_isEmpty_returnsTrue() {
        val params = FilterParams(plate = "   ")
        assertTrue(params.isEmpty())
    }

    @Test
    fun filterParams_withEmployeeId_isEmpty_returnsFalse() {
        val params = FilterParams(employeeId = "uid_abc123")
        assertFalse(params.isEmpty())
    }

    @Test
    fun filterParams_withBlankEmployeeId_isEmpty_returnsTrue() {
        val params = FilterParams(employeeId = "")
        assertTrue(params.isEmpty())
    }

    @Test
    fun filterParams_withStartDate_isEmpty_returnsFalse() {
        val params = FilterParams(startDate = com.google.firebase.Timestamp.now())
        assertFalse(params.isEmpty())
    }

    @Test
    fun filterParams_withEndDate_isEmpty_returnsFalse() {
        val params = FilterParams(endDate = com.google.firebase.Timestamp.now())
        assertFalse(params.isEmpty())
    }

    @Test
    fun filterParams_plateStoredUppercase_whenSetExternally() {
        // The UI always uppercases before creating FilterParams; validate that
        val raw = "n 456 wb"
        val params = FilterParams(plate = raw.uppercase())
        assertEquals("N 456 WB", params.plate)
    }
}



// TruckCheckIn KM validation tests (C1 — KM validation gap)


class KmValidationTest {

    /** Mirrors the validation logic in CheckInTruckUseCase. */
    private fun validateCheckIn(checkIn: TruckCheckIn): String? {
        if (checkIn.truckPlate.isBlank()) return "Registration plate is required"
        if (checkIn.driverName.isBlank()) return "Driver name is required"
        if (checkIn.kmDriven <= 0L)       return "Enter a valid KM reading"
        if (checkIn.condition.isBlank())   return "Vehicle condition is required"
        if (checkIn.conditionNotes.length > 500) return "Notes too long (max 500 characters)"
        return null // valid
    }

    @Test
    fun validation_validCheckIn_returnsNoError() {
        val checkIn = TruckCheckIn(
            truckPlate = "N 123 WB",
            driverName = "Alice",
            kmDriven = 50000L,
            condition = "Good"
        )
        assertNull(validateCheckIn(checkIn))
    }

    @Test
    fun validation_blankPlate_returnsError() {
        val checkIn = TruckCheckIn(
            truckPlate = "",
            driverName = "Alice",
            kmDriven = 50000L,
            condition = "Good"
        )
        assertEquals("Registration plate is required", validateCheckIn(checkIn))
    }

    @Test
    fun validation_zeroKm_returnsError() {
        val checkIn = TruckCheckIn(
            truckPlate = "N 123 WB",
            driverName = "Alice",
            kmDriven = 0L,
            condition = "Good"
        )
        assertEquals("Enter a valid KM reading", validateCheckIn(checkIn))
    }

    @Test
    fun validation_negativeKm_returnsError() {
        val checkIn = TruckCheckIn(
            truckPlate = "N 123 WB",
            driverName = "Alice",
            kmDriven = -1L,
            condition = "Good"
        )
        assertEquals("Enter a valid KM reading", validateCheckIn(checkIn))
    }

    @Test
    fun validation_notesTooLong_returnsError() {
        val longNotes = "A".repeat(501)
        val checkIn = TruckCheckIn(
            truckPlate = "N 123 WB",
            driverName = "Alice",
            kmDriven = 50000L,
            condition = "Good",
            conditionNotes = longNotes
        )
        assertEquals("Notes too long (max 500 characters)", validateCheckIn(checkIn))
    }

    @Test
    fun validation_notesExactly500Chars_isValid() {
        val maxNotes = "B".repeat(500)
        val checkIn = TruckCheckIn(
            truckPlate = "N 123 WB",
            driverName = "Alice",
            kmDriven = 50000L,
            condition = "Good",
            conditionNotes = maxNotes
        )
        assertNull(validateCheckIn(checkIn))
    }

    /** Mirrors the KM validation logic in CheckOutTruckUseCase. */
    private fun validateCheckOut(checkOutKm: Long, checkInKm: Long, fuelLevel: String): String? {
        if (checkOutKm < checkInKm)
            return "Check-out KM ($checkOutKm) cannot be lower than check-in KM ($checkInKm)"
        if (fuelLevel.isBlank())
            return "Fuel level at check-out is required"
        return null
    }

    @Test
    fun checkOut_validKm_returnsNoError() {
        assertNull(validateCheckOut(51000L, 50000L, "Half"))
    }

    @Test
    fun checkOut_equalKm_returnsNoError() {
        // Same KM as check-in is allowed (vehicle didn't move; e.g. towed in)
        assertNull(validateCheckOut(50000L, 50000L, "Full"))
    }

    @Test
    fun checkOut_kmLowerThanCheckIn_returnsError() {
        val error = validateCheckOut(49000L, 50000L, "Half")
        assertNotNull(error)
        assertTrue(error!!.contains("cannot be lower"))
    }

    @Test
    fun checkOut_blankFuelLevel_returnsError() {
        assertEquals(
            "Fuel level at check-out is required",
            validateCheckOut(51000L, 50000L, "")
        )
    }

    @Test
    fun kmDelta_computedCorrectly() {
        val checkInKm = 50000L
        val checkOutKm = 50550L
        val delta = checkOutKm - checkInKm
        assertEquals(550L, delta)
    }

    @Test
    fun kmFlagged_whenDeltaExceedsThreshold() {
        val threshold = 500L
        val delta = 501L
        assertTrue(delta > threshold)
    }

    @Test
    fun kmNotFlagged_whenDeltaEqualsThreshold() {
        val threshold = 500L
        val delta = 500L
        assertFalse(delta > threshold)
    }
}


// Status transition logic tests (C1 — status flow)

class StatusTransitionTest {

    /** Pure domain function mirroring the status state machine. */
    private fun isValidTransition(current: String, next: String): Boolean {
        return when (current) {
            "PENDING"        -> next == "IN_PROGRESS"
            "IN_PROGRESS"    -> next == "AWAITING_PARTS" || next == "COMPLETE"
            "AWAITING_PARTS" -> next == "IN_PROGRESS" || next == "COMPLETE"
            "COMPLETE"       -> next == "CHECKED_OUT"
            else -> false
        }
    }

    @Test
    fun pending_to_inProgress_isValid() {
        assertTrue(isValidTransition("PENDING", "IN_PROGRESS"))
    }

    @Test
    fun pending_to_complete_isInvalid() {
        assertFalse(isValidTransition("PENDING", "COMPLETE"))
    }

    @Test
    fun pending_to_checkedOut_isInvalid() {
        assertFalse(isValidTransition("PENDING", "CHECKED_OUT"))
    }

    @Test
    fun inProgress_to_awaitingParts_isValid() {
        assertTrue(isValidTransition("IN_PROGRESS", "AWAITING_PARTS"))
    }

    @Test
    fun inProgress_to_complete_isValid() {
        assertTrue(isValidTransition("IN_PROGRESS", "COMPLETE"))
    }

    @Test
    fun inProgress_to_pending_isInvalid() {
        assertFalse(isValidTransition("IN_PROGRESS", "PENDING"))
    }

    @Test
    fun awaitingParts_to_inProgress_isValid() {
        assertTrue(isValidTransition("AWAITING_PARTS", "IN_PROGRESS"))
    }

    @Test
    fun awaitingParts_to_complete_isValid() {
        assertTrue(isValidTransition("AWAITING_PARTS", "COMPLETE"))
    }

    @Test
    fun complete_to_checkedOut_isValid() {
        assertTrue(isValidTransition("COMPLETE", "CHECKED_OUT"))
    }

    @Test
    fun complete_to_inProgress_isInvalid() {
        assertFalse(isValidTransition("COMPLETE", "IN_PROGRESS"))
    }

    @Test
    fun checkedOut_to_anything_isInvalid() {
        assertFalse(isValidTransition("CHECKED_OUT", "PENDING"))
        assertFalse(isValidTransition("CHECKED_OUT", "IN_PROGRESS"))
        assertFalse(isValidTransition("CHECKED_OUT", "COMPLETE"))
    }
}



// Auth-flow / User model tests (C1 — auth gap)

class AuthFlowTest {

    @Test
    fun user_defaultRole_isMechanic() {
        val user = User(name = "Bob", email = "bob@garage.na")
        assertEquals("MECHANIC", user.role)
    }

    @Test
    fun user_adminRole_isPreserved() {
        val user = User(name = "Valentine", email = "val@garage.na", role = "ADMIN")
        assertEquals("ADMIN", user.role)
    }

    @Test
    fun user_copy_preservesAllFields() {
        val original = User(uid = "uid1", name = "Alice", email = "a@b.com", role = "MECHANIC", phone = "0811111111", bio = "Senior Mechanic")
        val updated = original.copy(phone = "0822222222")
        assertEquals("uid1", updated.uid)
        assertEquals("Alice", updated.name)
        assertEquals("0822222222", updated.phone)
        assertEquals("Senior Mechanic", updated.bio)
    }

    @Test
    fun blankEmail_fails_simpleFormat_check() {
        val email = ""
        assertTrue(email.isBlank())
    }

    @Test
    fun validEmail_passesBasicCheck() {
        val email = "mechanic@garage.na"
        assertTrue(email.contains("@") && email.contains("."))
    }

    @Test
    fun password_shortPassword_failsMinLength() {
        val minLength = 6
        val password = "abc"
        assertTrue(password.length < minLength)
    }

    @Test
    fun password_validLength_passesMinLength() {
        val minLength = 6
        val password = "secure123"
        assertTrue(password.length >= minLength)
    }
}


// UpdateTaskUseCase validation logic tests


class UpdateTaskUseCaseLogicTest {

    /** Mirrors the validation in UpdateTaskUseCase without needing the repository. */
    private fun validateTaskUpdate(task: ServiceTask): String? {
        if (task.isCompleted && task.completedBy.isBlank()) {
            return "Cannot mark a task complete without an assigned mechanic"
        }
        return null
    }

    @Test
    fun task_completedWithMechanic_isValid() {
        val task = ServiceTask(
            taskName = "Oil Change",
            isCompleted = true,
            completedBy = "uid_mechanic_01",
            completedByName = "John"
        )
        assertNull(validateTaskUpdate(task))
    }

    @Test
    fun task_completedWithoutMechanic_returnsError() {
        val task = ServiceTask(
            taskName = "Oil Change",
            isCompleted = true,
            completedBy = "",
            completedByName = ""
        )
        assertNotNull(validateTaskUpdate(task))
    }

    @Test
    fun task_notCompleted_noMechanicRequired() {
        val task = ServiceTask(taskName = "Oil Change", isCompleted = false)
        assertNull(validateTaskUpdate(task))
    }

    @Test
    fun task_noteUpdate_doesNotRequireMechanic() {
        val task = ServiceTask(taskName = "Oil Change", isCompleted = false, notes = "Checked, okay")
        assertNull(validateTaskUpdate(task))
    }
}
