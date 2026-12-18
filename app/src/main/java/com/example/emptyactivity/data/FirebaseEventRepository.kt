package com.example.emptyactivity.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Filter
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/* Real events stored in the Firestore "events" collection. */
class FirebaseEventRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : EventRepository {

    private val events = db.collection("events")

    // eventCodes/{code} -> { eventId }. Lets users find an event by code
    // without being able to list every event (see firestore.rules).
    private val codes = db.collection("eventCodes")

    private suspend fun eventIdForCode(code: String): String? {
        return codes.document(code.trim()).get().await().getString("eventId")
    }

    // Events the user hosts or joined
    private fun eventsForUserQuery(userId: String): Query {
        return events.where(
            Filter.or(
                Filter.equalTo("hostId", userId),
                Filter.arrayContains("guestIds", userId)
            )
        )
    }

    override suspend fun getEventsForUser(userId: String): MutableList<Event> {
        val snapshot = eventsForUserQuery(userId).get().await()
        return snapshot.documents.mapNotNull { it.toEvent() }.toMutableList()
    }

    // Sends a new list every time the user's events change
    override fun observeEventsForUser(userId: String): Flow<List<Event>> = callbackFlow {
        val registration = eventsForUserQuery(userId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else {
                trySend(snapshot?.documents?.mapNotNull { it.toEvent() } ?: emptyList())
            }
        }
        awaitClose { registration.remove() }
    }

    // One event by its id (used by the Film / Developing screens)
    override suspend fun getEventById(id: String): Event? {
        return events.document(id).get().await().toEvent()
    }

    // One event by its join code. Returns null if the user isn't a member yet,
    // because the rules only let hosts and guests read events.
    override suspend fun getEventByCode(code: String): Event? {
        val eventId = eventIdForCode(code) ?: return null
        return try {
            getEventById(eventId)
        } catch (e: FirebaseFirestoreException) {
            null
        }
    }

    override suspend fun joinEvent(code: String, userId: String): Boolean {
        val eventId = eventIdForCode(code) ?: return false

        // The rules reject this if the user is the host or already a guest.
        return try {
            events.document(eventId).update("guestIds", FieldValue.arrayUnion(userId)).await()
            true
        } catch (e: FirebaseFirestoreException) {
            false
        }
    }

    // Firestore picks the id, then we save it inside the event too.
    // The event and its code doc are written together; the rules require both,
    // and creating a code that's already taken fails.
    override suspend fun addEvent(event: Event): String {
        val doc = events.document()
        db.batch()
            .set(doc, event.copy(id = doc.id))
            .set(codes.document(event.code), mapOf("eventId" to doc.id))
            .commit()
            .await()
        return doc.id
    }

    private fun DocumentSnapshot.toEvent(): Event? {
        return toObject(Event::class.java)?.copy(id = id)
    }
}
