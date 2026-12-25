package com.example.claudebubble

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.net.Uri
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.min

class BubbleService : Service() {

    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private lateinit var params: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == MainActivity.ACTION_RESIZE) applySize()
        return START_STICKY
    }

    private fun sizePx(): Int {
        val dp = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
            .getInt(MainActivity.KEY_SIZE_DP, MainActivity.DEFAULT_SIZE_DP)
        return (dp * resources.displayMetrics.density).toInt()
    }

    private fun applySize() {
        val v = bubble ?: return
        val size = sizePx()
        params.width = size
        params.height = size
        wm.updateViewLayout(v, params)
    }

    override fun onCreate() {
        super.onCreate()
        startForeground(1, buildNotification())
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun buildNotification(): Notification {
        val channelId = "bubble"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Claude Bubble", NotificationManager.IMPORTANCE_MIN)
        )
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, channelId)
            .setContentTitle("Claude Bubble активен")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pi)
            .build()
    }

    @SuppressLint("ClickableViewAccessibility", "InflateParams")
    private fun showBubble() {
        bubble = LayoutInflater.from(this).inflate(R.layout.bubble, null)

        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val size = sizePx()
        params = WindowManager.LayoutParams(
            size,
            size,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 400
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        bubble!!.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (abs(dx) > 12 || abs(dy) > 12) moved = true
                    if (moved) {
                        params.x = startX + dx.toInt()
                        params.y = startY + dy.toInt()
                        wm.updateViewLayout(v, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) snapToEdge(v) else openClaude()
                    true
                }
                else -> false
            }
        }

        wm.addView(bubble, params)
    }

    private fun snapToEdge(v: View) {
        val display = wm.currentWindowMetrics.bounds
        val screenW = display.width()
        val half = screenW / 2
        val targetX = if (params.x + v.width / 2 < half) 0 else screenW - v.width
        params.x = targetX
        params.y = params.y.coerceIn(0, display.height() - v.height)
        wm.updateViewLayout(v, params)
    }

    private fun openClaude() {
        // Сначала пробуем приложение Claude, иначе — сайт в браузере
        val claudeApp = packageManager.getLaunchIntentForPackage("com.anthropic.claude")
        val intent = claudeApp ?: Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://claude.ai")
        )
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(intent)
        } catch (e: Exception) {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://claude.ai"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    override fun onDestroy() {
        bubble?.let { wm.removeView(it) }
        bubble = null
        super.onDestroy()
    }
}
