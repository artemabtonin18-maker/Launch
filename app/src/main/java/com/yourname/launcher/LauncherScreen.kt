package com.yourname.launcher

import android.graphics.Rect as AndroidRect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.awaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Корневой экран: главный экран, drawer, недавние и шторка. */
@Composable
fun LauncherScreen() {
    val context = LocalContext.current
    val hazeState = rememberHazeState()
    val recents = remember { mutableStateListOf<AppItem>() }

    var apps by remember { mutableStateOf<List<AppItem>>(emptyList()) }
    var drawerOpen by remember { mutableStateOf(false) }
    var recentsOpen by remember { mutableStateOf(false) }
    var controlOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        apps = loadApps(context)
    }

    // При каждом открытии «Недавних» обновляем список
    LaunchedEffect(recentsOpen) {
        if (recentsOpen) {
            val fresh = RecentsRepository.load(context, apps)
            recents.clear()
            recents.addAll(fresh)
        }
    }

    BackHandler(enabled = drawerOpen || recentsOpen || controlOpen) {
        drawerOpen = false
        recentsOpen = false
        controlOpen = false
    }

    Box(Modifier.fillMaxSize()) {
        HomeContent(
            apps = apps,
            hazeState = hazeState,
            onSwipeUp = { drawerOpen = true },
            onSwipeUpFromEdge = { recentsOpen = true },
            onSwipeDown = { controlOpen = true }
        )

        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            AppDrawer(apps = apps, onClose = { drawerOpen = false })
        }

        RecentsOverlay(
            visible = recentsOpen,
            recents = recents,
            onDismiss = { recentsOpen = false }
        )

        ControlCenter(
            visible = controlOpen,
            hazeState = hazeState,
            onDismiss = { controlOpen = false }
        )
    }
}

@Composable
private fun HomeContent(
    apps: List<AppItem>,
    hazeState: HazeState,
    onSwipeUp: () -> Unit,
    onSwipeUpFromEdge: () -> Unit,
    onSwipeDown: () -> Unit
) {
    val screenHeightPx = with(LocalDensity.current) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }

    Box(
        Modifier
            .fillMaxSize()
            .hazeSource(hazeState)
            .background(Brush.verticalGradient(listOf(Color(0xFF1B2A4A), Color(0xFF0B0F1A))))
            .pointerInput(screenHeightPx) {
                var total = Offset.Zero
                var startY = 0f
                detectDragGestures(
                    onDragStart = { pos ->
                        total = Offset.Zero
                        startY = pos.y
                    },
                    onDragEnd = {
                        val dy = total.y
                        if (abs(dy) >= 120f) {
                            if (dy < 0f && startY > screenHeightPx - 180f) {
                                onSwipeUpFromEdge()
                            } else if (dy < 0f) {
                                onSwipeUp()
                            } else {
                                onSwipeDown()
                            }
                        }
                    },
                    onDragCancel = { total = Offset.Zero },
                    onDrag = { change, drag ->
                        change.consume()
                        total += drag
                    }
                )
            }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Clock()
            Spacer(Modifier.weight(1f))

            // Первые 8 приложений на главном экране. Полный список — в drawer.
            apps.take(8).chunked(4).forEach { row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { app ->
                        AppTile(app, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Spacer(Modifier.height(96.dp))
        }
    }
}

@Composable
private fun Clock() {
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1000)
        }
    }
    Column {
        Text(
            now.format(DateTimeFormatter.ofPattern("HH:mm")),
            style = MaterialTheme.typography.displayLarge,
            color = Color.White
        )
        Text(
            now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.8f)
        )
    }
}

/** Иконка приложения. Запускает приложение с зумом из своих координат. */
@Composable
fun AppTile(app: AppItem, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    var bounds by remember { mutableStateOf<AndroidRect?>(null) }

    Column(
        modifier
            .onGloballyPositioned { c ->
                val r = c.boundsInWindow()
                bounds = AndroidRect(
                    r.left.roundToInt(),
                    r.top.roundToInt(),
                    r.right.roundToInt(),
                    r.bottom.roundToInt()
                )
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable { launchApp(context, app.packageName, view, bounds) }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        app.icon?.let {
            Image(
                bitmap = it,
                contentDescription = app.label,
                modifier = Modifier.size(56.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            app.label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AppDrawer(apps: List<AppItem>, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xF2101418), Color(0xF2050608))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .blockTouches()
            .padding(16.dp)
    ) {
        // Ручка: тап закрывает drawer
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 40.dp, height = 5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.4f))
                .clickable(onClick = onClose)
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Поиск приложений") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                AppTile(app, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Блокирует касания под overlay, чтобы они не уходили на главный экран. */
fun Modifier.blockTouches(): Modifier = this.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent().changes.forEach { it.consume() }
        }
    }
}
