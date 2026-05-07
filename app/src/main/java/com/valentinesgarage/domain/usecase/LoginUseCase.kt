package com.valentinesgarage.domain.usecase

import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.AuthRepository
import com.valentinesgarage.util.Resource

class LoginUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): Result<User> {
        return when (val resource = repository.login(email, password)) {
            is Resource.Success -> Result.success(resource.data)
            is Resource.Error -> Result.failure(Exception(resource.message))
            is Resource.Loading -> Result.failure(Exception("Still loading"))
        }
    }
}
