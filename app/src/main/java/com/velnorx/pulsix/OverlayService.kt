package com.velnorx.pulsix

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.content.pm.ServiceInfo

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var dock: DockView? = null
    private var params: WindowManager.LayoutParams? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var expanded = false
    private var quickMode = false

    private val refreshRunnable = object : Runnable {
        override fun run() {
            dock?.refreshHeaderOnly()
            mainHandler.postDelayed(this, 5000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        liveService = this
        createNotificationChannel()
        val notification = serviceNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        attachDock()
        mainHandler.post(refreshRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf(); return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        dock?.let { try { windowManager.removeView(it) } catch (_: Exception) { } }
        dock = null
        liveService = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun attachDock() {
        val view = DockView(this,
            onTap = { toggleExpanded(false) },
            onLongPress = { toggleExpanded(true) },
            onSwipeLeft = { skipNext() },
            onSwipeRight = { skipPrevious() },
            onSwipeUp = { dismissLatest() },
            onSwipeDown = { toggleExpanded(false) }
        )
        dock = view
        params = makeParams()
        try { windowManager.addView(view, params) } catch (_: Exception) { stopSelf() }
    }

    private fun makeParams(): WindowManager.LayoutParams {
        val density = resources.displayMetrics.density
        val edge = AppPrefs.string(this, "edge", "Top").lowercase()
        val width = if (expanded) AppPrefs.int(this, "expanded_width", 340) else AppPrefs.int(this, "dock_width", 190)
        val height = if (expanded) AppPrefs.int(this, "expanded_height", 410) else AppPrefs.int(this, "dock_height", 48)
        val maxWidth = (resources.displayMetrics.widthPixels / density).toInt() - 18
        val safeWidth = width.coerceIn(120, maxWidth.coerceAtLeast(120))
        val safeHeight = if (expanded) height.coerceIn(220, 620) else height.coerceIn(34, 90)
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        val lp = WindowManager.LayoutParams(
            (safeWidth * density).toInt(), (safeHeight * density).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags, PixelFormat.TRANSLUCENT
        )
        when (edge) {
            "left" -> {
                lp.gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL
                lp.x = ((AppPrefs.int(this, "offset_x", 0) + 12) * density).toInt()
                lp.y = (AppPrefs.int(this, if (expanded) "expanded_offset" else "offset_y", 18) * density).toInt()
            }
            "right" -> {
                lp.gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
                lp.x = ((AppPrefs.int(this, "offset_x", 0) + 12) * density).toInt()
                lp.y = (AppPrefs.int(this, if (expanded) "expanded_offset" else "offset_y", 18) * density).toInt()
            }
            "bottom" -> {
                lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                lp.x = (AppPrefs.int(this, "offset_x", 0) * density).toInt()
                lp.y = ((AppPrefs.int(this, if (expanded) "expanded_offset" else "offset_y", 18) + 12) * density).toInt()
            }
            else -> {
                lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                lp.x = (AppPrefs.int(this, "offset_x", 0) * density).toInt()
                lp.y = (AppPrefs.int(this, if (expanded) "expanded_offset" else "offset_y", 18) * density).toInt()
            }
        }
        if (AppPrefs.bool(this, "lock_screen", false)) lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        return lp
    }

    private fun toggleExpanded(showQuick: Boolean) {
        expanded = if (expanded && quickMode == showQuick) false else true
        quickMode = showQuick
        dock?.setExpanded(expanded, quickMode)
        updateWindow()
    }

    fun refreshFromSettings() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { refreshFromSettings() }; return
        }
        dock?.applyPreferences()
        updateWindow()
        dock?.refreshContent()
    }

    private fun updateWindow() {
        val view = dock ?: return
        val lp = makeParams()
        params = lp
        try { windowManager.updateViewLayout(view, lp) } catch (_: Exception) { }
    }

    private fun dismissLatest() {
        if (!AppPrefs.bool(this, "gesture_dismiss", true)) return
        val latest = AppPrefs.notifications(this).firstOrNull() ?: return
        PulsixNotificationListener.dismiss(latest.key)
    }

    private fun skipNext() {
        if (AppPrefs.bool(this, "gesture_music", true)) currentController()?.transportControls?.skipToNext()
        dock?.refreshContent()
    }

    private fun skipPrevious() {
        if (AppPrefs.bool(this, "gesture_music", true)) currentController()?.transportControls?.skipToPrevious()
        dock?.refreshContent()
    }

    fun togglePlayPause() {
        val controller = currentController() ?: return
        val playing = controller.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
        if (playing) controller.transportControls.pause() else controller.transportControls.play()
        mainHandler.postDelayed({ dock?.refreshContent() }, 250)
    }

    fun currentController(): MediaController? {
        return try {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val sessions = manager.getActiveSessions(ComponentName(this, PulsixNotificationListener::class.java))
            sessions.firstOrNull { it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
        } catch (_: SecurityException) { null } catch (_: Exception) { null }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "PULSIX dock", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Keeps your PULSIX floating dock available"
                setShowBadge(false)
            }
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun serviceNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID) else Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("PULSIX is active")
            .setContentText("Your customizable dock is running · tap to configure")
            .setContentIntent(open)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "pulsix_service"
        private const val NOTIFICATION_ID = 7162
        private const val ACTION_STOP = "com.velnorx.pulsix.STOP"
        @Volatile private var liveService: OverlayService? = null

        fun start(context: Context) {
            val intent = Intent(context, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }

        fun refreshOverlay() {
            liveService?.refreshFromSettings()
        }
    }
}
