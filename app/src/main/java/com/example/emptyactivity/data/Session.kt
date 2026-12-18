package com.example.emptyactivity.data

/* Who is logged in right now. Set on login, cleared on sign out. */
object Session {
    var currentUser: User? = null
}
