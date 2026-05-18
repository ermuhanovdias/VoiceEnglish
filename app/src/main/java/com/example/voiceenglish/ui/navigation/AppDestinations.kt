package com.example.voiceenglish.ui.navigation

object AppDestinations {
    const val PRACTICE_HUB = "practice/hub"
    const val PRACTICE_EXERCISE = "practice/exercise/{exerciseId}"

    const val VOCABULARY = "vocabulary"
    const val PICTURE_GAME = "picture_game"
    const val PROFILE = "profile"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val ADMIN_LOGIN = "admin/login"
    const val ADMIN_PANEL = "admin/panel"

    fun practiceExercise(exerciseId: String): String = "practice/exercise/$exerciseId"

    fun showsBottomNavigation(route: String?): Boolean {
        if (route == null) return false
        if (route.startsWith("admin")) return false
        if (route == LOGIN || route == REGISTER) return false
        if (route == VOCABULARY || route == PROFILE || route == PRACTICE_HUB || route == PICTURE_GAME) return true
        if (route.contains("practice/exercise")) return true
        return false
    }
}
