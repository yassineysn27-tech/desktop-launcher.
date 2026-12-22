package com.yassine.desktoplauncher.window

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import com.yassine.desktoplauncher.R
import com.yassine.desktoplauncher.model.WindowType
import com.yassine.desktoplauncher.util.DisplayUtils
import kotlin.math.max
import kotlin.math.roundToInt

class FloatingWindow(
    val id: Int,
    val type: WindowType,
    private val context: Context,
    private val container: FrameLayout,
    customTitle: String? = null,
    private val onFocus: (FloatingWindow) -> Unit,
    private val onStateChange: () -> Unit,
    private val onClose: (FloatingWindow) -> Unit
) {
    val rootView: FrameLayout = LayoutInflater.from(context)
        .inflate(R.layout.view_floating_window, container, false) as FrameLayout

    private val headerView: View = rootView.findViewById(R.id.windowHeader)
    private val iconView: ImageView = rootView.findViewById(R.id.windowIcon)
    private val titleView: TextView = rootView.findViewById(R.id.windowTitle)
    private val btnMinimize: ImageButton = rootView.findViewById(R.id.btnWinMinimize)
    private val btnMaximize: ImageButton = rootView.findViewById(R.id.btnWinMaximize)
    private val btnClose: ImageButton = rootView.findViewById(R.id.btnWinClose)
    val contentContainer: FrameLayout = rootView.findViewById(R.id.windowContent)
    private val resizeHandle: ImageView = rootView.findViewById(R.id.windowResizeHandle)

    var title: String = customTitle ?: context.getString(type.titleRes)
        private set

    var isMinimized: Boolean = false
        private set

    var isMaximized: Boolean = false
        private set

    var isFocused: Boolean = false
        private set

    private var savedX = 0f
    private var savedY = 0f
    private var savedWidth = 0
    private var savedHeight = 0

    var onDestroyCallback: (() -> Unit)? = null

    init {
        iconView.setImageResource(type.iconRes)
        titleView.text = title
        setupControls()
        setupDrag()
        setupResize()
        setupFocusOnTouch()
    }

    fun setTitle(newTitle: String) {
        title = newTitle
        titleView.text = newTitle
        onStateChange()
    }

    fun setContent(view: View) {
        contentContainer.removeAllViews()
        contentContainer.addView(view)
    }

    fun setBounds(x: Float, y: Float, width: Int, height: Int) {
        val lp = (rootView.layoutParams as? FrameLayout.LayoutParams)
            ?: FrameLayout.LayoutParams(width, height)
        lp.width = max(DisplayUtils.dpToPx(context, MIN_WIDTH_DP), width)
        lp.height = max(DisplayUtils.dpToPx(context, MIN_HEIGHT_DP), height)
        rootView.layoutParams = lp
        rootView.x = x
        rootView.y = y
        clampToContainer()
    }

    fun setFocused(focused: Boolean) {
        isFocused = focused
        rootView.setBackgroundResource(
            if (focused) R.drawable.bg_window_frame_active else R.drawable.bg_window_frame
        )
        headerView.alpha = if (focused) 1f else 0.85f
    }

    fun minimize() {
        isMinimized = true
        rootView.visibility = View.GONE
        onStateChange()
    }

    fun restore() {
        isMinimized = false
        rootView.visibility = View.VISIBLE
        clampToContainer()
        onFocus(this)
        onStateChange()
    }

    fun toggleMaximize() {
        val maxW = container.width
        val maxH = container.height
        if (maxW <= 0 || maxH <= 0) return

        if (!isMaximized) {
            savedX = rootView.x
            savedY = rootView.y
            savedWidth = rootView.width
            savedHeight = rootView.height
            isMaximized = true
            setBounds(0f, 0f, maxW, maxH)
            resizeHandle.visibility = View.GONE
        } else {
            isMaximized = false
            setBounds(savedX, savedY, savedWidth, savedHeight)
            resizeHandle.visibility = View.VISIBLE
        }
        onFocus(this)
        onStateChange()
    }

    fun unmaximizeFlagOnly() {
        if (isMaximized) {
            isMaximized = false
            resizeHandle.visibility = View.VISIBLE
        }
    }

    fun clampToContainer() {
        val cW = container.width
        val cH = container.height
        if (cW <= 0 || cH <= 0) return
        val lp = rootView.layoutParams ?: return
        val w = if (lp.width > 0) lp.width else rootView.width

        val minVisibleW = DisplayUtils.dpToPx(context, 72)
        val minVisibleH = DisplayUtils.dpToPx(context, 44)
        val clampedX = rootView.x.coerceIn(-(w - minVisibleW).toFloat(), (cW - minVisibleW).toFloat())
        val clampedY = rootView.y.coerceIn(0f, (cH - minVisibleH).toFloat())
        rootView.x = clampedX
        rootView.y = clampedY
    }

    private fun setupControls() {
        btnMinimize.setOnClickListener { minimize() }
        btnMaximize.setOnClickListener { toggleMaximize() }
        btnClose.setOnClickListener {
            onDestroyCallback?.invoke()
            onClose(this)
        }
    }

    private fun setupFocusOnTouch() {
        rootView.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                onFocus(this)
            }
            false
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupDrag() {
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0f
        var startY = 0f

        headerView.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    onFocus(this)
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = rootView.x
                    startY = rootView.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (isMaximized && (kotlin.math.abs(dx) > 12f || kotlin.math.abs(dy) > 12f)) {
                        // Restore window under finger when dragging out of maximized state
                        isMaximized = false
                        resizeHandle.visibility = View.VISIBLE
                        val restoreW = savedWidth.coerceAtLeast(DisplayUtils.dpToPx(context, 260))
                        val restoreH = savedHeight.coerceAtLeast(DisplayUtils.dpToPx(context, 300))
                        setBounds(event.rawX - restoreW / 2f, event.rawY - 30f, restoreW, restoreH)
                        startX = rootView.x
                        startY = rootView.y
                        downRawX = event.rawX
                        downRawY = event.rawY
                    } else if (!isMaximized) {
                        rootView.x = startX + dx
                        rootView.y = startY + dy
                        clampToContainer()
                    }
                    true
                }
                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupResize() {
        var downRawX = 0f
        var downRawY = 0f
        var startW = 0
        var startH = 0

        resizeHandle.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    onFocus(this)
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startW = rootView.width
                    startH = rootView.height
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    val minW = DisplayUtils.dpToPx(context, MIN_WIDTH_DP)
                    val minH = DisplayUtils.dpToPx(context, MIN_HEIGHT_DP)
                    val maxW = (container.width - rootView.x).roundToInt().coerceAtLeast(minW)
                    val maxH = (container.height - rootView.y).roundToInt().coerceAtLeast(minH)

                    val lp = rootView.layoutParams as FrameLayout.LayoutParams
                    lp.width = (startW + dx.roundToInt()).coerceIn(minW, maxW)
                    lp.height = (startH + dy.roundToInt()).coerceIn(minH, maxH)
                    rootView.layoutParams = lp
                    true
                }
                else -> false
            }
        }
    }

    companion object {
        const val MIN_WIDTH_DP = 210
        const val MIN_HEIGHT_DP = 180
    }
}
