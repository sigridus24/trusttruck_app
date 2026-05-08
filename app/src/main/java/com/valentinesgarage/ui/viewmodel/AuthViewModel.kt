package com.valentinesgarage.ui.viewmodel
 
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.AuthRepository
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.launch
 
class AuthViewModel : ViewModel() {
 
    private val repository = AuthRepository()
 
    private val _loginState = MutableLiveData<Resource<User>>()
    val loginState: LiveData<Resource<User>> = _loginState
 
    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser
 
    val isLoggedIn get() = repository.currentUser != null
 
    fun login(email: String, password: String) {
        _loginState.value = Resource.Loading
        viewModelScope.launch {
            _loginState.value = repository.login(email, password)
        }
    }
 
    fun loadCurrentUser() {
        viewModelScope.launch {
            _currentUser.value = repository.getCurrentUserProfile()
        }
    }
 
    fun logout() = repository.logout()
}
