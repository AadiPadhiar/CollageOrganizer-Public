package com.example.emptyactivity.data

/* What the app needs for login and sign up. FirebaseAuthRepository is the version the app uses;
   the screens only talk to this interface. */
interface AuthRepository {
    suspend fun login(email: String, password: String): User?

    // Makes a new account and signs it in. Fails with a message the screen can show.
    // Succeeds even if the name couldn't be saved: the account exists and is signed in,
    // so NewAccount.nameSaved says whether the screen should offer to retry the name.
    suspend fun createUser(name: String, email: String, password: String): Result<NewAccount>

    // Saves the signed-in user's name. Used to retry after createUser couldn't save it.
    suspend fun updateName(name: String): Result<User>

    // Who is already signed in on this device, or null
    fun currentUser(): User?

    // Signs the user out on this device
    fun logout()
}

/* The result of a successful sign up. */
data class NewAccount(val user: User, val nameSaved: Boolean)
