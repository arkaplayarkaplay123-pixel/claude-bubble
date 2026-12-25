package com.example.claudebubble

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val status = findViewById<TextView>(R.id.statusText)
        val button = findViewById<Button>(R.id.toggleButton)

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
