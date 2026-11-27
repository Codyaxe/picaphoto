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
            var initialSettings by remember { mutableStateOf<AppSettings?>(null) }
            val liveSettings by container.settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = initialSettings ?: AppSettings(),
            )

            LaunchedEffect(Unit) {
                initialSettings = container.settingsStore.current()
            }

            val resolvedSettings = initialSettings
            if (resolvedSettings != null) {
                val activeSettings = liveSettings
                val isDarkTheme = when (activeSettings.themeMode) {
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
                    PicaphotoApp(
                        container = container,
                        initialOnboardingCompleted = resolvedSettings.onboardingCompleted,
                    )
                }
            }
        }
    }
}
