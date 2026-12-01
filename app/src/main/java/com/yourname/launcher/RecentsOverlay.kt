package com.yourname.launcher

import android.app.usage.UsageStatsManager
import android.content.Context
import android.graphics.Rect as AndroidRect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/**
 * Недавние приложения по UsageStats за последние 7 дней.
 * Живые превью других приложений сторонний лаунчер получить не может,
 * поэтому карточки показывают иконку и название.
 */
object RecentsRepository {
    suspend fun load(context: Context, apps: List<AppItem>, limit: Int = 12): List<AppItem> =
        withContext(Dispatchers.IO) {
            if (!hasUsageAccess(context)) return@withContext emptyList()

            val usm = context.getSystemService(UsageStatsManager::class.java)
            val now = System.currentTimeMillis()
            val weekAgo = now - 7L * 24 * 60 * 60 * 1000
            val byPackage = apps.associateBy { it.packageName }

            usm.queryAndAggregateUsageStats(weekAgo, now).values
                .filter { it.lastTimeUsed > 0 && byPackage.containsKey(it.packageName) }
                .sortedByDescending { it.lastTimeUsed }
                .take(limit)
                .mapNotNull { byPackage[it.packageName] }
        }
}

/**
 * Экран многозадачности: карусель карточек, центральная крупная,
 * соседние уменьшаются и бледнеют. Тап — запуск с зумом.
 * Свайп вверх по карточке — закрыть.
 */
@Composable
fun RecentsOverlay(
    visible: Boolean,
    recents: SnapshotStateList<AppItem>,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f)
    ) {
        val context = LocalContext.current
        val pagerState = rememberPagerState(pageCount = { recents.size })

        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xF2000000), Color(0xF21B1B22))))
                .statusBarsPadding()
                .navigationBarsPadding()
                .blockTouches()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            Text(
                "Недавние",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp)
            )

            if (recents.isEmpty()) {
                Text(
                    "Нет недавних приложений.\nДай лаунчеру доступ к использованию в настройках.",
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp)
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 72.dp, bottom = 48.dp),
                    contentPadding = PaddingValues(horizontal = 56.dp),
                    pageSpacing = 16.dp
                ) { page ->
                    val app = recents.getOrNull(page) ?: return@HorizontalPager

                    RecentCard(
                        app = app,
                        onClose = {
                            recents.remove(app)
                            closeApp(context, app.packageName)
                        },
                        modifier = Modifier.graphicsLayer {
                            val d = pagerState.getOffsetDistanceInPages(page)
                                .absoluteValue
                                .coerceAtMost(1f)
                            scaleX = 1f - 0.12f * d
                            scaleY = 1f - 0.12f * d
                            alpha = 1f - 0.5f * d
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentCard(app: AppItem, onClose: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    var bounds by remember { mutableStateOf<AndroidRect?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .offset { IntOffset(0, dragY.roundToInt().coerceAtMost(0)) }
            .onGloballyPositioned { c ->
                val r = c.boundsInWindow()
                bounds = AndroidRect(
                    r.left.roundToInt(),
                    r.top.roundToInt(),
                    r.right.roundToInt(),
                    r.bottom.roundToInt()
                )
            }
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF26262C))
            .pointerInput(app.packageName) {
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onDragEnd = {
                        if (dragY < -250f) {
                            onClose()
                        } else {
                            dragY = 0f
                        }
                    },
                    onDragCancel = { dragY = 0f },
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        dragY += amount
                    }
                )
            }
            .clickable { launchApp(context, app.packageName, view, bounds) }
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))

        app.icon?.let {
            Image(
                bitmap = it,
                contentDescription = app.label,
                modifier = Modifier.size(104.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            app.label,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.weight(1f))

        Text(
            "Смахни вверх, чтобы закрыть",
            color = Color.White.copy(alpha = 0.5f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

/** Блокирует касания под overlay, чтобы они не уходили на главный экран. Объявлен один раз здесь. */
fun Modifier.blockTouches(): Modifier = this.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent().changes.forEach { it.consume() }
        }
    }
}
