package com.example.voiceenglish.data

/**
 * Curated phrases for listen-and-repeat practice with difficulty for XP scaling.
 * Exercises are defined in [VoiceExerciseCatalog]; this list is the flattened deck for legacy callers.
 */
object LessonContent {
    val lines: List<PhraseLine>
        get() = VoiceExerciseCatalog.allLinesFlattened()
}
