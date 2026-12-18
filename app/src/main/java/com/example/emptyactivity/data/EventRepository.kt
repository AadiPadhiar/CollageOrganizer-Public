package com.example.emptyactivity.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/* What the app needs for events. FirebaseEventRepository is the version the app uses;
   the screens only talk to this interface. */
interface EventRepository {
    suspend fun getEventsForUser(userId: String): MutableList<Event>
    suspend fun getEventById(id: String): Event?
    suspend fun getEventByCode(code: String): Event?
    suspend fun joinEvent(code: String, userId: String): Boolean
    suspend fun addEvent(event: Event): String

    // Live list of the user's events. By default it just loads them once.
    fun observeEventsForUser(userId: String): Flow<List<Event>> = flow {
        emit(getEventsForUser(userId))
    }
}
