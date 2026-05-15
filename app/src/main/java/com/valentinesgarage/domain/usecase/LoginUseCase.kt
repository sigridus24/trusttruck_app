package com.valentinesgarage.domain.usecase

import com.valentinesgarage.data.model.User
import com.valentinesgarage.data.repository.AuthRepository
import com.valentinesgarage.util.Resource

/**
 * Use case for authenticating a user with email and password.
 */
class LoginUseCase(private val repository: AuthRepository) {
    /**
     * Invokes the login flow.
     */
    suspend operator fun invoke(email: String, password: String): Resource<User> {
        return repository.login(email, password)
    }
}
