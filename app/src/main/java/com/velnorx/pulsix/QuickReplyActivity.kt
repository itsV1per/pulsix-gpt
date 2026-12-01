package com.velnorx.pulsix

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class QuickReplyActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val key = intent.getStringExtra(EXTRA_KEY).orEmpty()
        val base = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24.dp(), 24.dp(), 24.dp(), 24.dp())
            setBackgroundColor(Color.rgb(16, 15, 24))
        }
        base.addView(TextView(this).apply {
            text = "QUICK REPLY"; setTextColor(Color.rgb(183, 138, 255)); textSize = 12f
            letterSpacing = .14f
        })
        base.addView(TextView(this).apply {
            text = "Send a reply"; setTextColor(Color.WHITE); textSize = 23f
            setPadding(0, 8.dp(), 0, 18.dp())
        })
        val input = EditText(this).apply {
            hint = "Write your message…"; setTextColor(Color.WHITE); setHintTextColor(0xFF777383.toInt())
            setSingleLine(false); minLines = 2; maxLines = 5
            setPadding(14.dp(), 12.dp(), 14.dp(), 12.dp())
            setBackgroundColor(0xFF242232.toInt())
        }
        base.addView(input, LinearLayout.LayoutParams(-1, -2))
        val row = LinearLayout(this).apply { gravity = Gravity.END; setPadding(0, 18.dp(), 0, 0) }
        val cancel = Button(this).apply { text = "CANCEL"; setOnClickListener { finish() } }
        val send = Button(this).apply {
            text = "SEND"
            setOnClickListener {
                val body = input.text.toString().trim()
                if (body.isNotEmpty()) {
                    val sent = PulsixNotificationListener.reply(key, body)
                    Toast.makeText(this@QuickReplyActivity, if (sent) "Reply sent" else "This notification no longer accepts replies", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
        row.addView(cancel); row.addView(send)
        base.addView(row)
        setContentView(base)
        input.requestFocus()
        input.postDelayed({
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
        }, 220)
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    companion object { const val EXTRA_KEY = "notification_key" }
}
