package com.example.voiceenglish.data

/**
 * Vocabulary card with unlock state for the grid UI.
 */
data class VocabCardUi(
    val card: VocabCard,
    val unlocked: Boolean,
    val isUserCreated: Boolean = false,
)
