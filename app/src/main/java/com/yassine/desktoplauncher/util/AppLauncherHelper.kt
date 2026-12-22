package com.yassine.desktoplauncher.util

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.widget.Toast
import com.yassine.desktoplauncher.R
import com.yassine.desktoplauncher.model.AppEntry

object AppLauncherHelper {

    private const val WINDOWING_MODE_FREEFORM = 5

    fun getInstalledApps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val selfPkg = context.packageName
        val resolved = pm.queryIntentActivities(intent, 0)
        return resolved
            .asSequence()
            .filter { it.activityInfo.packageName != selfPkg }
            .distinctBy { it.activityInfo.packageName }
            .mapNotNull { info ->
                try {
                    AppEntry(
                        label = info.loadLabel(pm).toString(),
                        packageName = info.activityInfo.packageName,
                        icon = info.loadIcon(pm)
                    )
                } catch (_: Exception) {
                    null
                }
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun launchNormal(context: Context, packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Toast.makeText(context, R.string.launch_error, Toast.LENGTH_SHORT).show()
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, R.string.launch_error, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Attempts to launch an installed app in Android Freeform / Multi-Window mode.
     * Falls back cleanly to split-screen/normal launch if the device restricts freeform windows.
     */
    fun launchInFreeform(context: Context, packageName: String, cascadeIndex: Int = 0) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Toast.makeText(context, R.string.launch_error, Toast.LENGTH_SHORT).show()
            return
        }

        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
        )

        val dm = context.resources.displayMetrics
        val winW = (dm.widthPixels * 0.72f).toInt().coerceAtLeast(320)
        val winH = (dm.heightPixels * 0.58f).toInt().coerceAtLeast(420)
        val offset = ((cascadeIndex % 5) * DisplayUtils.dpToPx(context, 24))
        val left = ((dm.widthPixels - winW) / 2 + offset).coerceIn(0, (dm.widthPixels - winW).coerceAtLeast(0))
        val top = ((dm.heightPixels - winH) / 2 + offset).coerceIn(40, (dm.heightPixels - winH).coerceAtLeast(40))
        val bounds = Rect(left, top, left + winW, top + winH)

        var usedFreeform = false
        try {
            val options = ActivityOptions.makeBasic()
            options.setLaunchBounds(bounds)
            // Use hidden platform API via reflection when allowed (Android 9+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    val method = ActivityOptions::class.java.getMethod(
                        "setLaunchWindowingMode",
                        Int::class.javaPrimitiveType
                    )
                    method.invoke(options, WINDOWING_MODE_FREEFORM)
                    usedFreeform = true
                } catch (_: Throwable) {
                    // OEM or Android hidden-API restriction; still passes launchBounds
                }
            }
            context.startActivity(intent, options.toBundle())
            if (!usedFreeform) {
                Toast.makeText(context, R.string.launch_freeform_fallback, Toast.LENGTH_LONG).show()
            }
        } catch (_: Exception) {
            launchNormal(context, packageName)
            Toast.makeText(context, R.string.launch_freeform_fallback, Toast.LENGTH_LONG).show()
        }
    }
}
