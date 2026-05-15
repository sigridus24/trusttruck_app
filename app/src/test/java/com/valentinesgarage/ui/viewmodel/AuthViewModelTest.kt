package com.valentinesgarage.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.AuthRepository
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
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

    @Mock
    private lateinit var userObserver: Observer<User?>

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
        
        viewModel.currentUser.observeForever(userObserver)
        
        // When loading user
        viewModel.loadCurrentUser()
        testDispatcher.scheduler.advanceUntilIdle()
        
        verify(userObserver).onChanged(user)
        
        // When logging out
        viewModel.logout()
        
        // Then currentUser should be null
        verify(userObserver).onChanged(null)
        verify(repository).logout()
        
        viewModel.currentUser.removeObserver(userObserver)
    }
}
