package com.example.emptyactivity.components.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Used AI to help find FilterChip component
// It is used to display All, Hosting, and Joined filter
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventFilters(
    selectedFilter: String,
    onFilterSelected: (String) -> Unit
){
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ){
        listOf("All", "Hosting", "Joined").forEach { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = {onFilterSelected(filter)},
                label = {Text(filter)}
            )
        }
    }
}