package com.example.autoclicker

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        val infoText = TextView(this).apply {
            text = "Пошаговый запуск автокликера:"
            textSize = 18f
            setPadding(0, 0, 0, 24)
        }

        val btnOverlay = Button(this).apply {
            text = "1. Разрешить поверх окон"
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        val btnAccessibility = Button(this).apply {
            text = "2. Включить в Спец. возможностях"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnToggleOverlay = Button(this).apply {
            text = "3. Запустить / Убрать панель и шарик"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Сначала выдайте разрешение поверх окон!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val service = AutoClickService.instance
                if (service == null) {
                    Toast.makeText(this@MainActivity, "Сначала включите службу в Спец. возможностях!", Toast.LENGTH_SHORT).show()
                } else {
                    service.toggleOverlays()
                }
            }
        }

        layout.addView(infoText)
        layout.addView(btnOverlay)
        layout.addView(btnAccessibility)
        layout.addView(btnToggleOverlay)

        setContentView(layout)
    }
}
