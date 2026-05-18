package com.example.voiceenglish.ui.theme

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush

@Composable
fun appBackgroundBrush(): Brush {
    val top = MaterialTheme.colorScheme.background
    val bottom = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    return remember(top, bottom) {
        Brush.verticalGradient(
            colors = listOf(top, bottom),
        )
    }
}

fun Modifier.joyfulBackground(): Modifier = composed {
    background(appBackgroundBrush())
}

fun Modifier.appBackground(): Modifier = joyfulBackground()
