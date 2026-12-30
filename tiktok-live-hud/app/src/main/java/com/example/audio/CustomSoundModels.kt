package com.example.audio

data class CustomSoundItem(
    val id: String,
    val title: String,
    val filePath: String,
    val isRecorded: Boolean,
    val durationSeconds: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
