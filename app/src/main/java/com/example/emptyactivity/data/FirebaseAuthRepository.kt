package com.example.emptyactivity.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/* Real login and sign up using Firebase Authentication (email + password). */
class FirebaseAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : AuthRepository {

    // Returns the user if Firebase accepts the email + password, otherwise null
    override suspend fun login(email: String, password: String): User? {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            result.user?.toUser()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    // Creates the account, then saves the name on it. The account exists and is signed in as soon
    // as the first step works, so a failure to save the name is reported separately, not as a failed sign up.
    override suspend fun createUser(name: String, email: String, password: String): Result<NewAccount> {
        val firebaseUser = try {
            auth.createUserWithEmailAndPassword(email, password).await().user
                ?: return Result.failure(Exception("Could not create the account. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthUserCollisionException) {
            return Result.failure(Exception("An account with this email already exists."))
        } catch (e: FirebaseAuthWeakPasswordException) {
            return Result.failure(Exception("Password must be at least 6 characters."))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            return Result.failure(Exception("Please enter a valid email address."))
        } catch (e: Exception) {
            return Result.failure(Exception("Could not create the account. Please try again."))
        }

        return saveName(firebaseUser, name).fold(
            onSuccess = { Result.success(NewAccount(it, nameSaved = true)) },
            onFailure = { Result.success(NewAccount(firebaseUser.toUser(), nameSaved = false)) }
        )
    }

    override suspend fun updateName(name: String): Result<User> {
        val firebaseUser = auth.currentUser
            ?: return Result.failure(Exception("You're signed out. Please sign in again."))
        return saveName(firebaseUser, name)
    }

    private suspend fun saveName(firebaseUser: FirebaseUser, name: String): Result<User> {
        return try {
            firebaseUser.updateProfile(userProfileChangeRequest { displayName = name }).await()
            Result.success(firebaseUser.toUser().copy(name = name))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception("Couldn't save your name. Please try again."))
        }
    }

    override fun currentUser(): User? = auth.currentUser?.toUser()

    override fun logout() = auth.signOut()

    // Turns a Firebase user into our own User
    private fun FirebaseUser.toUser(): User {
        val email = email ?: ""
        val name = if (!displayName.isNullOrBlank()) displayName!! else email.substringBefore("@")
        return User(id = uid, name = name, email = email)
    }
}
