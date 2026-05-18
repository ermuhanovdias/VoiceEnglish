package com.example.voiceenglish.data

import kotlinx.serialization.Serializable

@Serializable
data class VocabWord(
    val id: String,
    val english: String,
    val kazakh: String,
    val exampleEn: String,
    /** 1 = easier, 2 = medium, 3 = harder */
    val difficulty: Int = 2,
)
