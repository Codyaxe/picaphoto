package com.picaphoto

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.picaphoto.data.AppSettings
import com.picaphoto.data.AppThemeMode
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.navigation.PicaphotoApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as PicaphotoApplication).container

        setContent {
            var onboardingDone by remember { mutableStateOf<Boolean?>(null) }
            val settings by container.settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings(),
            )

            LaunchedEffect(Unit) {
                onboardingDone = container.settingsStore.current().onboardingCompleted
            }

            val isDarkTheme = when (settings.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LaunchedEffect(isDarkTheme) {
                if (isDarkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                    )
                }
            }

            PicaphotoTheme(darkTheme = isDarkTheme) {
                onboardingDone?.let { completed ->
                    PicaphotoApp(
                        container = container,
                        initialOnboardingCompleted = completed,
                    )
                }
            }
        }
    }
}
