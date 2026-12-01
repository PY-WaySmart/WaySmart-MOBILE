package com.example.waysmart_mobile

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.util.concurrent.Executors

class RegisterActivity : AppCompatActivity() {

    private val registrationExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val btnVolver = findViewById<ImageButton>(R.id.btnVolver)
        val etNombreCompleto = findViewById<EditText>(R.id.etNombreCompleto)
        val etCorreo = findViewById<EditText>(R.id.etCorreo)
        val etTelefono = findViewById<EditText>(R.id.etTelefono)
        val etIdentification = findViewById<EditText>(R.id.etIdentification)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etPasswordConfirmation = findViewById<EditText>(R.id.etPasswordConfirmation)
        val cbTerms = findViewById<CheckBox>(R.id.cbTerms)
        val btnRegistrarse = findViewById<Button>(R.id.btnRegistrarse)
        val progressRegister = findViewById<ProgressBar>(R.id.progressRegister)
        val tvYaTienesCuenta = findViewById<TextView>(R.id.tvYaTienesCuenta)
        val localRegistrationMode = resources.getBoolean(R.bool.local_registration_mode)

        if (localRegistrationMode) {
            findViewById<TextView>(R.id.tvRegistrationModeTitle)
                .setText(R.string.register_local_mode_title)
            findViewById<TextView>(R.id.tvRegistrationModeDescription)
                .setText(R.string.register_local_mode_description)
            findViewById<TextView>(R.id.tvVehicleLater)
                .setText(R.string.register_vehicle_local_description)
        }

        btnVolver.setOnClickListener {
            finish()
        }

        btnRegistrarse.setOnClickListener {
            val fullName = etNombreCompleto.text.toString().trim()
            val email = etCorreo.text.toString().trim()
            val phone = etTelefono.text.toString().trim()
            val identification = etIdentification.text.toString().trim()
            val password = etPassword.text.toString()
            val passwordConfirmation = etPasswordConfirmation.text.toString()

            if (fullName.split(Regex("\\s+")).size < 2) {
                etNombreCompleto.error = getString(R.string.register_name_error)
                etNombreCompleto.requestFocus()
                return@setOnClickListener
            }

            if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etCorreo.error = getString(R.string.register_email_invalid)
                etCorreo.requestFocus()
                return@setOnClickListener
            }

            if (!Patterns.PHONE.matcher(phone).matches() || phone.count(Char::isDigit) < 7) {
                etTelefono.error = getString(R.string.register_phone_invalid)
                etTelefono.requestFocus()
                return@setOnClickListener
            }

            if (identification.isEmpty()) {
                etIdentification.error = getString(R.string.register_identification_error)
                etIdentification.requestFocus()
                return@setOnClickListener
            }

            if (
                password.length < 8 ||
                password.none(Char::isUpperCase) ||
                password.none(Char::isDigit)
            ) {
                etPassword.error = getString(R.string.register_password_error)
                etPassword.requestFocus()
                return@setOnClickListener
            }

            if (password != passwordConfirmation) {
                etPasswordConfirmation.error = getString(R.string.register_password_mismatch)
                etPasswordConfirmation.requestFocus()
                return@setOnClickListener
            }

            if (!cbTerms.isChecked) {
                Toast.makeText(this, R.string.register_terms_error, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val requestBody = JSONObject()
                .put("full_name", fullName)
                .put("email", email)
                .put("phone", phone)
                .put("identification", identification)
                .put("password", password)
                .put("password_confirmation", passwordConfirmation)
                .put("terms", cbTerms.isChecked)

            btnRegistrarse.isEnabled = false
            btnRegistrarse.text = getString(R.string.register_loading)
            progressRegister.visibility = View.VISIBLE

            registrationExecutor.execute {
                val result = if (localRegistrationMode) {
                    registerLocally(fullName, email, phone, identification, password)
                } else {
                    try {
                        registerWithDjango(requestBody)
                    } catch (_: IOException) {
                        RegistrationResult(
                            success = false,
                            message = getString(R.string.register_network_error)
                        )
                    } catch (_: JSONException) {
                        RegistrationResult(
                            success = false,
                            message = getString(R.string.register_server_error)
                        )
                    }
                }

                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post

                    progressRegister.visibility = View.GONE
                    btnRegistrarse.isEnabled = true
                    btnRegistrarse.text = getString(R.string.register_submit)

                    if (result.success) {
                        Toast.makeText(
                            this,
                            result.message,
                            Toast.LENGTH_LONG
                        ).show()
                        startActivity(Intent(this, LoginActivity::class.java))
                        finish()
                    } else {
                        Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        tvYaTienesCuenta.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun registerLocally(
        fullName: String,
        email: String,
        phone: String,
        identification: String,
        password: String
    ): RegistrationResult {
        return try {
            when (
                LocalDevelopmentAccounts.register(
                    applicationContext,
                    fullName,
                    email,
                    phone,
                    identification,
                    password
                )
            ) {
                LocalDevelopmentAccounts.RegistrationResult.CREATED ->
                    RegistrationResult(true, getString(R.string.register_local_success))
                LocalDevelopmentAccounts.RegistrationResult.EMAIL_ALREADY_EXISTS ->
                    RegistrationResult(false, getString(R.string.register_duplicate_email))
                LocalDevelopmentAccounts.RegistrationResult.IDENTIFICATION_ALREADY_EXISTS ->
                    RegistrationResult(false, getString(R.string.register_duplicate_identification))
                LocalDevelopmentAccounts.RegistrationResult.STORAGE_ERROR ->
                    RegistrationResult(false, getString(R.string.register_local_storage_error))
            }
        } catch (_: GeneralSecurityException) {
            RegistrationResult(false, getString(R.string.register_local_storage_error))
        } catch (_: JSONException) {
            RegistrationResult(false, getString(R.string.register_local_storage_error))
        }
    }

    private fun registerWithDjango(requestBody: JSONObject): RegistrationResult {
        val baseUrl = getString(R.string.mobile_api_base_url).trimEnd('/')
        val connection = (URL("$baseUrl/api/mobile/register/").openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.doOutput = true
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")

            connection.outputStream.use { output ->
                output.write(requestBody.toString().toByteArray(StandardCharsets.UTF_8))
            }

            val statusCode = connection.responseCode
            val responseStream = if (statusCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val responseBody = responseStream?.bufferedReader(StandardCharsets.UTF_8)?.use {
                it.readText()
            }.orEmpty()

            val response = if (responseBody.isBlank()) JSONObject() else JSONObject(responseBody)
            if (statusCode in 200..299) {
                return RegistrationResult(
                    success = true,
                    message = response.optString("message")
                )
            }

            val detail = response.optString("detail")
            val firstFieldError = response.optJSONObject("errors")
                ?.let { errors ->
                    errors.keys().asSequence()
                        .mapNotNull { errors.optJSONArray(it)?.optString(0) }
                        .firstOrNull { it.isNotBlank() }
                }
            val errorMessage = when {
                statusCode == HttpURLConnection.HTTP_CONFLICT ->
                    getString(R.string.register_duplicate_error)
                detail.isNotBlank() -> detail
                !firstFieldError.isNullOrBlank() -> firstFieldError
                else -> getString(R.string.register_server_error)
            }
            return RegistrationResult(success = false, message = errorMessage)
        } finally {
            connection.disconnect()
        }
    }

    override fun onDestroy() {
        registrationExecutor.shutdownNow()
        super.onDestroy()
    }

    private data class RegistrationResult(
        val success: Boolean,
        val message: String
    )
}
