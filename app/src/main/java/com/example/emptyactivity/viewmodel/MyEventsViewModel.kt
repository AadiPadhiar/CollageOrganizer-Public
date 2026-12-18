package com.example.emptyactivity.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emptyactivity.data.Event
import com.example.emptyactivity.data.EventRepository
import com.example.emptyactivity.data.FirebaseEventRepository
import com.example.emptyactivity.data.FirebasePhotoRepository
import com.example.emptyactivity.data.PhotoRepository
import com.example.emptyactivity.data.Session
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/* Everything the My Events screen shows. */
data class MyEventsUiState(
    //Events retrieved from the shared repo.
    val events: List<Event> = emptyList(),
    // Stores which filter the user selected.
    val selectedFilter: String = "All",
    // Logged-in user's id ("" = nobody, shows no events)
    val userId: String = "",
    val remainingPhotos: Map<String, Int> = emptyMap(),
    val allowanceErrors: Set<String> = emptySet()
) {
    val filteredEvents: List<Event>
        get() = events.filter { event ->
            when (selectedFilter) {
                "Hosting" -> event.hostId == userId
                "Joined" -> userId in event.guestIds &&
                        event.hostId != userId
                else -> true
            }
        }
}

class MyEventsViewModel(
    private val repository: EventRepository = FirebaseEventRepository(),
    private val photoRepository: PhotoRepository = FirebasePhotoRepository()
) : ViewModel() {

    // Logged-in user's id ("" = nobody, shows no events)
    private val currentUserId: String
        get() = Session.currentUser?.id ?: ""

    private val _uiState = MutableStateFlow(MyEventsUiState())
    val uiState: StateFlow<MyEventsUiState> = _uiState.asStateFlow()

    // One-time messages for the Join screen
    private val _joinMessages = MutableSharedFlow<String>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val joinMessages: SharedFlow<String> = _joinMessages.asSharedFlow()

    // The user we are listening to, and the job doing the listening
    private var loadedUserId: String? = null
    private var eventsJob: Job? = null
    private val allowanceJobs = mutableMapOf<String, Job>()

    fun loadEvents() {
        val userId = currentUserId
        if (userId.isBlank()) {
            clear()
            return
        }
        if (userId == loadedUserId && eventsJob?.isActive == true) {
            observePhotoAllowances(_uiState.value.events, userId)
            return
        }

        eventsJob?.cancel()
        allowanceJobs.values.forEach { it.cancel() }
        allowanceJobs.clear()
        loadedUserId = userId
        _uiState.update {
            MyEventsUiState(selectedFilter = it.selectedFilter, userId = userId)
        }

        eventsJob = viewModelScope.launch {
            repository.observeEventsForUser(userId)
                .catch { }
                .collect { events ->
                    _uiState.update { it.copy(events = events) }
                    observePhotoAllowances(events, userId)
                }
        }
    }

    // Stops listening and forgets the events (used on sign out)
    fun clear() {
        eventsJob?.cancel()
        eventsJob = null
        allowanceJobs.values.forEach { it.cancel() }
        allowanceJobs.clear()
        loadedUserId = null
        _uiState.update { MyEventsUiState() }
    }

    // Changes the selected filter
    fun selectFilter(filter: String){
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    // Keep one allowance listener per event and stop listeners for removed events.
    private fun observePhotoAllowances(events: List<Event>, userId: String) {
        val eventIds = events.map { it.id }.toSet()

        allowanceJobs.keys.filter { it !in eventIds }.forEach { eventId ->
            allowanceJobs.remove(eventId)?.cancel()
        }

        _uiState.update { state ->
            state.copy(
                remainingPhotos = state.remainingPhotos.filterKeys { it in eventIds },
                allowanceErrors = state.allowanceErrors.intersect(eventIds)
            )
        }

        events.forEach { event ->
            if (allowanceJobs[event.id]?.isActive != true) {
                _uiState.update { state ->
                    state.copy(
                        remainingPhotos = state.remainingPhotos - event.id,
                        allowanceErrors = state.allowanceErrors - event.id
                    )
                }
                allowanceJobs[event.id] = viewModelScope.launch {
                    photoRepository.observeRemainingPhotos(event.id, userId)
                        .catch { exception ->
                            Log.e("MyEventsViewModel", "Could not load photo allowance", exception)
                            _uiState.update { state ->
                                state.copy(
                                    remainingPhotos = state.remainingPhotos - event.id,
                                    allowanceErrors = state.allowanceErrors + event.id
                                )
                            }
                        }
                        .collect { remaining ->
                            _uiState.update { state ->
                                state.copy(
                                    remainingPhotos = state.remainingPhotos + (event.id to remaining),
                                    allowanceErrors = state.allowanceErrors - event.id
                                )
                            }
                        }
                }
            }
        }
    }

    fun addEvent(
        event: Event,
        onCreated: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val eventId = repository.addEvent(event)
                onCreated(eventId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MyEventsViewModel", "Failed to create event", e)
                onError("Could not create the event. Please try again.")
            }
        }
    }

    // Tries to join an event by its code; the result is sent on joinMessages
    fun joinEvent(code: String) {
        viewModelScope.launch {
            val message = try {
                if (repository.joinEvent(code, currentUserId)) {
                    "Successfully joined event with code $code"
                } else {
                    "Failed to join event with code $code. You are either already in it or it does not exist."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Could not join the event. Check your connection and try again."
            }
            _joinMessages.emit(message)
        }
    }
}
