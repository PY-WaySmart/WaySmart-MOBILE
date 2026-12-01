package com.example.waysmart_mobile

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class ProfileActivity : AppCompatActivity() {

    companion object {
        const val PREFS_NAME = "WaySmartUserPrefs"
        const val KEY_NOMBRE = "user_nombre"
        const val KEY_CORREO = "user_correo"
        const val KEY_TELEFONO = "user_telefono"
        const val KEY_CALIFICACION = "user_calificacion"
        const val KEY_PHOTO_URI = "user_photo_uri"
    }

    private lateinit var avatar: ImageView
    private val profilePreferences by lazy {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val chooseProfilePhoto = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) saveProfilePhoto(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        avatar = findViewById(R.id.iv_profile_avatar)
        loadProfile()
        findViewById<View>(R.id.btn_profile_volver).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_profile_edit).setOnClickListener { showEditProfileDialog() }
        findViewById<View>(R.id.btn_profile_photo).setOnClickListener {
            chooseProfilePhoto.launch(arrayOf("image/*"))
        }
        findViewById<View>(R.id.btn_profile_cerrar_sesion).setOnClickListener {
            confirmLogout()
        }
        BottomNavigation.setup(this, "profile")
    }

    private fun loadProfile() {
        val name = intent.getStringExtra(KEY_NOMBRE)
            ?: profilePreferences.getString(KEY_NOMBRE, getString(R.string.home_default_name))
        val email = intent.getStringExtra(KEY_CORREO)
            ?: profilePreferences.getString(KEY_CORREO, getString(R.string.profile_email_missing))
        val phone = intent.getStringExtra(KEY_TELEFONO)
            ?: profilePreferences.getString(KEY_TELEFONO, getString(R.string.profile_phone_missing))

        findViewById<android.widget.TextView>(R.id.tv_profile_nombre).text = name
        findViewById<android.widget.TextView>(R.id.tv_profile_correo).text = email
        findViewById<android.widget.TextView>(R.id.tv_profile_telefono).text = phone
        profilePreferences.getString(KEY_PHOTO_URI, null)?.let { savedUri ->
            try {
                avatar.setImageURI(Uri.parse(savedUri))
                avatar.scaleType = ImageView.ScaleType.CENTER_CROP
                avatar.setPadding(0, 0, 0, 0)
            } catch (_: SecurityException) {
                Toast.makeText(this, R.string.profile_photo_permission_error, Toast.LENGTH_LONG).show()
            } catch (_: IllegalArgumentException) {
                Toast.makeText(this, R.string.profile_photo_permission_error, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveProfilePhoto(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.profile_photo_permission_error, Toast.LENGTH_LONG).show()
            return
        }

        profilePreferences.edit().putString(KEY_PHOTO_URI, uri.toString()).apply()
        avatar.setImageURI(uri)
        avatar.scaleType = ImageView.ScaleType.CENTER_CROP
        avatar.setPadding(0, 0, 0, 0)
        Toast.makeText(this, R.string.profile_photo_saved, Toast.LENGTH_SHORT).show()
    }

    private fun showEditProfileDialog() {
        val fields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 8, 22, 0)
        }
        val nameInput = EditText(this).apply {
            hint = getString(R.string.register_name_label)
            setSingleLine(true)
            setText(profilePreferences.getString(KEY_NOMBRE, ""))
        }
        val phoneInput = EditText(this).apply {
            hint = getString(R.string.register_phone_label)
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            setSingleLine(true)
            setText(profilePreferences.getString(KEY_TELEFONO, ""))
        }
        fields.addView(nameInput)
        fields.addView(phoneInput)

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.profile_edit_title)
            .setMessage(R.string.profile_edit_description)
            .setView(fields)
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.btn_save, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = nameInput.text.toString().trim()
                val phone = phoneInput.text.toString().trim()
                if (name.split(Regex("\\s+")).size < 2) {
                    nameInput.error = getString(R.string.register_name_error)
                    return@setOnClickListener
                }
                if (!Patterns.PHONE.matcher(phone).matches() || phone.count(Char::isDigit) < 7) {
                    phoneInput.error = getString(R.string.register_phone_invalid)
                    return@setOnClickListener
                }

                val email = profilePreferences.getString(KEY_CORREO, "").orEmpty()
                val isLocalAccount = resources.getBoolean(R.bool.local_registration_mode) &&
                    LocalDevelopmentAccounts.getUserDetails(applicationContext, email) != null
                if (
                    isLocalAccount &&
                    !LocalDevelopmentAccounts.updateProfile(applicationContext, email, name, phone)
                ) {
                    Toast.makeText(this, R.string.profile_save_error, Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }

                profilePreferences.edit()
                    .putString(KEY_NOMBRE, name)
                    .putString(KEY_TELEFONO, phone)
                    .apply()
                findViewById<android.widget.TextView>(R.id.tv_profile_nombre).text = name
                findViewById<android.widget.TextView>(R.id.tv_profile_telefono).text = phone
                Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle(R.string.home_logout_title)
            .setMessage(R.string.home_logout_message)
            .setPositiveButton(R.string.home_logout_confirm) { _, _ ->
                profilePreferences.edit().clear().apply()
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
