package io.github.bozinsky2023.ingameassistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.Display
import android.view.WindowManager
import android.widget.Toast
import io.github.bozinsky2023.ingameassistant.core.AppLists
import io.github.bozinsky2023.ingameassistant.core.BarGeometry
import io.github.bozinsky2023.ingameassistant.core.ForegroundTracker

/** Osserva quale app è in primo piano e mostra la barra solo sopra i giochi selezionati. */
class AssistantService : Service(), Drawer.Listener {
    private val main = Handler(Looper.getMainLooper())
    private val thread = HandlerThread("assistant")
    private lateinit var worker: Handler
    private lateinit var prefs: Prefs
    private lateinit var usage: UsageReader
    private lateinit var catalog: AppCatalog
    private lateinit var launcher: FloatingLauncher
    private lateinit var tracker: ForegroundTracker // solo sul thread "assistant"
    private lateinit var windowContext: Context
    private lateinit var windows: WindowManager
    private lateinit var bar: EdgeBar
    private lateinit var drawer: Drawer
    private var game: String? = null
    private var running = false

    private val poll = object : Runnable {
        override fun run() {
            check()
            worker.postDelayed(this, POLL_MS)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_ON) resume() else pause()
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) = bar.reposition()
    }

    private val configurationListener = object : ComponentCallbacks {
        override fun onConfigurationChanged(newConfig: Configuration) = bar.reposition()

        @Deprecated("Richiesto dall'interfaccia")
        override fun onLowMemory() = Unit
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        try {
            startForeground(
                NOTIFICATION_ID,
                notification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } catch (e: RuntimeException) {
            Log.w(TAG, "Avvio in primo piano rifiutato dal sistema", e)
            stopSelf()
            return
        }
        prefs = Prefs(this)
        usage = UsageReader(this)
        catalog = AppCatalog(this)
        launcher = FloatingLauncher(this)
        tracker = ForegroundTracker(catalog.homePackages())

        val displays = getSystemService(DisplayManager::class.java)
        windowContext = createWindowContext(
            displays.getDisplay(Display.DEFAULT_DISPLAY),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            null,
        )
        windows = windowContext.getSystemService(WindowManager::class.java)
        val themed = ContextThemeWrapper(windowContext, R.style.AppTheme)
        bar = EdgeBar(themed, windows, ::openDrawer)
        drawer = Drawer(themed, windows, this)

        thread.start()
        worker = Handler(thread.looper)
        running = true
        displays.registerDisplayListener(displayListener, main)
        windowContext.registerComponentCallbacks(configurationListener)
        registerReceiver(
            screenReceiver,
            IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_SCREEN_OFF) },
            RECEIVER_NOT_EXPORTED,
        )
        if (getSystemService(PowerManager::class.java).isInteractive) resume()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int =
        if (running) START_STICKY else START_NOT_STICKY

    override fun onDestroy() {
        if (running) {
            running = false
            unregisterReceiver(screenReceiver)
            windowContext.unregisterComponentCallbacks(configurationListener)
            getSystemService(DisplayManager::class.java).unregisterDisplayListener(displayListener)
            pause()
            thread.quitSafely()
        }
        super.onDestroy()
    }

    private fun resume() {
        worker.removeCallbacks(poll)
        worker.post(poll)
    }

    private fun pause() {
        worker.removeCallbacksAndMessages(null)
        onGame(null)
    }

    private fun check() {
        val found = if (Permissions.ready(this)) {
            val now = System.currentTimeMillis()
            if (now < tracker.lastTime) tracker.reset()
            val from = if (tracker.lastTime == 0L) now - FIRST_SCAN_MS else tracker.lastTime
            tracker.apply(usage.events(from, now + 1))
            tracker.visibleAmong(prefs.games)
        } else {
            null
        }
        main.post { if (running && isScreenOn()) onGame(found) }
    }

    private fun isScreenOn() = getSystemService(PowerManager::class.java).isInteractive

    private fun onGame(found: String?) {
        game = found
        if (found == null) {
            drawer.close()
            bar.hide()
        } else {
            bar.show()
            bar.reposition()
        }
    }

    private fun openDrawer() {
        if (!drawer.isOpen && drawer.open()) loadShortcuts()
    }

    private fun loadShortcuts() {
        val current = game
        worker.post {
            val apps = catalog.launchable().associateBy { it.packageName }
            val favorites = AppLists.installedOnly(prefs.favorites, apps.keys)
            val now = System.currentTimeMillis()
            val excluded = catalog.homePackages() + favorites + setOfNotNull(packageName, current)
            val recents = AppLists.recents(
                usage.events(now - RECENTS_MS, now + 1), excluded, apps.keys, MAX_RECENTS,
            )
            val recentIcons = recents.mapNotNull(apps::get).map(catalog::withIcon)
            val favoriteIcons = favorites.mapNotNull(apps::get).map(catalog::withIcon)
            main.post { drawer.showShortcuts(recentIcons, favoriteIcons) }
        }
    }

    override fun onLaunch(packageName: String) {
        val screen = windows.maximumWindowMetrics.bounds
        val bounds = BarGeometry.floatingBounds(screen.width(), screen.height())
        // Prima l'avvio, poi la chiusura: Android lo consente finché la tendina è visibile.
        if (!launcher.launch(packageName, bounds)) {
            Toast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show()
        }
        drawer.close()
    }

    override fun onGridRequested() {
        worker.post {
            val apps = catalog.launchable().map(catalog::withIcon)
            main.post { drawer.showGrid(apps, prefs.favorites.toSet()) }
        }
    }

    override fun onFavoriteToggled(packageName: String) {
        prefs.favorites = AppLists.toggle(prefs.favorites, packageName)
        loadShortcuts()
    }


    private fun notification(): Notification {
        val channel = NotificationChannel(
            CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val TAG = "inGameAssistant"
        private const val CHANNEL = "assistant"
        private const val NOTIFICATION_ID = 1
        private const val POLL_MS = 1_000L
        private const val FIRST_SCAN_MS = 12 * 3_600_000L
        private const val RECENTS_MS = 24 * 3_600_000L
        private const val MAX_RECENTS = 8

        /** Avvia o ferma il servizio secondo i permessi e i giochi scelti. */
        fun sync(context: Context) {
            val service = Intent(context, AssistantService::class.java)
            if (Permissions.ready(context) && Prefs(context).games.isNotEmpty()) {
                try {
                    context.startForegroundService(service)
                } catch (e: RuntimeException) {
                    Log.w(TAG, "Il sistema non consente l'avvio adesso", e)
                }
            } else {
                context.stopService(service)
            }
        }
    }
}
