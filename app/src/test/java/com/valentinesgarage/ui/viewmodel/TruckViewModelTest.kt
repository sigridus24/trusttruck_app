package com.valentinesgarage.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.util.Resource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule

class TruckViewModelTest {

    @get:Rule
    var rule: TestRule = InstantTaskExecutorRule()

    @Test
    fun `isValidTransition returns true for valid pending to in_progress`() {
        val viewModel = TruckViewModel()
        val method = viewModel.javaClass.getDeclaredMethod("isValidTransition", String::class.java, String::class.java)
        method.isAccessible = true
        val result = method.invoke(viewModel, "PENDING", "IN_PROGRESS") as Boolean
        assertEquals(true, result)
    }

    @Test
    fun `isValidTransition returns false for invalid pending to complete`() {
        val viewModel = TruckViewModel()
        val method = viewModel.javaClass.getDeclaredMethod("isValidTransition", String::class.java, String::class.java)
        method.isAccessible = true
        val result = method.invoke(viewModel, "PENDING", "COMPLETE") as Boolean
        assertEquals(false, result)
    }
}
