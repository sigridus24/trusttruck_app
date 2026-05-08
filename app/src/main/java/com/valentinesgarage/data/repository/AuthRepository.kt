package com.valentinesgarage.data.repository
 
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.valentinesgarage.data.model.User
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.tasks.await
import timber.log.Timber
 
class AuthRepository {
 
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
 
    val currentUser get() = auth.currentUser
 
    /** Login with email and password */
    suspend fun login(email: String, password: String): Resource<User> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: return Resource.Error("Login failed")
            val userDoc = db.collection("users").document(uid).get().await()
            val user = userDoc.toObject(User::class.java) ?: User(uid = uid, email = email)
            Resource.Success(user)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Unknown error")
        }
    }
 
    /** Register new user (admin-only operation) */
    suspend fun registerUser(name: String, email: String,
                             password: String, role: String): Resource<User> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: return Resource.Error("Registration failed")
            val user = User(uid = uid, name = name, email = email, role = role)
            db.collection("users").document(uid).set(user).await()
            Resource.Success(user)
        } catch (e: Exception) {
            Timber.e(e)
            Resource.Error(e.message ?: "Unknown error")
        }
    }
 
    suspend fun getCurrentUserProfile(): User? {
        val uid = auth.currentUser?.uid ?: return null
        return try {
            val doc = db.collection("users").document(uid).get().await()
            doc.toObject(User::class.java)
        } catch (e: Exception) { null }
    }
 
    fun logout() = auth.signOut()
}
