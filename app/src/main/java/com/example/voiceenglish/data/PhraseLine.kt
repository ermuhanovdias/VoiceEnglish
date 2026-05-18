package com.example.voiceenglish.data

/**
 * A practice phrase with difficulty tier (1 = easier, 3 = harder). XP scales slightly with tier.
 * [text] is the English line for listening and TTS; [kazakhTranslation] is the learner-facing gloss.
 */
data class PhraseLine(
    val text: String,
    val difficulty: Int,
    val kazakhTranslation: String = "",
)
