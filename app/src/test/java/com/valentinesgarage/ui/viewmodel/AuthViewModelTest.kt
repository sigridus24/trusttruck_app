package com.valentinesgarage.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()

    @Mock
    private lateinit var repository: AuthRepository

    private lateinit var viewModel: AuthViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        Dispatchers.setMain(testDispatcher)
        viewModel = AuthViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `logout should clear currentUser`() = runTest {
        // Given a user is logged in
        val user = User(uid = "123", name = "Test User", email = "test@example.com")
        `when`(repository.getCurrentUserProfile()).thenReturn(user)
        
        // When loading user
        viewModel.loadCurrentUser()
        testDispatcher.scheduler.advanceUntilIdle()
        
        assertEquals(user, viewModel.currentUser.value)
        
        // When logging out
        viewModel.logout()
        
        // Then currentUser should be null
        assertEquals(null, viewModel.currentUser.value)
        verify(repository).logout()
    }
}
