package com.carlink.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import kotlin.math.min

enum class Screen { HOME, CONNECT_ANDROID, CONNECT_IPHONE, SETTINGS, VEHICLE, MUSIC, NAV, APPS }

/**
 * Tasarım 1280x720 "sanal" piksel üzerine kurulu.
 * Ekran ne olursa olsun (800x480, 1024x600, 1280x720, 1920x720...)
 * ölçek otomatik hesaplanır; fazla genişlik kartlara dağıtılır.
 */
@Composable
fun CarLinkApp() {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var screenOff by remember { mutableStateOf(false) }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    BoxWithConstraints(Modifier.fillMaxSize().background(C.Bg)) {
        val scale = min(constraints.maxWidth / 1280f, constraints.maxHeight / 720f)
            .coerceAtLeast(0.3f)
        CompositionLocalProvider(LocalDensity provides Density(scale, 1f)) {
            when (screen) {
                Screen.HOME -> HomeScreen(
                    onNavigate = { screen = it },
                    onScreenOff = { screenOff = true }
                )
                Screen.CONNECT_ANDROID -> ConnectScreen(android = true) { screen = Screen.HOME }
                Screen.CONNECT_IPHONE -> ConnectScreen(android = false) { screen = Screen.HOME }
                Screen.SETTINGS -> SettingsScreen { screen = Screen.HOME }
                Screen.MUSIC -> MusicScreen { screen = Screen.HOME }
                Screen.NAV -> NavScreen { screen = Screen.HOME }
                Screen.APPS -> AppsScreen { screen = Screen.HOME }
                Screen.VEHICLE -> VehicleScreen(
                    onBack = { screen = Screen.HOME },
                    onOpenSettings = { screen = Screen.SETTINGS }
                )
            }

            if (screenOff) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { screenOff = false },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Açmak için dokunun", color = Color(0xFF333B4D), fontSize = 18.sp)
                }
            }
        }
    }
}
