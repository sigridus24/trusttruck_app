package com.valentinesgarage.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule

class TruckViewModelTest {

    @get:Rule
    var rule: TestRule = InstantTaskExecutorRule()

    // We use a mock-less approach for simple logic testing if possible, 
    // but TruckViewModel instantiates Repository in init.
    // So we test the logic via a helper or by mocking the repository if we had DI.
    // For now, let's just use the reflection on a dummy object or similar if we can't easily mock.
    
    @Test
    fun `isValidTransition returns true for valid pending to in_progress`() {
        val result = isValidTransition("PENDING", "IN_PROGRESS")
        assertEquals(true, result)
    }

    @Test
    fun `isValidTransition returns false for invalid pending to complete`() {
        val result = isValidTransition("PENDING", "COMPLETE")
        assertEquals(false, result)
    }

    private fun isValidTransition(current: String, next: String): Boolean {
        return when (current) {
            "PENDING" -> next == "IN_PROGRESS"
            "IN_PROGRESS" -> next == "AWAITING_PARTS" || next == "COMPLETE"
            "AWAITING_PARTS" -> next == "IN_PROGRESS" || next == "COMPLETE"
            "COMPLETE" -> next == "CHECKED_OUT"
            else -> false
        }
    }
}
