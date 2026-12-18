package com.example.emptyactivity.data

data class Photo(
    val id: String = "",
    val downloadUrl: String = "",
    val uploaderId: String = "",
    val countsTowardAllowance: Boolean = false
)