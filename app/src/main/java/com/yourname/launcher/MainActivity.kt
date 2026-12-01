package com.yourname.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var onboarded by remember {
                    mutableStateOf(LauncherPrefs.isOnboarded(applicationContext))
                }

                if (onboarded) {
                    LauncherScreen()
                } else {
                    OnboardingScreen(
                        onFinish = {
                            LauncherPrefs.setOnboarded(applicationContext)
                            onboarded = true
                        }
                    )
                }
            }
        }
    }
}
