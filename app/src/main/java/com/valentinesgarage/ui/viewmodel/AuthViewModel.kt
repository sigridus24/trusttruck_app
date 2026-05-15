package com.valentinesgarage.ui.viewmodel
 
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.AuthRepository
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
 
class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
 
    private val _loginState = MutableStateFlow<Resource<User>?>(null)
    val loginState: StateFlow<Resource<User>?> = _loginState.asStateFlow()

    private val _registrationState = MutableStateFlow<Resource<String>?>(null)
    val registrationState: StateFlow<Resource<String>?> = _registrationState.asStateFlow()

    private val _updateProfileState = MutableStateFlow<Resource<Unit>?>(null)
    val updateProfileState: StateFlow<Resource<Unit>?> = _updateProfileState.asStateFlow()
 
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()
 
    val isLoggedIn get() = repository.currentUser != null
 
    init {
        if (isLoggedIn) {
            loadCurrentUser()
        }
    }
 
    fun login(email: String, password: String) {
        _loginState.value = Resource.Loading
        viewModelScope.launch {
            val result = repository.login(email, password)
            _loginState.value = result
            if (result is Resource.Success) {
                _currentUser.value = result.data
            }
        }
    }

    fun registerMechanic(name: String, email: String, pass: String) {
        _registrationState.value = Resource.Loading
        viewModelScope.launch {
            val user = User(name = name, email = email, role = "MECHANIC")
            _registrationState.value = repository.registerUser(user, pass)
        }
    }
 
    fun loadCurrentUser() {
        viewModelScope.launch {
            _currentUser.value = repository.getCurrentUserProfile()
        }
    }

    fun updateProfile(name: String, phone: String, bio: String) {
        val current = _currentUser.value ?: return
        val updated = current.copy(name = name, phone = phone, bio = bio)
        _updateProfileState.value = Resource.Loading
        viewModelScope.launch {
            val result = repository.updateUserProfile(updated)
            _updateProfileState.value = result
            if (result is Resource.Success) {
                _currentUser.value = updated
            }
        }
    }
 
    fun logout() {
        repository.logout()
        _currentUser.value = null
        _loginState.value = null
        _registrationState.value = null
        _updateProfileState.value = null
    }
}
