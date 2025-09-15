package com.example.group12_tungtungtungsahur.habit

// Firestore-friendly data class (has default values)
data class Habit(
    var id: String = "",
    var name: String = "",
    var completed: Boolean = false,
    var completionDate: String? = null, // yyyy-MM-dd or null
    var lastCheckIn: String? = null,
    var streak: Int = 0
)
