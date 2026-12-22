package com.yassine.desktoplauncher.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.yassine.desktoplauncher.R

enum class WindowType(
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int
) {
    APPS(R.string.all_apps, R.drawable.ic_apps, 320, 440),
    BROWSER(R.string.browser, R.drawable.ic_browser, 340, 460),
    NOTES(R.string.notes, R.drawable.ic_notes, 290, 340),
    CALCULATOR(R.string.calculator, R.drawable.ic_calculator, 270, 390),
    FILES(R.string.files, R.drawable.ic_files, 320, 400),
    SETTINGS(R.string.settings, R.drawable.ic_settings, 320, 460)
}
