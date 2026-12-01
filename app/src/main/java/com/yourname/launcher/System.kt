package com.yourname.launcher

import android.app.AppOpsManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings

object LauncherPrefs {
    private const val NAME = "launcher_prefs"
    private const val KEY_ONBOARDED = "onboarded"

    private fun prefs(context: Context) =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun isOnboarded(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ONBOARDED, false)

    fun setOnboarded(context: Context) {
        prefs(context).edit().putBoolean(KEY_ONBOARDED, true).apply()
    }
}

/** Выдан ли доступ к статистике использования (нужен для раздела «Недавние»). */
fun hasUsageAccess(context: Context): Boolean {
    val appOps = context.getSystemService(AppOpsManager::class.java)
    val mode = appOps.unsafeCheckOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
    )
    return mode == AppOpsManager.MODE_ALLOWED
}

/** Является ли этот лаунчер основным (домашним). */
fun isDefaultHome(context: Context): Boolean =
    context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)

/** Системный диалог «Сделать основным». */
fun homeRoleIntent(context: Context): Intent =
    context.getSystemService(RoleManager::class.java)
        .createRequestRoleIntent(RoleManager.ROLE_HOME)

fun usageAccessIntent(): Intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
