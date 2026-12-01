package com.yourname.launcher

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (isDefaultHome(context)) {
            step = 3
        } else {
            message = "Лаунчер пока не основной. Можно выбрать позже в настройках телефона."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1B2A4A), Color(0xFF0B0F1A))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) { i ->
                Box(
                    Modifier
                        .size(8.dp)
                        .background(
                            if (i == step) Color.White else Color.White.copy(alpha = 0.3f),
                            CircleShape
                        )
                )
            }
        }

        Spacer(Modifier.height(40.dp))

        AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "onboarding"
        ) { s ->
            when (s) {
                0 -> OnbPage("Добро пожаловать", "Это твой лаунчер. Настроим его за пару шагов.")
                1 -> OnbPage(
                    "Доступ к приложениям",
                    "Нужен для раздела «Недавние». Найди Launcher в списке и включи доступ."
                )
                2 -> OnbPage(
                    "Домашний экран",
                    "Сделай этот лаунчер основным, чтобы он открывался по кнопке «Домой»."
                )
                else -> OnbPage(
                    "Всё готово",
                    "Свайп вверх — приложения. Свайп вниз — шторка. Снизу вверх — недавние."
                )
            }
        }

        Spacer(Modifier.height(40.dp))

        when (step) {
            0 -> Button(onClick = { step = 1 }) { Text("Начать") }

            1 -> {
                OutlinedButton(onClick = { context.startActivity(usageAccessIntent()) }) {
                    Text("Открыть настройки")
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = { step = 2 }) { Text("Дальше") }
            }

            2 -> {
                if (isDefaultHome(context)) {
                    Button(onClick = { step = 3 }) { Text("Дальше") }
                } else {
                    Button(onClick = { roleLauncher.launch(homeRoleIntent(context)) }) {
                        Text("Сделать основным")
                    }
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onFinish) { Text("Позже") }
                }
            }

            else -> Button(onClick = onFinish) { Text("Открыть лаунчер") }
        }

        message?.let {
            Spacer(Modifier.height(24.dp))
            Text(it, color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun OnbPage(title: String, text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
    }
}
