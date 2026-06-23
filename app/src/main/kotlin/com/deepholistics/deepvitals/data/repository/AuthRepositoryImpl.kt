package com.deepholistics.deepvitals.data.repository

import com.deepholistics.deepvitals.domain.model.User
import com.deepholistics.deepvitals.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    override val isLoggedIn: Boolean
        get() = auth.currentUser != null

    override val currentUserId: String?
        get() = auth.currentUser?.uid

    override suspend fun login(email: String, password: String): Result<User> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user ?: throw Exception("Login failed")
            Result.success(
                User(
                    uid = firebaseUser.uid,
                    name = firebaseUser.displayName ?: "",
                    email = firebaseUser.email ?: ""
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signup(name: String, email: String, password: String): Result<User> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user ?: throw Exception("Signup failed")

            // Update display name
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(name)
                .build()
            firebaseUser.updateProfile(profileUpdates).await()

            val user = User(
                uid = firebaseUser.uid,
                name = name,
                email = email
            )

            // Store user in Firestore
            firestore.collection("users")
                .document(firebaseUser.uid)
                .set(mapOf(
                    "name" to name,
                    "email" to email,
                    "createdAt" to System.currentTimeMillis()
                )).await()

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        auth.signOut()
    }

    override suspend fun getCurrentUser(): User? {
        val firebaseUser = auth.currentUser ?: return null
        val doc = try { firestore.collection("users").document(firebaseUser.uid).get().await() } catch (e: Exception) { null }
        
        val nameFromAuth = firebaseUser.displayName
        val nameFromFirestore = doc?.getString("name")
        val finalName = when {
            !nameFromAuth.isNullOrBlank() -> nameFromAuth
            !nameFromFirestore.isNullOrBlank() -> nameFromFirestore
            else -> firebaseUser.email?.substringBefore("@") ?: "User"
        }

        return User(
            uid = firebaseUser.uid,
            name = finalName,
            email = firebaseUser.email ?: "",
            heightCm = doc?.getDouble("heightCm")?.toFloat() ?: 0f,
            weightKg = doc?.getDouble("weightKg")?.toFloat() ?: 0f,
            gender = doc?.getString("gender") ?: "",
            age = doc?.getLong("age")?.toInt() ?: 0
        )
    }

    override suspend fun updateProfile(name: String, heightCm: Float, weightKg: Float, gender: String): Result<Unit> {
        return try {
            val user = auth.currentUser ?: throw Exception("Not logged in")
            
            // Update Auth Display Name
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(name)
                .build()
            user.updateProfile(profileUpdates).await()

            // Update Firestore
            firestore.collection("users").document(user.uid).update(
                mapOf(
                    "name" to name,
                    "heightCm" to heightCm,
                    "weightKg" to weightKg,
                    "gender" to gender
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: throw Exception("No user logged in")
            // Delete from Firestore
            firestore.collection("users").document(user.uid).delete().await()
            // Delete from Auth
            user.delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
