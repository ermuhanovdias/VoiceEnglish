package com.example.voiceenglish.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.voiceenglish.ui.theme.PlayfulNavTab
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.voiceenglish.VoiceLessonViewModel
import com.example.voiceenglish.VocabularyViewModel
import com.example.voiceenglish.auth.AuthViewModel
import com.example.voiceenglish.picturegame.PictureNamingViewModel
import com.example.voiceenglish.data.VoiceExerciseCatalog
import com.example.voiceenglish.ui.auth.LoginScreen
import com.example.voiceenglish.ui.auth.RegisterScreen
import com.example.voiceenglish.ui.navigation.AppDestinations
import com.example.voiceenglish.ui.admin.AdminLoginScreen
import com.example.voiceenglish.ui.admin.AdminPanelScreen
import com.example.voiceenglish.ui.profile.ProfileScreen
import com.example.voiceenglish.ui.profile.ProfileViewModel
import com.example.voiceenglish.admin.AdminViewModel
import com.example.voiceenglish.ui.theme.appBackground

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomTabs = listOf(
    BottomTab(AppDestinations.PRACTICE_HUB, "Дыбыс", Icons.Default.Mic),
    BottomTab(AppDestinations.PICTURE_GAME, "Сурет", Icons.Outlined.ImageSearch),
    BottomTab(AppDestinations.VOCABULARY, "Сөздер", Icons.AutoMirrored.Filled.MenuBook),
    BottomTab(AppDestinations.PROFILE, "Профиль", Icons.Outlined.Person),
)

private fun titleForRoute(route: String?, exerciseIdArg: String?): String {
    if (!exerciseIdArg.isNullOrBlank() && route?.contains("practice/exercise") == true) {
        return VoiceExerciseCatalog.find(exerciseIdArg)?.title ?: "Дыбыстық жаттығу"
    }
    if (route == null) return "VoiceEnglish"
    return when (route) {
        AppDestinations.PRACTICE_HUB -> "Дыбыстық жаттығулар"
        AppDestinations.PICTURE_GAME -> "Суретті атау ойыны"
        AppDestinations.VOCABULARY -> "Vocabulary cards"
        AppDestinations.PROFILE -> "Профиль"
        AppDestinations.LOGIN -> "Sign in"
        AppDestinations.REGISTER -> "Create account"
        AppDestinations.ADMIN_LOGIN -> "Әкімші кіру"
        AppDestinations.ADMIN_PANEL -> "Әкімші панелі"
        else -> "VoiceEnglish"
    }
}

private fun NavController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

private fun isPracticeTabSelected(currentRoute: String?, tabRoute: String): Boolean {
    if (tabRoute != AppDestinations.PRACTICE_HUB) return currentRoute == tabRoute
    return currentRoute == AppDestinations.PRACTICE_HUB ||
        currentRoute?.contains("practice/exercise") == true
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceEnglishApp(
    voiceLessonViewModel: VoiceLessonViewModel,
    vocabularyViewModel: VocabularyViewModel,
    pictureNamingViewModel: PictureNamingViewModel,
    authViewModel: AuthViewModel,
    profileViewModel: ProfileViewModel,
    adminViewModel: AdminViewModel,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val exerciseIdArg = navBackStackEntry?.arguments?.getString("exerciseId")
    val showBottomBar = AppDestinations.showsBottomNavigation(currentRoute)
    val onExerciseDetail =
        !exerciseIdArg.isNullOrBlank() && currentRoute?.contains("practice/exercise") == true

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                title = {
                    Text(
                        text = titleForRoute(currentRoute, exerciseIdArg),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    when {
                        currentRoute == AppDestinations.LOGIN ||
                            currentRoute == AppDestinations.REGISTER ||
                            currentRoute == AppDestinations.ADMIN_LOGIN ||
                            currentRoute == AppDestinations.ADMIN_PANEL -> {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                )
                            }
                        }
                        onExerciseDetail -> {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                )
                            }
                        }
                        else -> Unit
                    }
                },
            )
        },
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = isPracticeTabSelected(currentRoute, tab.route)
                            PlayfulNavTab(
                                label = tab.label,
                                icon = tab.icon,
                                selected = selected,
                                onClick = { navController.navigateToTab(tab.route) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .appBackground()
                .padding(padding),
        ) {
        NavHost(
            navController = navController,
            startDestination = AppDestinations.PRACTICE_HUB,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(AppDestinations.PRACTICE_HUB) {
                DisposableEffect(Unit) {
                    voiceLessonViewModel.attachSpeechRecognizer()
                    onDispose { voiceLessonViewModel.detachSpeechRecognizer() }
                }
                PracticeHubScreen(
                    viewModel = voiceLessonViewModel,
                    onOpenExercise = { id ->
                        navController.navigate(AppDestinations.practiceExercise(id))
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            composable(AppDestinations.PICTURE_GAME) {
                PictureNamingScreen(
                    pictureViewModel = pictureNamingViewModel,
                    voiceLessonViewModel = voiceLessonViewModel,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            composable(
                route = AppDestinations.PRACTICE_EXERCISE,
                arguments = listOf(
                    navArgument("exerciseId") { type = NavType.StringType },
                ),
            ) { entry ->
                DisposableEffect(Unit) {
                    voiceLessonViewModel.attachSpeechRecognizer()
                    onDispose { voiceLessonViewModel.detachSpeechRecognizer() }
                }
                val exerciseId = entry.arguments?.getString("exerciseId").orEmpty()
                LaunchedEffect(exerciseId) {
                    if (exerciseId.isNotBlank()) {
                        voiceLessonViewModel.loadExercise(exerciseId)
                    }
                }
                VoiceLessonScreen(
                    viewModel = voiceLessonViewModel,
                    showTopAppBar = false,
                    modifier = Modifier.fillMaxSize(),
                    onNavigateToNextExercise = { nextId ->
                        navController.navigate(AppDestinations.practiceExercise(nextId)) {
                            popUpTo(AppDestinations.PRACTICE_HUB) { inclusive = false }
                            launchSingleTop = false
                        }
                    },
                )
            }
            composable(AppDestinations.VOCABULARY) {
                VocabularyScreen(
                    viewModel = vocabularyViewModel,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            composable(AppDestinations.PROFILE) {
                ProfileScreen(
                    authViewModel = authViewModel,
                    profileViewModel = profileViewModel,
                    onNavigateToLogin = { navController.navigate(AppDestinations.LOGIN) },
                    onNavigateToRegister = { navController.navigate(AppDestinations.REGISTER) },
                    onNavigateToAdmin = { navController.navigate(AppDestinations.ADMIN_LOGIN) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            composable(AppDestinations.ADMIN_LOGIN) {
                val adminLoggedIn by adminViewModel.isAdminLoggedIn.collectAsStateWithLifecycle()
                LaunchedEffect(adminLoggedIn) {
                    if (adminLoggedIn) {
                        navController.navigate(AppDestinations.ADMIN_PANEL) {
                            popUpTo(AppDestinations.ADMIN_LOGIN) { inclusive = true }
                        }
                    }
                }
                AdminLoginScreen(
                    viewModel = adminViewModel,
                    onLoginSuccess = {
                        navController.navigate(AppDestinations.ADMIN_PANEL) {
                            popUpTo(AppDestinations.ADMIN_LOGIN) { inclusive = true }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            composable(AppDestinations.ADMIN_PANEL) {
                AdminPanelScreen(
                    viewModel = adminViewModel,
                    onLogout = {
                        navController.popBackStack(AppDestinations.PROFILE, inclusive = false)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            composable(AppDestinations.LOGIN) {
                LoginScreen(
                    authViewModel = authViewModel,
                    onNavigateToRegister = {
                        navController.navigate(AppDestinations.REGISTER) {
                            launchSingleTop = true
                        }
                    },
                    onAuthSuccess = {
                        navController.popBackStack(AppDestinations.PROFILE, inclusive = false)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            composable(AppDestinations.REGISTER) {
                RegisterScreen(
                    authViewModel = authViewModel,
                    onNavigateToLogin = {
                        navController.navigate(AppDestinations.LOGIN) {
                            popUpTo(AppDestinations.REGISTER) { inclusive = true }
                        }
                    },
                    onAuthSuccess = {
                        navController.popBackStack(AppDestinations.PROFILE, inclusive = false)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        }
    }
}
