package com.yassine.desktoplauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yassine.desktoplauncher.apps.AppsAdapter
import com.yassine.desktoplauncher.apps.AppsWindowContent
import com.yassine.desktoplauncher.apps.BrowserWindowContent
import com.yassine.desktoplauncher.apps.CalculatorWindowContent
import com.yassine.desktoplauncher.apps.FilesWindowContent
import com.yassine.desktoplauncher.apps.NotesWindowContent
import com.yassine.desktoplauncher.apps.SettingsWindowContent
import com.yassine.desktoplauncher.model.AppEntry
import com.yassine.desktoplauncher.model.WallpaperTheme
import com.yassine.desktoplauncher.model.WindowType
import com.yassine.desktoplauncher.util.AppLauncherHelper
import com.yassine.desktoplauncher.util.Prefs
import com.yassine.desktoplauncher.window.FloatingWindow
import com.yassine.desktoplauncher.window.WindowManagerController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var desktopRoot: FrameLayout
    private lateinit var desktopIconsGrid: GridLayout
    private lateinit var windowsLayer: FrameLayout
    private lateinit var taskbarWindowsRow: LinearLayout
    private lateinit var startMenuScrim: View
    private lateinit var startMenuView: View
    private lateinit var startSearchInput: EditText
    private lateinit var startEmptyText: TextView
    private lateinit var startAppsList: RecyclerView
    private lateinit var startQuickToolsRow: LinearLayout
    private lateinit var taskbarClock: TextView
    private lateinit var taskbarBattery: TextView
    private lateinit var desktopBigClock: TextView
    private lateinit var desktopBigDate: TextView

    private lateinit var windowManager: WindowManagerController
    private lateinit var startAppsAdapter: AppsAdapter

    private var installedApps: List<AppEntry> = emptyList()
    private var noteCounter = 1
    private var freeformCascadeCounter = 0

    private val clockHandler = Handler(Looper.getMainLooper())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEEE، d MMMM", Locale("ar"))

    private val clockRunnable = object : Runnable {
        override fun run() {
            val now = Date()
            val t = timeFormat.format(now)
            taskbarClock.text = t
            desktopBigClock.text = t
            desktopBigDate.text = dateFormat.format(now)
            clockHandler.postDelayed(this, 15_000L)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) {
                val pct = (level * 100) / scale
                taskbarBattery.text = "$pct%"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = Prefs(this)
        bindViews()
        applyWallpaper(prefs.wallpaperTheme)

        windowManager = WindowManagerController(
            context = this,
            windowsLayer = windowsLayer,
            taskbarRow = taskbarWindowsRow,
            contentFactory = { type, window -> buildWindowContent(type, window) }
        )

        setupTaskbarControls()
        setupStartMenu()
        refreshInstalledApps()
        populateDesktopIcons()
        registerBackHandler()

        windowsLayer.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if ((right - left) != (oldRight - oldLeft) || (bottom - top) != (oldBottom - oldTop)) {
                windowManager.handleContainerResize()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        clockHandler.removeCallbacks(clockRunnable)
        clockHandler.post(clockRunnable)
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        refreshInstalledApps()
        populateDesktopIcons()
    }

    override fun onPause() {
        super.onPause()
        clockHandler.removeCallbacks(clockRunnable)
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: IllegalArgumentException) {
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        windowsLayer.post { windowManager.handleContainerResize() }
    }

    private fun bindViews() {
        desktopRoot = findViewById(R.id.desktopRoot)
        desktopIconsGrid = findViewById(R.id.desktopIconsGrid)
        windowsLayer = findViewById(R.id.windowsLayer)
        taskbarWindowsRow = findViewById(R.id.taskbarWindowsRow)
        startMenuScrim = findViewById(R.id.startMenuScrim)
        startMenuView = findViewById(R.id.startMenuView)
        startSearchInput = startMenuView.findViewById(R.id.startSearchInput)
        startEmptyText = startMenuView.findViewById(R.id.startEmptyText)
        startAppsList = startMenuView.findViewById(R.id.startAppsList)
        startQuickToolsRow = startMenuView.findViewById(R.id.startQuickToolsRow)
        taskbarClock = findViewById(R.id.taskbarClock)
        taskbarBattery = findViewById(R.id.taskbarBattery)
        desktopBigClock = findViewById(R.id.desktopBigClock)
        desktopBigDate = findViewById(R.id.desktopBigDate)
    }

    private fun applyWallpaper(theme: WallpaperTheme) {
        prefs.wallpaperTheme = theme
        desktopRoot.setBackgroundResource(theme.drawableRes)
    }

    private fun setupTaskbarControls() {
        findViewById<View>(R.id.btnStart).setOnClickListener {
            toggleStartMenu()
        }
        findViewById<ImageButton>(R.id.btnTileWindows).setOnClickListener {
            hideStartMenu()
            windowManager.tileVisibleWindows()
        }
        findViewById<ImageButton>(R.id.btnCascadeWindows).setOnClickListener {
            hideStartMenu()
            windowManager.cascadeVisibleWindows()
        }
        findViewById<ImageButton>(R.id.btnShowDesktop).setOnClickListener {
            hideStartMenu()
            windowManager.toggleShowDesktop()
        }
        findViewById<View>(R.id.statusTray).setOnClickListener {
            hideStartMenu()
            windowManager.openWindow(WindowType.SETTINGS)
        }
        startMenuScrim.setOnClickListener { hideStartMenu() }
    }

    private fun setupStartMenu() {
        startAppsAdapter = AppsAdapter(
            onLaunchNormal = { app ->
                hideStartMenu()
                AppLauncherHelper.launchNormal(this, app.packageName)
            },
            onLaunchFreeform = { app ->
                hideStartMenu()
                AppLauncherHelper.launchInFreeform(this, app.packageName, freeformCascadeCounter++)
            },
            onLongPressPin = { app ->
                togglePinApp(app)
            }
        )
        startAppsList.layoutManager = LinearLayoutManager(this)
        startAppsList.adapter = startAppsAdapter

        startQuickToolsRow.removeAllViews()
        val inflater = LayoutInflater.from(this)
        WindowType.entries.forEach { type ->
            val tile = inflater.inflate(R.layout.item_desktop_icon, startQuickToolsRow, false)
            tile.findViewById<ImageView>(R.id.iconImage).setImageResource(type.iconRes)
            tile.findViewById<TextView>(R.id.iconLabel).setText(type.titleRes)
            tile.setOnClickListener {
                hideStartMenu()
                openToolWindow(type)
            }
            startQuickToolsRow.addView(tile)
        }

        startSearchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filterStartApps(s?.toString() ?: "")
            }
        })
    }

    private fun openToolWindow(type: WindowType) {
        if (type == WindowType.NOTES) {
            val id = noteCounter++
            val title = "${getString(R.string.notes)} $id"
            windowManager.openWindow(WindowType.NOTES, title)
        } else {
            windowManager.openWindow(type)
        }
    }

    private fun buildWindowContent(type: WindowType, window: FloatingWindow): View {
        return when (type) {
            WindowType.APPS -> AppsWindowContent.create(
                context = this,
                appsProvider = { installedApps },
                onLaunchNormal = { app -> AppLauncherHelper.launchNormal(this, app.packageName) },
                onLaunchFreeform = { app ->
                    AppLauncherHelper.launchInFreeform(this, app.packageName, freeformCascadeCounter++)
                },
                onTogglePin = { app -> togglePinApp(app) }
            )
            WindowType.BROWSER -> BrowserWindowContent.create(this, window)
            WindowType.NOTES -> {
                val assignedId = window.id
                NotesWindowContent.create(
                    context = this,
                    noteId = assignedId,
                    prefs = prefs,
                    onOpenNewNote = { openToolWindow(WindowType.NOTES) }
                )
            }
            WindowType.CALCULATOR -> CalculatorWindowContent.create(this)
            WindowType.FILES -> FilesWindowContent.create(this)
            WindowType.SETTINGS -> SettingsWindowContent.create(
                context = this,
                onWallpaperSelected = { theme -> applyWallpaper(theme) }
            )
        }
    }

    private fun populateDesktopIcons() {
        desktopIconsGrid.removeAllViews()
        val inflater = LayoutInflater.from(this)

        // Built-in multi-window tool shortcuts
        WindowType.entries.forEach { type ->
            val view = inflater.inflate(R.layout.item_desktop_icon, desktopIconsGrid, false)
            view.findViewById<ImageView>(R.id.iconImage).setImageResource(type.iconRes)
            view.findViewById<TextView>(R.id.iconLabel).setText(type.titleRes)
            view.setOnClickListener {
                hideStartMenu()
                openToolWindow(type)
            }
            desktopIconsGrid.addView(view)
        }

        // User-pinned installed apps
        val pinned = prefs.getPinnedPackages()
        val pinnedApps = installedApps.filter { pinned.contains(it.packageName) }
        pinnedApps.forEach { app ->
            val view = inflater.inflate(R.layout.item_desktop_icon, desktopIconsGrid, false)
            view.findViewById<ImageView>(R.id.iconImage).setImageDrawable(app.icon)
            view.findViewById<TextView>(R.id.iconLabel).text = app.label
            view.setOnClickListener {
                hideStartMenu()
                AppLauncherHelper.launchInFreeform(this, app.packageName, freeformCascadeCounter++)
            }
            view.setOnLongClickListener {
                togglePinApp(app)
                true
            }
            desktopIconsGrid.addView(view)
        }
    }

    private fun togglePinApp(app: AppEntry) {
        val added = prefs.togglePinnedPackage(app.packageName)
        val msg = if (added) {
            getString(R.string.pinned_added, app.label)
        } else {
            getString(R.string.pinned_removed, app.label)
        }
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        populateDesktopIcons()
    }

    private fun refreshInstalledApps() {
        installedApps = AppLauncherHelper.getInstalledApps(this)
        filterStartApps(startSearchInput.text?.toString() ?: "")
    }

    private fun filterStartApps(query: String) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) installedApps else installedApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
        startAppsAdapter.submitList(filtered)
        startEmptyText.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        startAppsList.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun toggleStartMenu() {
        if (startMenuView.visibility == View.VISIBLE) {
            hideStartMenu()
        } else {
            startMenuScrim.visibility = View.VISIBLE
            startMenuView.visibility = View.VISIBLE
            startMenuScrim.bringToFront()
            startMenuView.bringToFront()
            findViewById<View>(R.id.taskbar).bringToFront()
            filterStartApps(startSearchInput.text?.toString() ?: "")
        }
    }

    private fun hideStartMenu() {
        startMenuScrim.visibility = View.GONE
        startMenuView.visibility = View.GONE
    }

    private fun registerBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (startMenuView.visibility == View.VISIBLE) {
                    hideStartMenu()
                }
                // Home launcher stays alive on back press
            }
        })
    }
}
