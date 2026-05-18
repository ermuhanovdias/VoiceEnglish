package com.example.voiceenglish.data

data class VocabMastery(
    val wordId: String,
    val unlocked: Boolean,
    val correctCount: Int = 0,
)
