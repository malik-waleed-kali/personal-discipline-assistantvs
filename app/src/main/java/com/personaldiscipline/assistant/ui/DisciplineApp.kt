package com.personaldiscipline.assistant.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color

private val Navy = Color(0xFF17324D)
private val Teal = Color(0xFF187C78)

@Composable
fun DisciplineApp(factory: ViewModelProvider.Factory) {
    val viewModel: DisciplineViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val useDark = when (state.preferences.theme) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) {
            darkColorScheme(primary = Color(0xFF8FD4CC), secondary = Color(0xFFABC9E8), surface = Color(0xFF111A22))
        } else {
            lightColorScheme(primary = Teal, secondary = Navy, surface = Color(0xFFF9FAFC))
        }
    ) {
        androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize()) {
            AppShell(state, viewModel)
        }
    }
}
