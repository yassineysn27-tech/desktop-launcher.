package com.yassine.desktoplauncher.util

import android.content.Context
import com.yassine.desktoplauncher.model.WallpaperTheme

class Prefs(context: Context) {
    private val prefs = context.getSharedPreferences("desktop_launcher_prefs", Context.MODE_PRIVATE)

    var wallpaperTheme: WallpaperTheme
        get() = WallpaperTheme.fromKey(prefs.getString(KEY_WALLPAPER, WallpaperTheme.AURORA.key))
        set(value) = prefs.edit().putString(KEY_WALLPAPER, value.key).apply()

    fun getNoteText(noteId: Int): String {
        return prefs.getString("note_text_$noteId", "") ?: ""
    }

    fun saveNoteText(noteId: Int, text: String) {
        prefs.edit().putString("note_text_$noteId", text).apply()
    }

    fun getPinnedPackages(): Set<String> {
        return prefs.getStringSet(KEY_PINNED_APPS, emptySet())?.toSet() ?: emptySet()
    }

    fun togglePinnedPackage(pkg: String): Boolean {
        val current = getPinnedPackages().toMutableSet()
        val added = if (current.contains(pkg)) {
            current.remove(pkg)
            false
        } else {
            current.add(pkg)
            true
        }
        prefs.edit().putStringSet(KEY_PINNED_APPS, current).apply()
        return added
    }

    companion object {
        private const val KEY_WALLPAPER = "wallpaper_theme"
        private const val KEY_PINNED_APPS = "pinned_apps"
    }
}
