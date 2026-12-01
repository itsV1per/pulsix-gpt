package com.velnorx.pulsix

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.session.PlaybackState
import android.os.SystemClock
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.ImageView
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.drawable.GradientDrawable

class DockView(
    context: Context,
    private val onTap: () -> Unit,
    private val onLongPress: () -> Unit,
    private val onSwipeLeft: () -> Unit,
    private val onSwipeRight: () -> Unit,
    private val onSwipeUp: () -> Unit,
    private val onSwipeDown: () -> Unit
) : LinearLayout(context) {
    private var expanded = false
    private var quickMode = false
    private var phase = 0f
    private var primary = AppPrefs.primaryColor(context)
    private var accent = AppPrefs.accentColor(context)
    private var effect = AppPrefs.string(context, "effect", "Pulse")
    private var shape = AppPrefs.string(context, "shape", "Pill")
    private var glowAnimator: ValueAnimator? = null
    private var headerTitle: TextView? = null
    private var headerBadge: TextView? = null
    private var headerEqualizer: EqualizerView? = null
    private var mediaTitleView: TextView? = null
    private var mediaArtistView: TextView? = null
    private var panelEqualizer: EqualizerView? = null
    private var playPauseButton: Button? = null
    private var screenTimeView: TextView? = null
    private val density = resources.displayMetrics.density

    init {
        orientation = VERTICAL
        setWillNotDraw(false)
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        clipChildren = false
        clipToPadding = false
        background = null
        applyPreferences()
        render()
    }

    fun applyPreferences() {
        primary = AppPrefs.primaryColor(context)
        accent = AppPrefs.accentColor(context)
        effect = AppPrefs.string(context, "effect", "Pulse")
        shape = AppPrefs.string(context, "shape", "Pill")
        startGlowAnimation()
        invalidate()
    }

    fun setExpanded(value: Boolean, quick: Boolean = false) {
        expanded = value
        quickMode = quick
        render()
    }

    fun refreshContent() {
        if (expanded) render() else refreshHeaderOnly()
    }

    fun refreshHeaderOnly() {
        updateHeader()
        val controller = OverlayServiceInstance.controller(context)
        val playing = controller?.playbackState?.state == PlaybackState.STATE_PLAYING
        mediaTitleView?.text = controller?.metadata?.getString("android.media.metadata.TITLE")
            ?.takeIf { it.isNotBlank() }?.take(40) ?: "No active music session"
        mediaArtistView?.text = controller?.metadata?.getString("android.media.metadata.ARTIST")
            ?.takeIf { it.isNotBlank() }?.take(48) ?: "Start music in any supported app"
        playPauseButton?.text = if (playing) "Ⅱ" else "▶"
        val animate = playing && !AppPrefs.bool(context, "battery_saver", false)
        headerEqualizer?.isPlaying = animate
        panelEqualizer?.isPlaying = animate
        if (AppPrefs.bool(context, "show_screen_time", true)) {
            screenTimeView?.text = if (UsageTime.hasAccess(context)) UsageTime.format(UsageTime.todayMillis(context)) else "Enable Usage Access"
        }
    }

    private fun render() {
        removeAllViews()
        headerTitle = null
        headerBadge = null
        headerEqualizer = null
        mediaTitleView = null
        mediaArtistView = null
        panelEqualizer = null
        playPauseButton = null
        screenTimeView = null
        setPadding(dp(if (expanded) 12 else 8), dp(if (expanded) 10 else 4), dp(if (expanded) 12 else 8), dp(if (expanded) 8 else 4))
        val header = buildHeader()
        addView(header, LayoutParams(-1, dp(if (expanded) 48 else AppPrefs.int(context, "dock_height", 48).coerceIn(34, 90) - 8)))
        if (expanded) {
            val divider = View(context).apply { setBackgroundColor(0xFF4B3B61.toInt()) }
            addView(divider, LayoutParams(-1, dp(1)))
            val scroll = ScrollView(context).apply { isVerticalScrollBarEnabled = false; clipToPadding = false }
            scroll.addView(if (quickMode) buildQuickMenu() else buildLivePanel())
            addView(scroll, LayoutParams(-1, 0, 1f))
        }
        updateHeader()
    }

    private fun buildHeader(): View {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
        }
        val mark = ImageView(context).apply {
            setImageResource(R.drawable.ic_velnorx_mark)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(0xFF282039.toInt()); setStroke(dp(1), primary)
            }
        }
        row.addView(mark, LayoutParams(dp(31), dp(31)))
        val titleColumn = LinearLayout(context).apply {
            orientation = VERTICAL; setPadding(dp(8), 0, 0, 0); gravity = android.view.Gravity.CENTER_VERTICAL
        }
        val title = TextView(context).apply {
            text = "PULSIX"; textSize = 11f; letterSpacing = .16f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); maxLines = 1
        }
        val sub = TextView(context).apply {
            text = "BY VELNORX"; textSize = 8f; letterSpacing = .12f; setTextColor(0xFFBEB1D7.toInt())
        }
        titleColumn.addView(title); titleColumn.addView(sub)
        row.addView(titleColumn, LayoutParams(0, -2, 1f))
        headerTitle = title
        val equalizer = EqualizerView(context).apply { isPlaying = OverlayServiceInstance.playing(context) }
        headerEqualizer = equalizer
        row.addView(equalizer, LayoutParams(dp(35), dp(22)))
        val badge = TextView(context).apply {
            gravity = android.view.Gravity.CENTER; textSize = 9f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFFE94D79.toInt()) }
            setPadding(dp(5), dp(3), dp(5), dp(3))
        }
        headerBadge = badge
        row.addView(badge, LayoutParams(dp(25), dp(25)).apply { leftMargin = dp(6) })

        val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean { this@DockView.onTap(); return true }
            override fun onLongPress(e: MotionEvent) { this@DockView.onLongPress() }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (e1 == null) return false
                val dx = e2.x - e1.x
                val dy = e2.y - e1.y
                if (kotlin.math.abs(dx) > kotlin.math.abs(dy) && kotlin.math.abs(dx) > dp(55)) {
                    if (dx < 0) this@DockView.onSwipeLeft() else this@DockView.onSwipeRight()
                } else if (kotlin.math.abs(dy) > dp(55)) {
                    if (dy < 0) this@DockView.onSwipeUp() else this@DockView.onSwipeDown()
                }
                return true
            }
        })
        row.setOnTouchListener { _, event -> gestures.onTouchEvent(event) }
        return row
    }

    private fun updateHeader() {
        val count = AppPrefs.notifications(context).size
        headerBadge?.apply {
            visibility = if (AppPrefs.bool(context, "show_counter", true) && count > 0) View.VISIBLE else View.GONE
            text = if (count > 99) "99+" else count.toString()
        }
        val controller = OverlayServiceInstance.controller(context)
        val title = controller?.metadata?.getString("android.media.metadata.TITLE")
        headerTitle?.text = title?.takeIf { it.isNotBlank() }?.take(18) ?: "PULSIX"
        headerEqualizer?.isPlaying = controller?.playbackState?.state == PlaybackState.STATE_PLAYING && !AppPrefs.bool(context, "battery_saver", false)
    }

    private fun buildLivePanel(): View {
        val column = LinearLayout(context).apply { orientation = VERTICAL; setPadding(dp(4), dp(8), dp(4), dp(10)) }
        val top = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        top.addView(label("LIVE CONTROL CENTER", 10f, primary), LayoutParams(0, -2, 1f))
        top.addView(actionButton("×") { onTap() }, LayoutParams(dp(34), dp(32)))
        column.addView(top)

        if (AppPrefs.bool(context, "show_screen_time", true)) {
            val time = if (UsageTime.hasAccess(context)) UsageTime.format(UsageTime.todayMillis(context)) else "Enable Usage Access"
            val card = smallCard()
            val left = LinearLayout(context).apply { orientation = VERTICAL }
            left.addView(label("TODAY'S SCREEN TIME", 9f, 0xFFB4A7C8.toInt()))
            screenTimeView = label(time, 20f, Color.WHITE, true)
            left.addView(screenTimeView)
            card.addView(left, LayoutParams(0, -2, 1f))
            card.addView(label("◷", 22f, primary))
            column.addView(card, matchWidth().apply { topMargin = dp(7) })
        }

        val mediaCard = smallCard()
        val mediaColumn = LinearLayout(context).apply { orientation = VERTICAL }
        mediaColumn.addView(label("NOW PLAYING", 9f, 0xFFB4A7C8.toInt()))
        val controller = OverlayServiceInstance.controller(context)
        val track = controller?.metadata?.getString("android.media.metadata.TITLE") ?: "No active music session"
        val artist = controller?.metadata?.getString("android.media.metadata.ARTIST") ?: "Start music in any supported app"
        mediaTitleView = label(track.take(40), 14f, Color.WHITE, true)
        mediaArtistView = label(artist.take(48), 10f, 0xFFAAA4B8.toInt())
        mediaColumn.addView(mediaTitleView)
        mediaColumn.addView(mediaArtistView)
        mediaCard.addView(mediaColumn, LayoutParams(0, -2, 1f))
        panelEqualizer = EqualizerView(context).apply {
            isPlaying = controller?.playbackState?.state == PlaybackState.STATE_PLAYING && !AppPrefs.bool(context, "battery_saver", false)
        }
        mediaCard.addView(panelEqualizer, LayoutParams(dp(64), dp(34)))
        column.addView(mediaCard, matchWidth().apply { topMargin = dp(7) })

        val controls = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = android.view.Gravity.CENTER }
        controls.addView(actionButton("⏮") { OverlayServiceInstance.previous(context) }, equalButtonParams())
        playPauseButton = actionButton(if (controller?.playbackState?.state == PlaybackState.STATE_PLAYING) "Ⅱ" else "▶") {
            OverlayServiceInstance.playPause(context)
            postDelayed({ refreshHeaderOnly() }, 350)
        }
        controls.addView(playPauseButton, equalButtonParams())
        controls.addView(actionButton("⏭") { OverlayServiceInstance.next(context) }, equalButtonParams())
        column.addView(controls)
        column.addView(label("Swipe left / right on the dock to change tracks", 9f, 0xFF8D879A.toInt()).apply {
            gravity = android.view.Gravity.CENTER; setPadding(0, dp(3), 0, dp(4))
        })

        column.addView(sectionDivider())
        column.addView(label("QUICK-OPEN APPS", 9f, primary).apply { setPadding(dp(4), dp(8), 0, dp(4)) })
        column.addView(buildShortcutRow())
        column.addView(sectionDivider())
        val notices = AppPrefs.notifications(context)
        val noticeTitle = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        noticeTitle.addView(label("NOTIFICATIONS", 9f, primary), LayoutParams(0, -2, 1f))
        noticeTitle.addView(label("${notices.size} ACTIVE", 9f, 0xFFB2A8C1.toInt()))
        column.addView(noticeTitle)
        if (notices.isEmpty()) {
            column.addView(label("You're all caught up. New notifications will appear here.", 11f, 0xFF9690A4.toInt()).apply {
                setPadding(dp(4), dp(12), dp(4), dp(12))
            })
        } else {
            notices.forEach { notice -> column.addView(buildNoticeRow(notice), matchWidth()) }
        }
        column.addView(label("Hold the dock for smart actions  ·  Swipe up to dismiss the latest alert", 9f, 0xFF777184.toInt()).apply {
            setPadding(dp(4), dp(10), dp(4), dp(3))
        })
        return column
    }

    private fun buildQuickMenu(): View {
        val column = LinearLayout(context).apply { orientation = VERTICAL; setPadding(dp(4), dp(12), dp(4), dp(10)) }
        column.addView(label("SMART DOCK", 10f, primary))
        column.addView(label("Your shortcuts. Your controls. One gesture away.", 12f, Color.WHITE, true).apply {
            setPadding(0, dp(4), 0, dp(12))
        })
        val time = if (UsageTime.hasAccess(context)) UsageTime.format(UsageTime.todayMillis(context)) else "Usage Access not enabled"
        val screenCard = smallCard()
        screenCard.addView(label("TODAY'S SCREEN TIME", 9f, 0xFFB4A7C8.toInt()), LayoutParams(0, -2, 1f))
        screenCard.addView(label(time, 15f, Color.WHITE, true))
        column.addView(screenCard)
        column.addView(label("YOUR APPS", 9f, primary).apply { setPadding(dp(4), dp(16), 0, dp(6)) })
        column.addView(buildShortcutRow())
        column.addView(actionButton("OPEN ALL NOTIFICATIONS") { setExpanded(true, false) })
        column.addView(actionButton("ADD / MANAGE QUICK APPS") {
            context.startActivity(Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_SHORTCUTS, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        })
        column.addView(actionButton("OPEN PULSIX SETTINGS") {
            context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        })
        column.addView(actionButton("SLEEP / TURN OFF DOCK") { OverlayService.stop(context) })
        column.addView(label("Tip: customize the dock's size, position, glow and gesture behaviour in PULSIX settings.", 10f, 0xFF928B9F.toInt()).apply {
            setPadding(dp(4), dp(10), dp(4), 0)
        })
        return column
    }

    private fun buildShortcutRow(): View {
        val row = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        val packages = AppPrefs.shortcutPackages(context).take(6)
        if (packages.isEmpty()) {
            row.addView(label("No shortcuts yet — add apps in PULSIX settings.", 10f, 0xFF9690A4.toInt()))
        } else {
            packages.forEach { pkg ->
                val appName = try { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString() }
                    catch (_: Exception) { pkg.substringAfterLast('.') }
                val b = actionButton(appName.take(8)) { launchPackage(pkg) }
                row.addView(b, LayoutParams(0, dp(38), 1f).apply { setMargins(dp(2), 0, dp(2), 0) })
            }
        }
        return row
    }

    private fun buildNoticeRow(notice: AppPrefs.Notice): View {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(7), dp(5), dp(7))
            background = rounded(0xFF191723.toInt(), 0xFF302A3B.toInt(), 13)
        }
        val details = LinearLayout(context).apply { orientation = VERTICAL }
        details.addView(label(notice.title.take(42), 11f, Color.WHITE, true))
        if (notice.text.isNotBlank()) details.addView(label(notice.text.take(66), 9f, 0xFFAAA4B8.toInt()))
        row.addView(details, LayoutParams(0, -2, 1f))
        row.addView(actionButton("OPEN") { PulsixNotificationListener.open(notice.key) }, LayoutParams(dp(49), dp(32)))
        row.addView(actionButton("×") { PulsixNotificationListener.dismiss(notice.key) }, LayoutParams(dp(32), dp(32)))
        if (notice.canReply) {
            row.addView(actionButton("↩") {
                val intent = Intent(context, QuickReplyActivity::class.java)
                    .putExtra(QuickReplyActivity.EXTRA_KEY, notice.key)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }, LayoutParams(dp(34), dp(32)))
        }
        return row.apply {
            val lp = LayoutParams(-1, -2); lp.topMargin = dp(5); layoutParams = lp
        }
    }

    private fun launchPackage(pkg: String) {
        val launch = context.packageManager.getLaunchIntentForPackage(pkg) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(launch) } catch (_: Exception) { }
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false): TextView = TextView(context).apply {
        this.text = text; textSize = size; setTextColor(color); maxLines = 2
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun actionButton(text: String, action: () -> Unit): Button = Button(context).apply {
        this.text = text; textSize = 10f; isAllCaps = false; setTextColor(Color.WHITE)
        minHeight = dp(32); minimumHeight = dp(32); minWidth = dp(0)
        setPadding(dp(5), 0, dp(5), 0)
        background = rounded(0xFF292436.toInt(), 0xFF4A3E60.toInt(), 12)
        setOnClickListener { action() }
    }

    private fun smallCard() = LinearLayout(context).apply {
        orientation = HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL
        setPadding(dp(11), dp(9), dp(11), dp(9))
        background = rounded(0xFF1C1927.toInt(), 0xFF3B304C.toInt(), 15)
    }

    private fun sectionDivider() = View(context).apply {
        setBackgroundColor(0xFF383043.toInt())
        layoutParams = LayoutParams(-1, dp(1)).apply { topMargin = dp(10); bottomMargin = dp(6) }
    }

    private fun matchWidth() = LayoutParams(-1, -2)
    private fun equalButtonParams() = LayoutParams(dp(62), dp(38)).apply { setMargins(dp(4), dp(3), dp(4), dp(0)) }
    private fun rounded(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill); setCornerRadius(dp(radius).toFloat()); setStroke(dp(1), stroke)
    }
    private fun dp(value: Int) = (value * density).toInt()

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val intensity = AppPrefs.int(context, "glow_intensity", 78) / 100f
        val lowPower = AppPrefs.bool(context, "battery_saver", false)
        val pulse = when (effect.lowercase()) {
            "pulse" -> .52f + .48f * kotlin.math.sin(phase * Math.PI * 2).toFloat().let { (it + 1f) / 2f }
            "heartbeat" -> if (phase < .18f || (phase in .30f.. .45f)) .35f + (phase * 2.2f) else .68f
            "wave" -> .45f + .45f * kotlin.math.abs(kotlin.math.sin(phase * Math.PI * 2)).toFloat()
            else -> .9f
        }
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * density
            alpha = (if (lowPower) 90 else 190 * intensity * pulse).toInt().coerceIn(20, 220)
            setShadowLayer(dp(if (lowPower) 5 else (8 + 20 * intensity).toInt()).toFloat(), 0f, 0f, primary)
        }
        val opacity = AppPrefs.int(context, if (expanded) "expanded_opacity" else "dock_opacity", if (expanded) 94 else 95).coerceIn(0, 100)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((opacity * 255 / 100), 13, 12, 19); style = Paint.Style.FILL
        }
        val rect = RectF(dp(2).toFloat(), dp(2).toFloat(), w - dp(2), h - dp(2))
        val r = dp(if (expanded) 24 else AppPrefs.int(context, "roundness", 28)).toFloat().coerceAtMost(h / 2)
        val path = Path()
        when (shape.lowercase()) {
            "cut" -> {
                val c = dp(12).toFloat(); path.moveTo(rect.left + c, rect.top); path.lineTo(rect.right - c, rect.top)
                path.lineTo(rect.right, rect.top + c); path.lineTo(rect.right, rect.bottom - c)
                path.lineTo(rect.right - c, rect.bottom); path.lineTo(rect.left + c, rect.bottom)
                path.lineTo(rect.left, rect.bottom - c); path.lineTo(rect.left, rect.top + c); path.close()
            }
            "dragon" -> {
                val c = dp(15).toFloat(); val mid = h / 2f
                path.moveTo(rect.left, rect.top + c); path.lineTo(rect.left + c, rect.top)
                path.lineTo(rect.right - c, rect.top); path.lineTo(rect.right, rect.top + c)
                path.lineTo(rect.right - c / 2, mid); path.lineTo(rect.right, rect.bottom - c)
                path.lineTo(rect.right - c, rect.bottom); path.lineTo(rect.left + c, rect.bottom)
                path.lineTo(rect.left, rect.bottom - c); path.lineTo(rect.left + c / 2, mid); path.close()
            }
            "squircle" -> path.addRoundRect(rect, floatArrayOf(r, r, r, r, r, r, r, r), Path.Direction.CW)
            else -> path.addRoundRect(rect, r, r, Path.Direction.CW)
        }
        canvas.drawPath(path, fill)
        canvas.drawPath(path, glow)
        val colors = if (effect.equals("rainbow", true) || effect.equals("fire", true)) {
            intArrayOf(Color.CYAN, Color.MAGENTA, Color.BLUE, Color.RED, Color.YELLOW, Color.CYAN)
        } else intArrayOf(primary, accent)
        val shift = if (effect.equals("rainbow", true) || effect.equals("aurora", true) || effect.equals("fire", true)) phase * w else 0f
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 1.3f * density
            shader = LinearGradient(shift, 0f, w + shift, h, colors, null, Shader.TileMode.MIRROR)
            alpha = (235 * (if (lowPower) .42f else intensity.coerceAtLeast(.2f))).toInt()
        }
        canvas.drawPath(path, border)
        super.onDraw(canvas)
    }

    private fun startGlowAnimation() {
        glowAnimator?.cancel(); glowAnimator = null
        if (effect.equals("static", true) || AppPrefs.bool(context, "battery_saver", false)) return
        val speed = AppPrefs.int(context, "speed", 5).coerceIn(1, 10)
        glowAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = (2400L - speed * 160L).coerceAtLeast(650L)
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { phase = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        glowAnimator?.cancel(); glowAnimator = null
        super.onDetachedFromWindow()
    }

    private class EqualizerView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeWidth = 3f }
        private var phase = 0f
        private var animator: ValueAnimator? = null
        var isPlaying: Boolean = false
            set(value) { field = value; animateBars() }
        init { animateBars() }
        private fun animateBars() {
            if (isPlaying && animator == null) {
                animator = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 620; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
                    addUpdateListener { phase = it.animatedValue as Float; invalidate() }; start()
                }
            } else if (!isPlaying) { animator?.cancel(); animator = null; invalidate() }
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val colors = intArrayOf(0xFFB78AFF.toInt(), 0xFF69D8FF.toInt())
            paint.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), colors, null, Shader.TileMode.CLAMP)
            val count = 9; val gap = width.toFloat() / (count + 1)
            for (i in 0 until count) {
                val wave = if (isPlaying) kotlin.math.abs(kotlin.math.sin((phase * Math.PI * 2) + i * .83)).toFloat() else .18f + (i % 3) * .04f
                val barH = height * (.18f + .70f * wave)
                val x = gap * (i + 1)
                canvas.drawLine(x, (height - barH) / 2f, x, (height + barH) / 2f, paint)
            }
        }
        override fun onDetachedFromWindow() { animator?.cancel(); animator = null; super.onDetachedFromWindow() }
    }
}

/** Keeps media commands behind a tiny facade so the view never owns a service reference. */
private object OverlayServiceInstance {
    fun controller(context: Context) = try {
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as android.media.session.MediaSessionManager
        manager.getActiveSessions(ComponentName(context, PulsixNotificationListener::class.java)).firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: manager.getActiveSessions(ComponentName(context, PulsixNotificationListener::class.java)).firstOrNull()
    } catch (_: Exception) { null }
    fun playing(context: Context) = controller(context)?.playbackState?.state == PlaybackState.STATE_PLAYING
    fun previous(context: Context) { controller(context)?.transportControls?.skipToPrevious() }
    fun next(context: Context) { controller(context)?.transportControls?.skipToNext() }
    fun playPause(context: Context) {
        val media = controller(context) ?: return
        if (media.playbackState?.state == PlaybackState.STATE_PLAYING) media.transportControls.pause()
        else media.transportControls.play()
    }
}
