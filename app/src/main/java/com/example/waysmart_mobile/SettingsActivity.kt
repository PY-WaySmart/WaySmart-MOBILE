package com.example.waysmart_mobile

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        findViewById<TextView>(R.id.btnSettingsBack).setOnClickListener { finish() }
        val prefs = getSharedPreferences("waysmart_settings", MODE_PRIVATE)
        val notifications = findViewById<SwitchMaterial>(R.id.switchNotifications)
        notifications.isChecked = prefs.getBoolean("notifications_enabled", true)
        notifications.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("notifications_enabled", checked).apply()
        }

        val localMode = resources.getBoolean(R.bool.local_registration_mode)
        findViewById<TextView>(R.id.tvSettingsMode).setText(
            if (localMode) R.string.settings_mode_local else R.string.settings_mode_connected
        )
        BottomNavigation.setup(this, "settings")
    }
}
