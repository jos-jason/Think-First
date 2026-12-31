package dev.jj.thinkfirst

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class AppInfo(val id: String, val name: String, val icon: ImageBitmap)

/** Every app with an icon, except the ones that must never be held up. Slow: call it off the main thread. */
fun loadApps(context: Context): List<AppInfo> {
    val pm = context.packageManager
    val never = neverPaused(context)
    return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .distinctBy { it.activityInfo.packageName }
        .filter { it.activityInfo.packageName !in never }
        .map { AppInfo(it.activityInfo.packageName, appName(context, it.activityInfo.packageName), it.loadIcon(pm).toBitmap(120, 120).asImageBitmap()) }
        .sortedBy { it.name.lowercase() }
}

private fun neverPaused(context: Context): Set<String> {
    val pm = context.packageManager
    val homes = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0).map { it.activityInfo.packageName }
    val keyboards = context.getSystemService(InputMethodManager::class.java).inputMethodList.map { it.packageName }
    val phone = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
    val settings = Intent(Settings.ACTION_SETTINGS).resolveActivity(pm)?.packageName
    return (homes + keyboards + listOfNotNull(phone, settings) + context.packageName).toSet()
}

fun appName(context: Context, id: String): String = try {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(id, 0)).toString()
} catch (_: PackageManager.NameNotFoundException) {
    id
}
