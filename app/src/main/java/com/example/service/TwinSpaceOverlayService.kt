package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.TwinSpaceApp
import com.example.data.model.BoosterSettings
import kotlin.math.abs

/**
 * Real system-wide Foreground Service drawing the draggable Floating Booster Icon
 * and expandable Booster Control Bar over all apps via WindowManager (TYPE_APPLICATION_OVERLAY).
 */
class TwinSpaceOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var bubbleView: View? = null
    private var panelView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var isExpanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                removeOverlays()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                startAsForeground()
                if (Settings.canDrawOverlays(this)) {
                    showBubbleOverlay()
                }
            }
        }
        return START_STICKY
    }

    private fun startAsForeground() {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.booster_service_title))
            .setContentText(getString(R.string.booster_service_text))
            .setContentIntent(pi)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                0
            }
            runCatching {
                startForeground(NOTIFICATION_ID, notification, type)
            }.onFailure {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showBubbleOverlay() {
        if (bubbleView != null || !Settings.canDrawOverlays(this)) return

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val sizePx = dp(56)
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(260)
        }
        bubbleParams = params

        val bubble = TextView(this).apply {
            text = "DSP"
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E60F1622"))
                setStroke(dp(2), Color.parseColor("#00E5FF"))
            }
            elevation = dp(10).toFloat()
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        bubble.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager?.updateViewLayout(bubble, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) toggleExpandedPanel()
                    true
                }
                else -> false
            }
        }

        bubbleView = bubble
        runCatching { windowManager?.addView(bubble, params) }
    }

    private fun toggleExpandedPanel() {
        if (isExpanded) {
            removePanelOverlay()
            isExpanded = false
            return
        }
        showExpandedPanel()
        isExpanded = true
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showExpandedPanel() {
        if (panelView != null || !Settings.canDrawOverlays(this)) return

        val app = application as? TwinSpaceApp ?: return
        val store = app.container.boosterStore
        val engine = app.container.audioBoosterEngine
        val settings = store.settings.value

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            dp(290),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }
        panelParams = params

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#F211161F"))
                setStroke(dp(1), Color.parseColor("#00E5FF"))
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "TwinSpace Mic Booster"
            setTextColor(Color.parseColor("#EEF3FA"))
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val minimizeBtn = TextView(this).apply {
            text = "—"
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 16f
            gravity = Gravity.CENTER
            minimumWidth = dp(40)
            minimumHeight = dp(36)
            setOnClickListener {
                removePanelOverlay()
                isExpanded = false
            }
        }
        header.addView(title)
        header.addView(minimizeBtn)
        root.addView(header)

        fun addSlider(label: String, max: Int, initial: Int, onUpdate: (Int) -> Unit) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(6), 0, 0)
            }
            val labelView = TextView(this).apply {
                text = label
                setTextColor(Color.parseColor("#9BA8BC"))
                textSize = 11f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val valueView = TextView(this).apply {
                text = "%,d".format(initial)
                setTextColor(Color.parseColor("#00E5FF"))
                textSize = 11f
                typeface = Typeface.MONOSPACE
            }
            row.addView(labelView)
            row.addView(valueView)
            root.addView(row)

            val seek = SeekBar(this).apply {
                this.max = max
                progress = initial
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) {
                            valueView.text = "%,d".format(p)
                            onUpdate(p)
                            engine.applySettings(store.settings.value)
                        }
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            }
            root.addView(seek)
        }

        addSlider("Mic Gain", BoosterSettings.MAX_EFFECT_SCALE, settings.micGain) { v ->
            store.update { it.copy(micGain = v) }
        }
        addSlider("Echo Effect", BoosterSettings.MAX_EFFECT_SCALE, settings.echoEffect) { v ->
            store.update { it.copy(echoEffect = v) }
        }
        addSlider("Beat Enhance", BoosterSettings.MAX_EFFECT_SCALE, settings.beatEnhancement) { v ->
            store.update { it.copy(beatEnhancement = v) }
        }
        addSlider("Bass Boost", BoosterSettings.MAX_EFFECT_SCALE, settings.bassBoost) { v ->
            store.update { it.copy(bassBoost = v) }
        }
        addSlider("Master Volume", BoosterSettings.MAX_MASTER_SCALE, settings.masterVolume) { v ->
            store.update { it.copy(masterVolume = v) }
        }

        @SuppressLint("UseSwitchCompatOrMaterialCode")
        val crystalSwitch = Switch(this).apply {
            text = "Crystal Clear (NS+AEC)"
            setTextColor(Color.parseColor("#EEF3FA"))
            textSize = 11f
            isChecked = settings.crystalClearEnabled
            setOnCheckedChangeListener { _, checked ->
                store.update { it.copy(crystalClearEnabled = checked) }
                engine.applySettings(store.settings.value)
            }
        }
        root.addView(crystalSwitch)

        @SuppressLint("UseSwitchCompatOrMaterialCode")
        val hookSwitch = Switch(this).apply {
            text = "Hook Audio Input"
            setTextColor(Color.parseColor("#00E676"))
            textSize = 11f
            isChecked = settings.hookAudioInputEnabled
            setOnCheckedChangeListener { _, checked ->
                store.update { it.copy(hookAudioInputEnabled = checked) }
                engine.applySettings(store.settings.value)
            }
        }
        root.addView(hookSwitch)

        panelView = root
        runCatching { windowManager?.addView(root, params) }
    }

    private fun removePanelOverlay() {
        panelView?.let { runCatching { windowManager?.removeView(it) } }
        panelView = null
    }

    private fun removeOverlays() {
        removePanelOverlay()
        bubbleView?.let { runCatching { windowManager?.removeView(it) } }
        bubbleView = null
        isExpanded = false
    }

    override fun onDestroy() {
        removeOverlays()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.booster_service_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.booster_service_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val CHANNEL_ID = "twinspace_overlay_channel"
        const val NOTIFICATION_ID = 4102
        const val ACTION_START = "com.aistudio.twinspace.ACTION_START_OVERLAY"
        const val ACTION_STOP = "com.aistudio.twinspace.ACTION_STOP_OVERLAY"

        fun start(context: Context) {
            val intent = Intent(context, TwinSpaceOverlayService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, TwinSpaceOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
