package com.yourname.launcher

import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlin.math.roundToInt

private val PanelShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)

/**
 * Шторка сверху: стеклянная панель с блюром главного экрана.
 * Закрывается тапом по затемнённой области или кнопкой «Назад».
 */
@Composable
fun ControlCenter(visible: Boolean, hazeState: HazeState, onDismiss: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            ControlPanel(hazeState)
        }
    }
}

@Composable
private fun ControlPanel(hazeState: HazeState) {
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .hazeEffect(hazeState, style = HazeMaterials.ultraThin())
            .border(
                BorderStroke(
                    0.5.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.05f))
                    )
                ),
                PanelShape
            )
            .blockTouches()
            .padding(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TorchTile(Modifier.weight(1f))

            Tile("Wi-Fi", active = false, modifier = Modifier.weight(1f)) {
                context.startActivity(
                    Intent(Settings.Panel.ACTION_WIFI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }

            Tile("Bluetooth", active = false, modifier = Modifier.weight(1f)) {
                context.startActivity(
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }

        VolumeSlider()
    }
}

@Composable
private fun Tile(
    title: String,
    active: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (active) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.15f),
        label = "tileBg"
    )
    Box(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(14.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Text(
            title,
            color = if (active) Color.Black else Color.White,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

/** Фонарик через CameraManager. Системные права не нужны. */
@Composable
private fun TorchTile(modifier: Modifier) {
    val context = LocalContext.current
    val cm = remember { context.getSystemService(CameraManager::class.java) }
    val cameraId = remember {
        runCatching {
            cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
    var torchOn by remember { mutableStateOf(false) }

    DisposableEffect(cameraId) {
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(id: String, enabled: Boolean) {
                if (id == cameraId) torchOn = enabled
            }
        }
        cm.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { cm.unregisterTorchCallback(callback) }
    }

    Tile("Фонарик", active = torchOn, modifier = modifier) {
        if (cameraId != null) {
            runCatching { cm.setTorchMode(cameraId, !torchOn) }
        }
    }
}

@Composable
private fun VolumeSlider() {
    val context = LocalContext.current
    val am = remember { context.getSystemService(AudioManager::class.java) }
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()
    var level by remember {
        mutableFloatStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat())
    }

    Column {
        Text(
            "Громкость медиа",
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.labelMedium
        )
        Slider(
            value = level,
            onValueChange = {
                level = it
                am.setStreamVolume(AudioManager.STREAM_MUSIC, it.roundToInt(), 0)
            },
            valueRange = 0f..max,
            steps = (max - 1).toInt().coerceAtLeast(0),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
