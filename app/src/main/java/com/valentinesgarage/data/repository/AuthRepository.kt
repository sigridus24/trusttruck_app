package com.valentinesgarage.data.repository
 
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.valentinesgarage.data.model.User
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.tasks.await
 
class AuthRepository {
 
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val usersRef = db.collection("users")
 
    val currentUser get() = auth.currentUser
 
    suspend fun login(email: String, pass: String): Resource<User> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, pass).await()
            val userDoc = usersRef.document(result.user?.uid ?: "").get().await()
            val user = userDoc.toObject(User::class.java)
            if (user != null) Resource.Success(user)
            else Resource.Error("User record not found in database")
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Login failed")
        }
    }
 
    suspend fun registerUser(user: User, pass: String): Resource<String> {
        return try {
            val result = auth.createUserWithEmailAndPassword(user.email, pass).await()
            val withUid = user.copy(uid = result.user?.uid ?: "")
            usersRef.document(withUid.uid).set(withUid).await()
            Resource.Success(withUid.uid)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Registration failed")
        }
    }
 
    suspend fun getCurrentUserProfile(): User? {
        return try {
            val uid = auth.currentUser?.uid ?: return null
            val doc = usersRef.document(uid).get().await()
            doc.toObject(User::class.java)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateUserProfile(user: User): Resource<Unit> {
        return try {
            usersRef.document(user.uid).set(user).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Update failed")
        }
    }
 
    fun logout() = auth.signOut()
}
