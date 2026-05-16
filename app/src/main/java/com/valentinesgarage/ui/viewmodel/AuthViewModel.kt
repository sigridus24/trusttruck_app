package com.valentinesgarage.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.AuthRepository
import com.valentinesgarage.domain.usecase.LoginUseCase
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.launch

/**
 * ViewModel responsible for authentication state: login, registration,
 * profile loading/editing, and logout.
 */
class AuthViewModel(
    private val repository: AuthRepository,
    private val loginUseCase: LoginUseCase = LoginUseCase(repository)
) : ViewModel() {

    private val _loginState = MutableLiveData<Resource<User>?>()
    /** Holds the result of the most recent login attempt. */
    val loginState: LiveData<Resource<User>?> = _loginState

    private val _registrationState = MutableLiveData<Resource<String>?>()
    /** Holds the result of the most recent mechanic registration. */
    val registrationState: LiveData<Resource<String>?> = _registrationState

    private val _updateProfileState = MutableLiveData<Resource<Unit>?>()
    /** Holds the result of the most recent profile update. */
    val updateProfileState: LiveData<Resource<Unit>?> = _updateProfileState

    private val _currentUser = MutableLiveData<User?>()
    /** The currently authenticated user's profile, or null if not logged in. */
    val currentUser: LiveData<User?> = _currentUser

    /** True when a Firebase Auth session is active. */
    val isLoggedIn get() = repository.currentUser != null

    init {
        if (isLoggedIn) loadCurrentUser()
    }

    /**
     * Initiates the login flow via [LoginUseCase].
     * Posts [Resource.Loading] immediately, then the success/error result.
     */
    fun login(email: String, password: String) {
        _loginState.value = Resource.Loading
        viewModelScope.launch {
            val result = loginUseCase(email, password)
            _loginState.value = result
            if (result is Resource.Success) {
                _currentUser.value = result.data
            }
        }
    }

    /**
     * Registers a new mechanic account in Firebase Auth and Firestore.
     */
    fun registerMechanic(name: String, email: String, pass: String) {
        _registrationState.value = Resource.Loading
        viewModelScope.launch {
            val user = User(name = name, email = email, role = "MECHANIC")
            _registrationState.value = repository.registerUser(user, pass)
        }
    }

    /** Loads the current user's Firestore profile and posts it to [currentUser]. */
    fun loadCurrentUser() {
        viewModelScope.launch {
            _currentUser.value = repository.getCurrentUserProfile()
        }
    }

    /**
     * Updates the current user's display name, phone, and bio in Firestore.
     */
    fun updateProfile(name: String, phone: String, bio: String) {
        val current = _currentUser.value ?: return
        val updated = current.copy(name = name, phone = phone, bio = bio)
        _updateProfileState.value = Resource.Loading
        viewModelScope.launch {
            val result = repository.updateUserProfile(updated)
            _updateProfileState.value = result
            if (result is Resource.Success) _currentUser.value = updated
        }
    }

    /** Signs the current user out of Firebase Auth and clears state. */
    fun logout() {
        repository.logout()
        _currentUser.value = null
        _loginState.value = null
        _registrationState.value = null
        _updateProfileState.value = null
    }
}
