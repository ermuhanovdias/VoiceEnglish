package com.example.voiceenglish

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.voiceenglish.auth.AuthViewModel
import com.example.voiceenglish.supabase.SupabaseProvider
import com.example.voiceenglish.picturegame.PictureNamingViewModel
import com.example.voiceenglish.ui.VoiceEnglishApp
import com.example.voiceenglish.VocabularyViewModel
import com.example.voiceenglish.admin.AdminViewModel
import com.example.voiceenglish.ui.profile.ProfileViewModel
import com.example.voiceenglish.ui.theme.VoiceEnglishTheme

class MainActivity : ComponentActivity() {

    private val voiceLessonViewModel: VoiceLessonViewModel by viewModels()
    private val vocabularyViewModel: VocabularyViewModel by viewModels()
    private val pictureNamingViewModel: PictureNamingViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()
    private val profileViewModel: ProfileViewModel by viewModels()
    private val adminViewModel: AdminViewModel by viewModels()

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            voiceLessonViewModel.reportMicPermissionDenied()
            pictureNamingViewModel.reportMicPermissionDenied()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SupabaseProvider.handleDeeplinks(intent)
        enableEdgeToEdge()
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)

        setContent {
            VoiceEnglishTheme {
                VoiceEnglishApp(
                    voiceLessonViewModel = voiceLessonViewModel,
                    vocabularyViewModel = vocabularyViewModel,
                    pictureNamingViewModel = pictureNamingViewModel,
                    authViewModel = authViewModel,
                    profileViewModel = profileViewModel,
                    adminViewModel = adminViewModel,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

}
