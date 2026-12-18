package com.example.emptyactivity.data

import com.google.firebase.Timestamp

/* One event (film) that people take photos in. */
data class Event(
    val id: String = "",
    val name: String = "",
    val occasion: String = "",
    val status: String = "",
    val hostId: String = "",
    val guestIds: List<String> = emptyList(),
    val photoCount: Int = 0,
    val code: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val startAt: Timestamp? = null,
    val endAt: Timestamp? = null,
    val hostName: String = ""
)
