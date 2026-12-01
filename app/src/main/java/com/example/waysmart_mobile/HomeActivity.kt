package com.example.waysmart_mobile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeActivity : AppCompatActivity() {

    companion object {
        private const val HOME_PREFERENCES = "waysmart_home_preferences"
        private const val KEY_AVAILABLE = "driver_available"
    }

    private lateinit var availabilityButton: Button
    private lateinit var availabilityStatus: TextView
    private val homePreferences by lazy {
        getSharedPreferences(HOME_PREFERENCES, MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        findViewById<View>(R.id.cardSolicitudes).setOnClickListener {
            startActivity(Intent(this, ServicesActivity::class.java))
        }

        findViewById<View>(R.id.cardVehiculo).setOnClickListener {
            startActivity(Intent(this, VehicleActivity::class.java))
        }

        findViewById<View>(R.id.cardPerfil).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        findViewById<View>(R.id.tvAvatar).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        findViewById<View>(R.id.btnHomeLogout).setOnClickListener {
            confirmLogout()
        }

        availabilityButton = findViewById(R.id.btnAvailability)
        availabilityStatus = findViewById(R.id.tvAvailabilityStatus)
        val isLocalMode = resources.getBoolean(R.bool.local_registration_mode)
        findViewById<View>(R.id.cardAvailability).visibility =
            if (isLocalMode) View.VISIBLE else View.GONE
        findViewById<View>(R.id.tvLocalModeNote).visibility =
            if (isLocalMode) View.VISIBLE else View.GONE
        updateAvailabilityUi()
        availabilityButton.setOnClickListener {
            val isAvailable = !homePreferences.getBoolean(KEY_AVAILABLE, false)
            homePreferences.edit().putBoolean(KEY_AVAILABLE, isAvailable).apply()
            updateAvailabilityUi()
            availabilityButton.animate()
                .scaleX(0.96f)
                .scaleY(0.96f)
                .setDuration(80)
                .withEndAction {
                    availabilityButton.animate().scaleX(1f).scaleY(1f).setDuration(110).start()
                }
                .start()
            Toast.makeText(
                this,
                if (isAvailable) {
                    R.string.home_availability_enabled_toast
                } else {
                    R.string.home_availability_disabled_toast
                },
                Toast.LENGTH_SHORT
            ).show()
        }
        animateHomeSections()
        BottomNavigation.setup(this, "home")
    }

    override fun onResume() {
        super.onResume()
        if (!::availabilityButton.isInitialized) return

        val profilePreferences = getSharedPreferences(ProfileActivity.PREFS_NAME, MODE_PRIVATE)
        val fullName = profilePreferences.getString(ProfileActivity.KEY_NOMBRE, null)
            ?.trim()
            .orEmpty()
            .ifBlank { getString(R.string.home_default_name) }
        findViewById<TextView>(R.id.tvNombreRepartidor).text = fullName

        val avatar = findViewById<ImageView>(R.id.tvAvatar)
        val photoUri = profilePreferences.getString(ProfileActivity.KEY_PHOTO_URI, null)
        if (photoUri == null) {
            avatar.setImageResource(R.drawable.ic_auth_person)
            avatar.setPadding(12, 12, 12, 12)
        } else {
            try {
                avatar.setImageURI(Uri.parse(photoUri))
                avatar.scaleType = ImageView.ScaleType.CENTER_CROP
                avatar.setPadding(0, 0, 0, 0)
            } catch (_: SecurityException) {
                avatar.setImageResource(R.drawable.ic_auth_person)
                Toast.makeText(this, R.string.profile_photo_permission_error, Toast.LENGTH_LONG).show()
            } catch (_: IllegalArgumentException) {
                avatar.setImageResource(R.drawable.ic_auth_person)
                Toast.makeText(this, R.string.profile_photo_permission_error, Toast.LENGTH_LONG).show()
            }
        }

        findViewById<TextView>(R.id.tvGreeting).text = greetingForCurrentTime()
        val spanishLocale = Locale.forLanguageTag("es-CO")
        findViewById<TextView>(R.id.tvHomeDate).text =
            SimpleDateFormat("EEEE, d 'de' MMMM", spanishLocale)
                .format(Date())
                .replaceFirstChar { it.titlecase(spanishLocale) }
        updateAvailabilityUi()
    }

    private fun greetingForCurrentTime(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 5..11 -> "¡Buenos días!"
            in 12..18 -> "¡Buenas tardes!"
            else -> "¡Buenas noches!"
        }
        return "$greeting 👋"
    }

    private fun updateAvailabilityUi() {
        val isAvailable = homePreferences.getBoolean(KEY_AVAILABLE, false)
        availabilityStatus.setText(
            if (isAvailable) R.string.home_availability_on else R.string.home_availability_off
        )
        availabilityButton.setText(
            if (isAvailable) R.string.home_availability_disable
            else R.string.home_availability_enable
        )
    }

    private fun animateHomeSections() {
        listOf(
            R.id.homeHero,
            R.id.cardAvailability,
            R.id.cardSolicitudes,
            R.id.cardVehiculo,
            R.id.cardPerfil
        ).forEachIndexed { index, viewId ->
            val view = findViewById<View>(viewId)
            if (view.visibility == View.VISIBLE) {
                view.alpha = 0f
                view.translationY = 14f
                view.postDelayed({
                    view.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(260)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                }, index * 55L)
            }
        }
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle(R.string.home_logout_title)
            .setMessage(R.string.home_logout_message)
            .setPositiveButton(R.string.home_logout_confirm) { _, _ ->
                getSharedPreferences(ProfileActivity.PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()
                homePreferences.edit().putBoolean(KEY_AVAILABLE, false).apply()
                Toast.makeText(this, R.string.home_logout_done, Toast.LENGTH_SHORT).show()
                startActivity(
                    Intent(this, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                )
                finish()
            }
            .setNegativeButton(R.string.home_logout_cancel, null)
            .show()
    }
}
