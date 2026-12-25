package com.example.claudebubble

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri

class MainActivity : AppCompatActivity() {

    companion object {
        const val PREFS = "bubble_prefs"
        const val KEY_SIZE_DP = "size_dp"
        const val DEFAULT_SIZE_DP = 60
        const val MIN_SIZE_DP = 36
        const val MAX_SIZE_DP = 136
        const val ACTION_RESIZE = "com.example.claudebubble.RESIZE"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val status = findViewById<TextView>(R.id.statusText)
        val button = findViewById<Button>(R.id.toggleButton)
        val sizeLabel = findViewById<TextView>(R.id.sizeLabel)
        val seekBar = findViewById<SeekBar>(R.id.sizeSeekBar)

        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)

        // --- Ползунок размера ---
        val range = MAX_SIZE_DP - MIN_SIZE_DP
        val currentSize = prefs.getInt(KEY_SIZE_DP, DEFAULT_SIZE_DP)
        seekBar.progress = ((currentSize - MIN_SIZE_DP) * 100) / range
        sizeLabel.text = "Размер клодика: $currentSize dp"

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val sizeDp = MIN_SIZE_DP + (progress * range) / 100
                prefs.edit().putInt(KEY_SIZE_DP, sizeDp).apply()
                sizeLabel.text = "Размер клодика: $sizeDp dp"
                // Сообщаем сервису, чтобы поменял размер на лету
                startService(Intent(this@MainActivity, BubbleService::class.java).apply {
                    action = ACTION_RESIZE
                })
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        fun refresh() {
            if (Settings.canDrawOverlays(this)) {
                status.text = "Разрешение есть ✓\nПузырёк активен — тяни его куда хочешь, тап = Claude"
                button.text = "Выключить пузырёк"
                startService(Intent(this, BubbleService::class.java))
            } else {
                status.text = "Нужно разрешение «Поверх других окон»"
                button.text = "Дать разрешение"
            }
        }

        button.setOnClickListener {
            if (Settings.canDrawOverlays(this)) {
                stopService(Intent(this, BubbleService::class.java))
                status.text = "Пузырёк выключен"
                button.text = "Включить пузырёк"
                button.setOnClickListener {
                    startService(Intent(this, BubbleService::class.java))
                    refresh()
                }
            } else {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        "package:$packageName".toUri()
                    )
                )
            }
        }

        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (Settings.canDrawOverlays(this)) {
            startService(Intent(this, BubbleService::class.java))
        }
    }
}
