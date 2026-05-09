package com.valentinesgarage.ui.viewmodel
 
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.AuthRepository
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.launch
 
class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
 
    private val _loginState = MutableLiveData<Resource<User>>()
    val loginState: LiveData<Resource<User>> = _loginState

    private val _registrationState = MutableLiveData<Resource<String>>()
    val registrationState: LiveData<Resource<String>> = _registrationState

    private val _updateProfileState = MutableLiveData<Resource<Unit>>()
    val updateProfileState: LiveData<Resource<Unit>> = _updateProfileState
 
    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser
 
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
 
    fun logout() = repository.logout()
}
