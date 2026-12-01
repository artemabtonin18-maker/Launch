package com.yourname.launcher

import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.view.View
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppItem(
    val label: String,
    val packageName: String,
    val icon: ImageBitmap?
)

/** Все приложения с иконкой и названием, без самого лаунчера. */
suspend fun loadApps(context: Context): List<AppItem> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    pm.queryIntentActivities(intent, 0)
        .asSequence()
        .filter { it.activityInfo.packageName != context.packageName }
        .distinctBy { it.activityInfo.packageName }
        .map { ri ->
            AppItem(
                label = ri.loadLabel(pm).toString(),
                packageName = ri.activityInfo.packageName,
                icon = runCatching {
                    ri.loadIcon(pm).toBitmap(96, 96).asImageBitmap()
                }.getOrNull()
            )
        }
        .sortedBy { it.label.lowercase() }
        .toList()
}

/**
 * Запускает приложение с зум-анимацией «вырастания» из области [bounds].
 * Это штатный ActivityOptions, его понимает система.
 */
fun launchApp(context: Context, packageName: String, view: View?, bounds: Rect?) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    val options = if (view != null && bounds != null && !bounds.isEmpty) {
        ActivityOptions.makeScaleUpAnimation(
            view, bounds.left, bounds.top, bounds.width(), bounds.height()
        )
    } else {
        null
    }
    context.startActivity(intent, options?.toBundle())
}

/**
 * «Закрыть» приложение из недавних. Сторонний лаунчер может убить только фоновые процессы,
 * поэтому активное приложение может остаться открытым.
 */
fun closeApp(context: Context, packageName: String) {
    context.getSystemService(ActivityManager::class.java)
        .killBackgroundProcesses(packageName)
}
