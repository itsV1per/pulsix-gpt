package com.velnorx.pulsix

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var content: LinearLayout
    private val bg = Color.rgb(7, 7, 12)
    private val panel = Color.rgb(18, 17, 27)
    private val muted = Color.rgb(153, 148, 169)
    private val purple = Color.rgb(183, 138, 255)
    private var handledShortcutPickerIntent = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildScreen()
        askNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) buildScreen()
        if (!handledShortcutPickerIntent && intent.getBooleanExtra(EXTRA_OPEN_SHORTCUTS, false)) {
            handledShortcutPickerIntent = true
            showAppPicker()
        }
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg); clipToPadding = false }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(36))
        }
        scroll.addView(content)
        setContentView(scroll)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(14), dp(20), dp(14), dp(22))
            background = rounded(0xFF14101F.toInt(), 0xFF7C49BD.toInt(), 24)
        }
        val mark = ImageView(this).apply {
            setImageResource(R.drawable.ic_velnorx_mark)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(11), dp(8), dp(11), dp(8))
            background = rounded(0xFF26203B.toInt(), purple, 22)
            elevation = dp(12).toFloat()
        }
        hero.addView(mark, LinearLayout.LayoutParams(dp(76), dp(76)))
        hero.addView(TextView(this).apply {
            text = "PULSIX"; textSize = 31f; letterSpacing = .22f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD); setTextColor(Color.WHITE)
            setPadding(0, dp(10), 0, 0)
        })
        hero.addView(TextView(this).apply {
            text = "DYNAMIC ISLAND  •  BY VELNORX"; textSize = 10f; letterSpacing = .20f
            setTextColor(0xFFD4BFFF.toInt()); setPadding(0, dp(4), 0, 0)
        })
        hero.addView(TextView(this).apply {
            text = "More than a dock. Make your phone yours."; textSize = 13f
            setTextColor(0xFFB9B3C8.toInt()); setPadding(0, dp(12), 0, 0)
        })
        content.addView(hero, matchWidth())
        content.addView(space(16))

        val launch = makeButton("✦   LAUNCH PULSIX DOCK", primary = true) { launchDock() }
        content.addView(launch, matchWidth())
        content.addView(TextView(this).apply {
            text = "Grant the permissions below once, then launch the dock. Your settings stay on this device."
            textSize = 12f; setTextColor(muted); setPadding(dp(4), dp(9), dp(4), dp(4))
        })

        section("PERMISSIONS & STATUS", "PULSIX only uses these permissions for the features you enable.")
        val permissionCard = card()
        permissionCard.addView(makeButton("Display over other apps  ·  ${if (Settings.canDrawOverlays(this)) "GRANTED" else "SET UP"}") {
            if (!Settings.canDrawOverlays(this)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            else toast("Overlay permission is ready")
        })
        permissionCard.addView(makeButton("Notification access  ·  ${if (PulsixNotificationListener.hasAccess(this)) "GRANTED" else "SET UP"}") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        })
        permissionCard.addView(makeButton("Screen-time access  ·  ${if (UsageTime.hasAccess(this)) "GRANTED" else "SET UP"}") {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        })
        permissionCard.addView(TextView(this).apply {
            text = "Notification access lets the dock display, open, dismiss, and reply to notifications when their apps provide a reply action. Usage access is only used to calculate today's screen-time total."
            textSize = 11f; setTextColor(muted); setPadding(dp(12), dp(8), dp(12), dp(10))
        })
        content.addView(permissionCard, matchWidth())

        section("YOUR PULSIX IDENTITY", "Choose how the dock looks and feels.")
        val identityCard = card()
        addChoice(identityCard, "THEME", listOf("Violet", "Cyberpunk", "Sakura", "Ocean", "Emerald", "Sunset", "Anime", "Mono"), "theme", "Violet")
        addChoice(identityCard, "GLOW METHOD", listOf("Pulse", "Rainbow", "Heartbeat", "Aurora", "Wave", "Static", "Fire"), "effect", "Pulse")
        addChoice(identityCard, "DOCK SHAPE", listOf("Pill", "Squircle", "Cut", "Dragon"), "shape", "Pill")
        addChoice(identityCard, "ANCHOR EDGE", listOf("Top", "Left", "Right", "Bottom"), "edge", "Top")
        content.addView(identityCard, matchWidth())

        section("GLOW LAB", "Set two glow colors and the animation intensity.")
        val glowCard = card()
        addColorRow(glowCard)
        addSlider(glowCard, "Glow intensity", "glow_intensity", 0, 100, 78, "%")
        addSlider(glowCard, "Animation speed", "speed", 1, 10, 5, "×")
        addSlider(glowCard, "Dock roundness", "roundness", 8, 48, 28, "dp")
        content.addView(glowCard, matchWidth())

        section("PRECISION POSITIONING", "Pull the dock inward to align it around your camera cutout.")
        val positionCard = card()
        addSlider(positionCard, "Dock width", "dock_width", 130, 300, 190, "dp")
        addSlider(positionCard, "Dock height", "dock_height", 36, 76, 48, "dp")
        addSlider(positionCard, "Horizontal offset", "offset_x", -160, 160, 0, "dp")
        addSlider(positionCard, "Vertical offset", "offset_y", 0, 180, 18, "dp")
        addSlider(positionCard, "Dock background opacity", "dock_opacity", 15, 100, 95, "%")
        content.addView(positionCard, matchWidth())

        section("EXPANDED DOCK", "Give your live panel room for music, notifications and shortcuts.")
        val expandedCard = card()
        addSlider(expandedCard, "Expanded width", "expanded_width", 250, 380, 340, "dp")
        addSlider(expandedCard, "Expanded height", "expanded_height", 220, 560, 410, "dp")
        addSlider(expandedCard, "Expanded vertical offset", "expanded_offset", 0, 240, 18, "dp")
        addSlider(expandedCard, "Expanded background opacity", "expanded_opacity", 15, 100, 94, "%")
        content.addView(expandedCard, matchWidth())

        section("SMART DOCK CONTROLS", "Gestures, personal shortcuts and lock-screen behaviour.")
        val smartCard = card()
        addSwitch(smartCard, "Swipe left / right to change music", "gesture_music", true)
        addSwitch(smartCard, "Swipe up to dismiss latest notification", "gesture_dismiss", true)
        addSwitch(smartCard, "Show notification counter", "show_counter", true)
        addSwitch(smartCard, "Show screen time in expanded dock", "show_screen_time", true)
        addSwitch(smartCard, "Lock-screen dock (best effort)", "lock_screen", false)
        addSwitch(smartCard, "Start dock after device reboot", "auto_start", false)
        addSwitch(smartCard, "Battery saver mode (reduced glow animation)", "battery_saver", false)
        smartCard.addView(makeButton("＋   MANAGE QUICK-OPEN APPS") { showAppPicker() })
        smartCard.addView(makeButton("◌   SLEEP / TURN OFF THE DOCK") { OverlayService.stop(this); toast("PULSIX dock stopped") })
        content.addView(smartCard, matchWidth())

        section("A NOTE FROM VELNORX", "Built to feel personal, not like a copy of another phone's island.")
        content.addView(TextView(this).apply {
            text = "PULSIX 1.0.0  •  Android 8.0+\nDesigned by VELNORX Studio\n\nYour notification content stays on-device. PULSIX does not upload messages, app usage, or notification text."
            textSize = 12f; setTextColor(muted); setPadding(dp(5), dp(3), dp(5), dp(10))
        })
    }

    private fun refreshPermissionLine() {
        // Rebuild button labels after returning from Android settings.
        // The page stays intentionally static otherwise so sliders don't reset.
        content.invalidate()
    }

    private fun section(title: String, subtitle: String) {
        content.addView(TextView(this).apply {
            text = title; textSize = 11f; letterSpacing = .15f; setTextColor(purple)
            typeface = Typeface.DEFAULT_BOLD; setPadding(dp(3), dp(22), dp(3), dp(5))
        })
        content.addView(TextView(this).apply {
            text = subtitle; textSize = 12f; setTextColor(muted)
            setPadding(dp(3), 0, dp(3), dp(10))
        })
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(8), dp(12), dp(10))
        background = rounded(panel, 0xFF302A41.toInt(), 20)
    }

    private fun makeButton(label: String, primary: Boolean = false, onClick: () -> Unit): Button = Button(this).apply {
        text = label; isAllCaps = false; textSize = if (primary) 15f else 13f
        setTextColor(Color.WHITE)
        background = rounded(if (primary) 0xFF6D43AB.toInt() else 0xFF272334.toInt(), if (primary) 0xFFB78AFF.toInt() else 0xFF3D3552.toInt(), 16)
        minimumHeight = dp(if (primary) 58 else 48)
        setPadding(dp(14), dp(8), dp(14), dp(8))
        setOnClickListener { onClick() }
        val lp = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(5), 0, dp(5)) }
        layoutParams = lp
    }

    private fun addChoice(parent: LinearLayout, label: String, values: List<String>, key: String, defaultValue: String) {
        parent.addView(TextView(this).apply {
            text = label; textSize = 10f; letterSpacing = .14f; setTextColor(muted)
            typeface = Typeface.DEFAULT_BOLD; setPadding(dp(4), dp(11), 0, dp(6))
        })
        val wrap = android.widget.HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        values.forEach { value ->
            val selected = AppPrefs.string(this, key, defaultValue).equals(value, true)
            val b = Button(this).apply {
                text = value; textSize = 11f; isAllCaps = false; setTextColor(if (selected) Color.WHITE else 0xFFB7B1C6.toInt())
                background = rounded(if (selected) 0xFF68439B.toInt() else 0xFF242130.toInt(), if (selected) purple else 0xFF383246.toInt(), 20)
                minHeight = dp(40); minimumHeight = dp(40); setPadding(dp(13), 0, dp(13), 0)
                setOnClickListener {
                    AppPrefs.putString(this@MainActivity, key, value)
                    if (key == "theme") {
                        val palette = when (value.lowercase()) {
                            "cyberpunk" -> 0xFFFF4FD8.toInt() to 0xFF54E7FF.toInt()
                            "sakura" -> 0xFFFF8EB8.toInt() to 0xFFFFD6E7.toInt()
                            "ocean" -> 0xFF39C8FF.toInt() to 0xFF7E8CFF.toInt()
                            "emerald" -> 0xFF39E6A5.toInt() to 0xFF9BFFCF.toInt()
                            "sunset" -> 0xFFFF784F.toInt() to 0xFFFFD166.toInt()
                            "anime" -> 0xFFB78AFF.toInt() to 0xFFFF64E8.toInt()
                            "mono" -> 0xFFE8E8F0.toInt() to 0xFF858597.toInt()
                            else -> 0xFFB78AFF.toInt() to 0xFF66D9FF.toInt()
                        }
                        AppPrefs.putInt(this@MainActivity, "glow_primary", palette.first)
                        AppPrefs.putInt(this@MainActivity, "glow_accent", palette.second)
                    }
                    OverlayService.refreshOverlay(); buildScreen()
                }
            }
            row.addView(b, LinearLayout.LayoutParams(-2, dp(42)).apply { setMargins(dp(3), 0, dp(5), 0) })
        }
        wrap.addView(row); parent.addView(wrap)
    }

    private fun addColorRow(parent: LinearLayout) {
        parent.addView(TextView(this).apply { text = "GLOW PALETTE"; textSize = 10f; setTextColor(muted); setPadding(dp(4), dp(10), 0, dp(6)) })
        val presets = listOf(
            "Violet" to (0xFFB78AFF.toInt() to 0xFF66D9FF.toInt()),
            "Nebula" to (0xFFFF55D7.toInt() to 0xFF7B61FF.toInt()),
            "Flame" to (0xFFFF6B4A.toInt() to 0xFFFFD166.toInt()),
            "Mint" to (0xFF42E8B4.toInt() to 0xFF62A8FF.toInt()),
            "Ice" to (0xFF73E8FF.toInt() to 0xFFE2FCFF.toInt()),
            "Rose" to (0xFFFF5F9E.toInt() to 0xFFFFB4D2.toInt())
        )
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        presets.forEach { (name, colors) ->
            val b = Button(this).apply {
                text = "●  $name"; isAllCaps = false; textSize = 10f; setTextColor(Color.WHITE)
                background = rounded(colors.first, colors.second, 18)
                setOnClickListener {
                    AppPrefs.putInt(this@MainActivity, "glow_primary", colors.first)
                    AppPrefs.putInt(this@MainActivity, "glow_accent", colors.second)
                    OverlayService.refreshOverlay()
                    toast("$name glow selected")
                }
            }
            row.addView(b, LinearLayout.LayoutParams(-2, dp(40)).apply { setMargins(dp(3), 0, dp(5), 0) })
        }
        parent.addView(android.widget.HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(row) })
        val customRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        customRow.addView(makeButton("CUSTOM GLOW COLOR 1") { promptCustomColor("Primary glow color", "glow_primary") }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(5) })
        customRow.addView(makeButton("CUSTOM GLOW COLOR 2") { promptCustomColor("Accent glow color", "glow_accent") }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(5) })
        parent.addView(customRow)
    }

    private fun promptCustomColor(title: String, key: String) {
        val current = if (key == "glow_primary") AppPrefs.primaryColor(this) else AppPrefs.accentColor(this)
        val hex = String.format("#%06X", 0xFFFFFF and current)
        val input = android.widget.EditText(this).apply {
            setSingleLine(true); setText(hex); hint = "#B78AFF"
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setTextColor(Color.WHITE); setHintTextColor(muted)
        }
        AlertDialog.Builder(this).setTitle(title).setMessage("Enter a hex color such as #B78AFF").setView(input)
            .setPositiveButton("APPLY") { _, _ ->
                try {
                    val color = Color.parseColor(input.text.toString().trim())
                    AppPrefs.putInt(this, key, color)
                    OverlayService.refreshOverlay(); toast("Glow color updated")
                } catch (_: Exception) { toast("Use a valid hex color like #B78AFF") }
            }.setNegativeButton("CANCEL", null).show()
    }

    private fun addSlider(parent: LinearLayout, label: String, key: String, min: Int, max: Int, default: Int, unit: String) {
        val current = AppPrefs.int(this, key, default).coerceIn(min, max)
        val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(3), dp(8), dp(3), dp(4)) }
        val titleRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val title = TextView(this).apply { text = label; textSize = 12f; setTextColor(Color.WHITE) }
        val value = TextView(this).apply { text = "$current$unit"; textSize = 11f; setTextColor(purple); gravity = Gravity.END }
        titleRow.addView(title, LinearLayout.LayoutParams(0, -2, 1f)); titleRow.addView(value)
        val seek = SeekBar(this).apply {
            this.max = max - min; progress = current - min
            progressTintList = android.content.res.ColorStateList.valueOf(purple)
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val v = progress + min; value.text = "$v$unit"
                    if (fromUser) { AppPrefs.putInt(this@MainActivity, key, v); OverlayService.refreshOverlay() }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        row.addView(titleRow); row.addView(seek)
        parent.addView(row)
    }

    private fun addSwitch(parent: LinearLayout, label: String, key: String, default: Boolean) {
        val sw = Switch(this).apply {
            text = label; textSize = 12f; setTextColor(Color.WHITE); isChecked = AppPrefs.bool(this@MainActivity, key, default)
            setPadding(dp(4), dp(8), dp(4), dp(8))
            setOnCheckedChangeListener { _, checked ->
                AppPrefs.putBool(this@MainActivity, key, checked)
                OverlayService.refreshOverlay()
            }
        }
        parent.addView(sw, LinearLayout.LayoutParams(-1, -2))
    }

    private fun showAppPicker() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == packageName) null else pkg to ri.loadLabel(packageManager).toString()
            }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
        if (apps.isEmpty()) { toast("No launchable apps found"); return }
        val selected = AppPrefs.shortcutPackages(this).toMutableSet()
        val labels = apps.map { it.second }.toTypedArray()
        val checked = BooleanArray(apps.size) { selected.contains(apps[it].first) }
        AlertDialog.Builder(this)
            .setTitle("PULSIX quick-open apps")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                if (isChecked) selected.add(apps[which].first) else selected.remove(apps[which].first)
            }
            .setPositiveButton("SAVE") { _, _ ->
                AppPrefs.setShortcutPackages(this, selected)
                OverlayService.refreshOverlay()
                toast("${selected.size} shortcut(s) saved")
            }
            .setNegativeButton("CANCEL", null).show()
    }

    private fun launchDock() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            toast("Allow PULSIX to display over other apps, then tap Launch again")
            return
        }
        try {
            OverlayService.start(this)
            toast("PULSIX dock is live")
        } catch (e: Exception) { toast("Could not start dock: ${e.message ?: "system restriction"}") }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 90)
        }
    }

    private fun rounded(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill); setCornerRadius(dp(radius).toFloat()); setStroke(dp(1), stroke)
    }
    private fun matchWidth() = LinearLayout.LayoutParams(-1, -2)
    private fun space(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    companion object { const val EXTRA_OPEN_SHORTCUTS = "open_shortcut_picker" }
}
