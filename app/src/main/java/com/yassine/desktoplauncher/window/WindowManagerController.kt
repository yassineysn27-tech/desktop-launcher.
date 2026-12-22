package com.yassine.desktoplauncher.window

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.yassine.desktoplauncher.R
import com.yassine.desktoplauncher.model.WindowType
import com.yassine.desktoplauncher.util.DisplayUtils
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sqrt

class WindowManagerController(
    private val context: Context,
    private val windowsLayer: FrameLayout,
    private val taskbarRow: LinearLayout,
    private val contentFactory: (WindowType, FloatingWindow) -> View
) {
    private val windows = mutableListOf<FloatingWindow>()
    private var nextWindowId = 1
    private var focusedWindow: FloatingWindow? = null

    fun openWindow(type: WindowType, customTitle: String? = null): FloatingWindow? {
        if (windows.size >= MAX_WINDOWS) {
            Toast.makeText(
                context,
                context.getString(R.string.max_windows_reached, MAX_WINDOWS),
                Toast.LENGTH_SHORT
            ).show()
            return null
        }

        val id = nextWindowId++
        val window = FloatingWindow(
            id = id,
            type = type,
            context = context,
            container = windowsLayer,
            customTitle = customTitle,
            onFocus = { bringToFront(it) },
            onStateChange = { syncTaskbar() },
            onClose = { closeWindow(it) }
        )

        val content = contentFactory(type, window)
        window.setContent(content)
        windowsLayer.addView(window.rootView)
        windows.add(window)

        windowsLayer.post {
            val cW = windowsLayer.width.coerceAtLeast(DisplayUtils.dpToPx(context, 320))
            val cH = windowsLayer.height.coerceAtLeast(DisplayUtils.dpToPx(context, 480))
            val desiredW = DisplayUtils.dpToPx(context, type.defaultWidthDp)
            val desiredH = DisplayUtils.dpToPx(context, type.defaultHeightDp)
            val width = min(desiredW, (cW * 0.90f).toInt())
            val height = min(desiredH, (cH * 0.80f).toInt())

            val cascade = ((windows.size - 1) % 6) * DisplayUtils.dpToPx(context, 22)
            val x = (DisplayUtils.dpToPx(context, 14) + cascade).coerceIn(0, (cW - width).coerceAtLeast(0))
            val y = (DisplayUtils.dpToPx(context, 18) + cascade).coerceIn(0, (cH - height).coerceAtLeast(0))
            window.setBounds(x.toFloat(), y.toFloat(), width, height)
        }

        bringToFront(window)
        syncTaskbar()
        return window
    }

    fun getOpenWindowCount(): Int = windows.size

    fun bringToFront(window: FloatingWindow) {
        if (window.isMinimized) {
            window.restore()
            return
        }
        window.rootView.bringToFront()
        focusedWindow = window
        windows.forEach { it.setFocused(it.id == window.id) }
        syncTaskbar()
    }

    fun closeWindow(window: FloatingWindow) {
        windows.remove(window)
        windowsLayer.removeView(window.rootView)
        if (focusedWindow?.id == window.id) {
            focusedWindow = windows.lastOrNull { !it.isMinimized }
            focusedWindow?.let { it.setFocused(true) }
        }
        syncTaskbar()
    }

    fun tileVisibleWindows() {
        val visible = windows.filter { !it.isMinimized }
        if (visible.isEmpty()) return
        val cW = windowsLayer.width
        val cH = windowsLayer.height
        if (cW <= 0 || cH <= 0) return

        val gap = DisplayUtils.dpToPx(context, 6)
        val count = visible.size
        val cols: Int
        val rows: Int
        if (count == 1) {
            cols = 1; rows = 1
        } else if (count == 2) {
            if (cW > cH) {
                cols = 2; rows = 1
            } else {
                cols = 1; rows = 2
            }
        } else {
            cols = ceil(sqrt(count.toDouble())).toInt()
            rows = ceil(count.toDouble() / cols).toInt()
        }

        val cellW = (cW - gap * (cols + 1)) / cols
        val cellH = (cH - gap * (rows + 1)) / rows

        visible.forEachIndexed { index, win ->
            val col = index % cols
            val row = index / cols
            val x = gap + col * (cellW + gap)
            val y = gap + row * (cellH + gap)
            win.unmaximizeFlagOnly()
            win.setBounds(x.toFloat(), y.toFloat(), cellW, cellH)
        }
        syncTaskbar()
    }

    fun cascadeVisibleWindows() {
        val visible = windows.filter { !it.isMinimized }
        if (visible.isEmpty()) return
        val cW = windowsLayer.width
        val cH = windowsLayer.height
        if (cW <= 0 || cH <= 0) return

        val baseW = (cW * 0.78f).toInt().coerceAtLeast(DisplayUtils.dpToPx(context, 240))
        val baseH = (cH * 0.62f).toInt().coerceAtLeast(DisplayUtils.dpToPx(context, 260))
        val step = DisplayUtils.dpToPx(context, 26)

        visible.forEachIndexed { index, win ->
            val x = (DisplayUtils.dpToPx(context, 10) + (index % 5) * step)
                .coerceIn(0, (cW - baseW).coerceAtLeast(0))
            val y = (DisplayUtils.dpToPx(context, 12) + (index % 5) * step)
                .coerceIn(0, (cH - baseH).coerceAtLeast(0))
            win.unmaximizeFlagOnly()
            win.setBounds(x.toFloat(), y.toFloat(), baseW, baseH)
            win.rootView.bringToFront()
        }
        focusedWindow = visible.last()
        windows.forEach { it.setFocused(it.id == focusedWindow?.id) }
        syncTaskbar()
    }

    fun toggleShowDesktop() {
        if (windows.isEmpty()) return
        val anyVisible = windows.any { !it.isMinimized }
        if (anyVisible) {
            windows.forEach { if (!it.isMinimized) it.minimize() }
        } else {
            windows.forEach { it.restore() }
        }
        syncTaskbar()
    }

    fun handleContainerResize() {
        windows.forEach { win ->
            if (win.isMaximized && !win.isMinimized) {
                win.setBounds(0f, 0f, windowsLayer.width, windowsLayer.height)
            } else {
                win.clampToContainer()
            }
        }
    }

    fun syncTaskbar() {
        taskbarRow.removeAllViews()
        val inflater = LayoutInflater.from(context)
        for (win in windows) {
            val pill = inflater.inflate(R.layout.item_taskbar_window, taskbarRow, false)
            val root = pill.findViewById<LinearLayout>(R.id.taskbarPillRoot)
            val icon = pill.findViewById<ImageView>(R.id.pillIcon)
            val title = pill.findViewById<TextView>(R.id.pillTitle)

            icon.setImageResource(win.type.iconRes)
            title.text = win.title

            val isActive = !win.isMinimized && win.id == focusedWindow?.id
            root.setBackgroundResource(
                if (isActive) R.drawable.bg_taskbar_pill_active else R.drawable.bg_taskbar_pill
            )
            root.alpha = if (win.isMinimized) 0.65f else 1.0f

            pill.setOnClickListener {
                if (win.isMinimized) {
                    win.restore()
                } else if (win.id == focusedWindow?.id) {
                    win.minimize()
                } else {
                    bringToFront(win)
                }
            }
            taskbarRow.addView(pill)
        }
    }

    companion object {
        const val MAX_WINDOWS = 10
    }
}
