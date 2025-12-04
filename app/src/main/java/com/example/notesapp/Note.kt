package com.example.notesapp

data class Note(
    var id: String = "",
    val content: String = "",
    val userId: String = "",
    val timestamp: Long = 0
)