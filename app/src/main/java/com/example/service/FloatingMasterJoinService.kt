package com.example.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.Toast
import com.example.automation.AutoCallAccessibilityService
import kotlin.math.abs

/**
 * System-wide draggable floating crimson pill ("JOIN ALL CALLS") that triggers
 * batch call joining across all checked clone instances via WindowManager.
 */
class FloatingMasterJoinService : Service() {

    private var windowManager: WindowManager? = null
    private var floatingBtn: Button? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val btn = Button(this).apply {
            text = "JOIN ALL CALLS"
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E53935"))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(2), Color.parseColor("#FFD54F"))
            }
            elevation = dp(10).toFloat()
        }

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(24)
            y = dp(220)
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        btn.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    runCatching { windowManager?.updateViewLayout(btn, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (abs(event.rawX - initialTouchX) < 12 && abs(event.rawY - initialTouchY) < 12) {
                        val count = AutoCallAccessibilityService.triggerMasterJoinAudioCallAllSelected()
                        val msg = if (count > 0) "Joining audio call on $count selected clone(s)!"
                        else "Select clones in Automation Sidebar first"
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                    true
                }
                else -> false
            }
        }

        floatingBtn = btn
        runCatching { windowManager?.addView(btn, params) }
    }

    override fun onDestroy() {
        floatingBtn?.let { runCatching { windowManager?.removeView(it) } }
        floatingBtn = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        fun start(context: Context) {
            context.startService(Intent(context, FloatingMasterJoinService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingMasterJoinService::class.java))
        }
    }
}
