package com.velnorx.pulsix

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!AppPrefs.bool(context, "auto_start", false) || !Settings.canDrawOverlays(context)) return
        try { OverlayService.start(context) } catch (_: Exception) { /* Some Android/OEM builds block FGS starts after boot. */ }
    }
}
