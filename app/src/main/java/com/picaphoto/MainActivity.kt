package com.picaphoto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.navigation.PicaphotoApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as PicaphotoApplication).container

        setContent {
            var onboardingDone by remember { mutableStateOf<Boolean?>(null) }

            LaunchedEffect(Unit) {
                onboardingDone = container.settingsStore.current().onboardingCompleted
            }

            PicaphotoTheme {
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
