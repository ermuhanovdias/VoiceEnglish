package com.example.voiceenglish.data

data class VoiceExerciseProgress(
    val exerciseId: String,
    val passedPhraseMask: Int = 0,
    val completed: Boolean = false,
)
