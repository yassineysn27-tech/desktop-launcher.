package com.yassine.desktoplauncher.apps

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import android.widget.Toast
import com.yassine.desktoplauncher.R
import com.yassine.desktoplauncher.model.WallpaperTheme
import com.yassine.desktoplauncher.window.WindowManagerController

object SettingsWindowContent {

    fun create(
        context: Context,
        onWallpaperSelected: (WallpaperTheme) -> Unit
    ): View {
        val view = LayoutInflater.from(context).inflate(R.layout.window_settings, null, false)
        val statusText = view.findViewById<TextView>(R.id.settingsStatusText)
        val internalCountText = view.findViewById<TextView>(R.id.settingsInternalCountText)
        val devBtn = view.findViewById<TextView>(R.id.btnOpenDevOptions)
        val homeBtn = view.findViewById<TextView>(R.id.btnSetDefaultHome)

        statusText.text = context.getString(R.string.settings_status_supported, Build.VERSION.RELEASE)
        internalCountText.text = context.getString(
            R.string.settings_status_note,
            WindowManagerController.MAX_WINDOWS
        )

        devBtn.setOnClickListener {
            try {
                val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } catch (_: Exception) {
                try {
                    val fallback = Intent(Settings.ACTION_SETTINGS)
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                } catch (_: Exception) {
                    Toast.makeText(context, R.string.launch_error, Toast.LENGTH_SHORT).show()
                }
            }
        }

        homeBtn.setOnClickListener {
            try {
                val intent = Intent(Settings.ACTION_HOME_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(context, R.string.launch_error, Toast.LENGTH_SHORT).show()
            }
        }

        view.findViewById<TextView>(R.id.wpAuroraBtn).setOnClickListener {
            onWallpaperSelected(WallpaperTheme.AURORA)
        }
        view.findViewById<TextView>(R.id.wpOceanBtn).setOnClickListener {
            onWallpaperSelected(WallpaperTheme.OCEAN)
        }
        view.findViewById<TextView>(R.id.wpSunsetBtn).setOnClickListener {
            onWallpaperSelected(WallpaperTheme.SUNSET)
        }
        view.findViewById<TextView>(R.id.wpCarbonBtn).setOnClickListener {
            onWallpaperSelected(WallpaperTheme.CARBON)
        }

        return view
    }
}
