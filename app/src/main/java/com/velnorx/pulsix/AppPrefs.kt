package com.velnorx.pulsix

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Small, dependency-free preference and notification store. */
object AppPrefs {
    private const val FILE = "pulsix_settings"
    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    data class Notice(
        val key: String,
        val title: String,
        val text: String,
        val packageName: String,
        val postedAt: Long,
        val canReply: Boolean
    )

    fun string(context: Context, key: String, fallback: String): String =
        prefs(context).getString(key, fallback) ?: fallback
    fun int(context: Context, key: String, fallback: Int): Int = prefs(context).getInt(key, fallback)
    fun bool(context: Context, key: String, fallback: Boolean = false): Boolean =
        prefs(context).getBoolean(key, fallback)
    fun putString(context: Context, key: String, value: String) = prefs(context).edit().putString(key, value).apply()
    fun putInt(context: Context, key: String, value: Int) = prefs(context).edit().putInt(key, value).apply()
    fun putBool(context: Context, key: String, value: Boolean) = prefs(context).edit().putBoolean(key, value).apply()

    fun primaryColor(context: Context) = int(context, "glow_primary", 0xFFB78AFF.toInt())
    fun accentColor(context: Context) = int(context, "glow_accent", 0xFF66D9FF.toInt())
    fun notifications(context: Context): List<Notice> {
        val json = prefs(context).getString("notice_store", "[]") ?: "[]"
        return try {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    add(Notice(
                        key = o.optString("key"),
                        title = o.optString("title", "Notification"),
                        text = o.optString("text"),
                        packageName = o.optString("package"),
                        postedAt = o.optLong("time"),
                        canReply = o.optBoolean("reply")
                    ))
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    @Synchronized
    fun upsertNotice(context: Context, notice: Notice) {
        val current = notifications(context).filterNot { it.key == notice.key }.toMutableList()
        current.add(0, notice)
        saveNotices(context, current.take(30))
    }

    @Synchronized
    fun removeNotice(context: Context, key: String) {
        saveNotices(context, notifications(context).filterNot { it.key == key })
    }

    @Synchronized
    fun replaceNotices(context: Context, notices: List<Notice>) {
        saveNotices(context, notices.distinctBy { it.key }.take(30))
    }

    private fun saveNotices(context: Context, notices: List<Notice>) {
        val array = JSONArray()
        notices.forEach { n ->
            array.put(JSONObject().apply {
                put("key", n.key); put("title", n.title); put("text", n.text)
                put("package", n.packageName); put("time", n.postedAt); put("reply", n.canReply)
            })
        }
        prefs(context).edit().putString("notice_store", array.toString()).apply()
    }

    fun shortcutPackages(context: Context): Set<String> =
        prefs(context).getStringSet("shortcut_packages", emptySet())?.toSet() ?: emptySet()
    fun setShortcutPackages(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet("shortcut_packages", packages.toSet()).apply()
    }
}
