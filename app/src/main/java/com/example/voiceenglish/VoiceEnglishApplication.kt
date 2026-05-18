package com.example.voiceenglish

import android.app.Application
import com.example.voiceenglish.data.CustomVocabStore
import com.example.voiceenglish.data.authDataStore
import com.example.voiceenglish.admin.AdminRepository
import com.example.voiceenglish.progress.AchievementRepository
import com.example.voiceenglish.progress.GameProgressRepository
import com.example.voiceenglish.progress.UserProgressCoordinator
import com.example.voiceenglish.progress.VoiceExerciseProgressRepository
import com.example.voiceenglish.supabase.ProgressUserIdStore
import com.example.voiceenglish.supabase.VocabularyRemoteRepository

class VoiceEnglishApplication : Application() {

    lateinit var gameProgressRepository: GameProgressRepository
        private set

    lateinit var voiceExerciseProgressRepository: VoiceExerciseProgressRepository
        private set

    lateinit var vocabularyRemoteRepository: VocabularyRemoteRepository
        private set

    lateinit var userProgressCoordinator: UserProgressCoordinator
        private set

    lateinit var adminRepository: AdminRepository
        private set

    lateinit var achievementRepository: AchievementRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val userIdStore = ProgressUserIdStore(authDataStore)
        gameProgressRepository = GameProgressRepository(this)
        voiceExerciseProgressRepository = VoiceExerciseProgressRepository(this)
        achievementRepository = AchievementRepository()
        vocabularyRemoteRepository = VocabularyRemoteRepository(
            userIdStore = userIdStore,
            customVocabStore = CustomVocabStore(this),
        )
        userProgressCoordinator = UserProgressCoordinator(
            app = this,
            userIdStore = userIdStore,
            gameProgress = gameProgressRepository,
            voiceExerciseProgress = voiceExerciseProgressRepository,
            vocabularyRemote = vocabularyRemoteRepository,
            achievements = achievementRepository,
        )
        gameProgressRepository.onTotalXpChanged = { totalXp ->
            vocabularyRemoteRepository.syncUnlocksForTotalXp(totalXp)
        }
        adminRepository = AdminRepository()
    }
}

fun Application.requireVoiceEnglishApp(): VoiceEnglishApplication =
    this as? VoiceEnglishApplication
        ?: error("Application must be VoiceEnglishApplication")
