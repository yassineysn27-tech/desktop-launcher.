package com.yassine.desktoplauncher.model

import androidx.annotation.DrawableRes
import com.yassine.desktoplauncher.R

enum class WallpaperTheme(
    val key: String,
    @DrawableRes val drawableRes: Int
) {
    AURORA("aurora", R.drawable.bg_wp_aurora),
    OCEAN("ocean", R.drawable.bg_wp_ocean),
    SUNSET("sunset", R.drawable.bg_wp_sunset),
    CARBON("carbon", R.drawable.bg_wp_carbon);

    companion object {
        fun fromKey(key: String?): WallpaperTheme {
            return entries.firstOrNull { it.key == key } ?: AURORA
        }
    }
}
