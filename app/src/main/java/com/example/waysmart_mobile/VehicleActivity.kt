package com.example.waysmart_mobile

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.net.Uri
import android.provider.OpenableColumns
import android.view.View
import android.view.animation.AnimationUtils
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class VehicleActivity : AppCompatActivity() {

    companion object {
        private const val VEHICLE_PREFERENCES = "waysmart_vehicle_preferences"
        private const val KEY_SOAT_EXPIRY = "soat_expiry"
        private const val KEY_TECH_EXPIRY = "technical_expiry"
        private const val KEY_SOAT_URI = "soat_document_uri"
        private const val KEY_TECH_URI = "technical_document_uri"
    }

    private lateinit var tvVehicleType: TextView
    private lateinit var tvVehicleBrandModel: TextView
    private lateinit var tvVehiclePlate: TextView
    private lateinit var tvVehicleStatus: TextView
    private lateinit var tvOdometer: TextView
    private lateinit var tvFuelLevel: TextView
    private lateinit var tvModelYear: TextView
    private lateinit var tvLastMaintenance: TextView

    private lateinit var ivVehicleIllustration: ImageView
    private lateinit var heroIllustrationContainer: View
    private lateinit var heroCardContainer: View
    private lateinit var gridMetrics: View
    private lateinit var cardDocumentation: View
    private lateinit var chipGpsStatus: View
    private lateinit var progressFuel: ProgressBar
    private lateinit var btnEditVehicleData: Button
    private lateinit var btnBack: ImageButton
    private val vehiclePreferences by lazy {
        getSharedPreferences(VEHICLE_PREFERENCES, MODE_PRIVATE)
    }

    private val chooseSoatDocument = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { saveDocument(it, KEY_SOAT_URI, R.id.tvSoatFile) } }

    private val chooseTechDocument = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { saveDocument(it, KEY_TECH_URI, R.id.tvTechFile) } }

    private var floatingAnimator: ObjectAnimator? = null
    private var haloPulseAnimator: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_vehicle)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainVehicleLayout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initViews()
        loadVehicleData()
        setupListeners()
        setupDocuments()
        BottomNavigation.setup(this, "vehicle")
        startAnimations()
    }

    private fun initViews() {
        tvVehicleType = findViewById(R.id.tvVehicleType)
        tvVehicleBrandModel = findViewById(R.id.tvVehicleBrandModel)
        tvVehiclePlate = findViewById(R.id.tvVehiclePlate)
        tvVehicleStatus = findViewById(R.id.tvVehicleStatus)
        tvOdometer = findViewById(R.id.tvOdometer)
        tvFuelLevel = findViewById(R.id.tvFuelLevel)
        tvModelYear = findViewById(R.id.tvModelYear)
        tvLastMaintenance = findViewById(R.id.tvLastMaintenance)

        ivVehicleIllustration = findViewById(R.id.ivVehicleIllustration)
        heroIllustrationContainer = findViewById(R.id.heroIllustrationContainer)
        heroCardContainer = findViewById(R.id.heroCardContainer)
        gridMetrics = findViewById(R.id.gridMetrics)
        cardDocumentation = findViewById(R.id.cardDocumentation)
        chipGpsStatus = findViewById(R.id.chipGpsStatus)
        progressFuel = findViewById(R.id.progressFuel)
        btnEditVehicleData = findViewById(R.id.btnEditVehicleData)
        btnBack = findViewById(R.id.btnBack)
    }

    /**
     * Carga los datos iniciales de prueba del vehículo.
     */
    private fun loadVehicleData() {
        tvVehicleType.text = vehiclePreferences.getString("type", "Motocicleta")
        tvVehicleBrandModel.text = vehiclePreferences.getString("brand_model", "Honda Cargo 150")
        tvVehiclePlate.text = vehiclePreferences.getString("plate", "XYZ-123")
        tvVehicleStatus.text = getString(R.string.vehicle_local_status)
        tvVehicleStatus.setTextColor(getColor(R.color.status_pending_text))
        chipGpsStatus.background = AppCompatResources.getDrawable(this, R.drawable.bg_status_pending)
        findViewById<TextView>(R.id.tvVehicleMode).apply {
            setText(R.string.vehicle_header_mode)
            setTextColor(getColor(R.color.status_pending_text))
        }
        tvOdometer.text = vehiclePreferences.getString("odometer", "14,280 km")
        tvFuelLevel.text = "85%"
        tvModelYear.text = vehiclePreferences.getString("year", "2023")
        tvLastMaintenance.text = vehiclePreferences.getString(
            "last_maintenance",
            getString(R.string.vehicle_maintenance_not_set)
        )
    }

    private fun setupListeners() {
        btnBack.setOnClickListener {
            it.animate()
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(100)
                .withEndAction {
                    it.scaleX = 1.0f
                    it.scaleY = 1.0f
                    finish()
                }
                .start()
        }

        btnEditVehicleData.setOnClickListener { view ->
            view.animate()
                .scaleX(0.95f)
                .scaleY(0.95f)
                .setDuration(100)
                .withEndAction {
                    view.scaleX = 1.0f
                    view.scaleY = 1.0f
                    showEditVehicleDialog()
                }
                .start()
        }

        findViewById<Button>(R.id.btnSoatDate).setOnClickListener {
            showExpiryDatePicker(KEY_SOAT_EXPIRY, R.id.btnSoatDate, R.id.tvSoatStatus, true)
        }
        findViewById<Button>(R.id.btnTechDate).setOnClickListener {
            showExpiryDatePicker(KEY_TECH_EXPIRY, R.id.btnTechDate, R.id.tvTechExpiry, false)
        }
        findViewById<Button>(R.id.btnAttachSoat).setOnClickListener {
            chooseSoatDocument.launch(arrayOf("application/pdf", "image/*"))
        }
        findViewById<Button>(R.id.btnAttachTech).setOnClickListener {
            chooseTechDocument.launch(arrayOf("application/pdf", "image/*"))
        }
        findViewById<TextView>(R.id.tvSoatFile).setOnClickListener {
            openDocument(KEY_SOAT_URI)
        }
        findViewById<TextView>(R.id.tvTechFile).setOnClickListener {
            openDocument(KEY_TECH_URI)
        }
    }

    private fun setupDocuments() {
        updateExpiryUi(KEY_SOAT_EXPIRY, R.id.btnSoatDate, R.id.tvSoatStatus, true)
        updateExpiryUi(KEY_TECH_EXPIRY, R.id.btnTechDate, R.id.tvTechExpiry, false)
        updateDocumentLabel(KEY_SOAT_URI, R.id.tvSoatFile)
        updateDocumentLabel(KEY_TECH_URI, R.id.tvTechFile)
    }

    private fun showExpiryDatePicker(
        preferenceKey: String,
        buttonId: Int,
        statusId: Int,
        isSoat: Boolean
    ) {
        val selectedMillis = vehiclePreferences.getLong(preferenceKey, 0L)
        val calendar = Calendar.getInstance().apply {
            if (selectedMillis > 0) timeInMillis = selectedMillis
        }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val expiry = Calendar.getInstance().apply {
                    set(year, month, day, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                vehiclePreferences.edit().putLong(preferenceKey, expiry.timeInMillis).apply()
                updateExpiryUi(preferenceKey, buttonId, statusId, isSoat)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateExpiryUi(
        preferenceKey: String,
        buttonId: Int,
        statusId: Int,
        isSoat: Boolean
    ) {
        val expiryMillis = vehiclePreferences.getLong(preferenceKey, 0L)
        val button = findViewById<Button>(buttonId)
        val status = findViewById<TextView>(statusId)
        if (expiryMillis == 0L) {
            button.setText(R.string.vehicle_set_expiry)
            status.setText(R.string.vehicle_expiry_not_set)
            status.setTextColor(getColor(R.color.ws_text_secondary))
            return
        }

        val date = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("es-CO"))
            .format(Date(expiryMillis))
        button.text = getString(R.string.vehicle_change_expiry, date)
        val expiryDate = Instant.ofEpochMilli(expiryMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val daysRemaining = ChronoUnit.DAYS.between(LocalDate.now(), expiryDate).toInt()
        val documentName = getString(if (isSoat) R.string.label_insurance else R.string.vehicle_tech_title)
        val message = when {
            daysRemaining < 0 -> getString(R.string.vehicle_expired, documentName, date)
            daysRemaining <= 30 -> getString(R.string.vehicle_expiring_soon, documentName, date)
            else -> getString(R.string.vehicle_valid_until, documentName, date)
        }
        status.text = message
        status.setTextColor(
            getColor(if (daysRemaining < 0) R.color.status_pending_text else R.color.status_active_text)
        )
    }

    private fun saveDocument(uri: Uri, preferenceKey: String, labelId: Int) {
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.vehicle_document_permission_error, Toast.LENGTH_LONG).show()
            return
        }
        vehiclePreferences.edit().putString(preferenceKey, uri.toString()).apply()
        updateDocumentLabel(preferenceKey, labelId)
        Toast.makeText(this, R.string.vehicle_document_saved_local, Toast.LENGTH_SHORT).show()
    }

    private fun updateDocumentLabel(preferenceKey: String, labelId: Int) {
        val uriString = vehiclePreferences.getString(preferenceKey, null)
        val label = findViewById<TextView>(labelId)
        if (uriString == null) {
            label.setText(R.string.vehicle_no_file)
            return
        }

        val fileName = try {
            contentResolver.query(
                Uri.parse(uriString),
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                } else {
                    null
                }
            }
        } catch (_: SecurityException) {
            label.setText(R.string.vehicle_file_unavailable)
            Toast.makeText(this, R.string.vehicle_document_permission_error, Toast.LENGTH_LONG).show()
            return
        } catch (_: IllegalArgumentException) {
            label.setText(R.string.vehicle_file_unavailable)
            Toast.makeText(this, R.string.vehicle_document_permission_error, Toast.LENGTH_LONG).show()
            return
        }
        label.text = getString(R.string.vehicle_attached_file, fileName ?: getString(R.string.vehicle_document))
    }

    private fun openDocument(preferenceKey: String) {
        val savedUri = vehiclePreferences.getString(preferenceKey, null) ?: return
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(Uri.parse(savedUri), "*/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    .let { Intent.createChooser(it, getString(R.string.vehicle_open_document)) }
            )
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(this, R.string.vehicle_open_document_error, Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.vehicle_document_permission_error, Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Inicia las animaciones de entrada, pulso, barra de combustible y levitación continua.
     */
    private fun startAnimations() {
        // 1. Flotación continua para la motocicleta
        floatingAnimator = ObjectAnimator.ofFloat(ivVehicleIllustration, "translationY", -7f, 7f).apply {
            duration = 1800
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            start()
        }

        // 2. Respiración suave en el halo de luz detrás de la moto ✨
        val scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.06f)
        val scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.06f)
        haloPulseAnimator = ObjectAnimator.ofPropertyValuesHolder(heroIllustrationContainer, scaleX, scaleY).apply {
            duration = 1600
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            start()
        }

        // 3. Llenado animado de la métrica de combustible de demostración.
        ObjectAnimator.ofInt(progressFuel, "progress", 0, 85).apply {
            duration = 1000
            startDelay = 300
            interpolator = DecelerateInterpolator()
            start()
        }

        // 4. Entradas escalonadas con Slide Up Fade
        val slideUpHero = AnimationUtils.loadAnimation(this, R.anim.slide_up_fade)
        val slideUpGrid = AnimationUtils.loadAnimation(this, R.anim.slide_up_fade)
        val slideUpDocs = AnimationUtils.loadAnimation(this, R.anim.slide_up_fade)

        heroCardContainer.startAnimation(slideUpHero)

        gridMetrics.postDelayed({
            gridMetrics.visibility = View.VISIBLE
            gridMetrics.startAnimation(slideUpGrid)
        }, 150)

        cardDocumentation.postDelayed({
            cardDocumentation.visibility = View.VISIBLE
            cardDocumentation.startAnimation(slideUpDocs)
        }, 300)
    }

    /**
     * Muestra el cuadro de diálogo para editar la información del vehículo.
     */
    private fun showEditVehicleDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_vehicle, null)
        val etType = dialogView.findViewById<EditText>(R.id.etVehicleType)
        val etBrandModel = dialogView.findViewById<EditText>(R.id.etVehicleBrandModel)
        val etPlate = dialogView.findViewById<EditText>(R.id.etVehiclePlate)
        val etOdometer = dialogView.findViewById<EditText>(R.id.etVehicleOdometer)
        val etYear = dialogView.findViewById<EditText>(R.id.etVehicleYear)
        val btnSave = dialogView.findViewById<Button>(R.id.btnDialogSave)
        val btnCancel = dialogView.findViewById<Button>(R.id.btnDialogCancel)

        etType.setText(tvVehicleType.text)
        etBrandModel.setText(tvVehicleBrandModel.text)
        etPlate.setText(tvVehiclePlate.text)
        etOdometer.setText(tvOdometer.text)
        etYear.setText(tvModelYear.text)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnSave.setOnClickListener {
            val newType = etType.text.toString().trim()
            val newBrandModel = etBrandModel.text.toString().trim()
            val newPlate = etPlate.text.toString().trim()
            val newOdometer = etOdometer.text.toString().trim()
            val newYear = etYear.text.toString().trim()

            if (
                newType.isEmpty() || newBrandModel.isEmpty() || newPlate.isEmpty() ||
                newOdometer.isEmpty() || newYear.length != 4 || newYear.toIntOrNull() == null
            ) {
                Toast.makeText(this, getString(R.string.error_empty_fields), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            tvVehicleType.text = newType
            tvVehicleBrandModel.text = newBrandModel
            tvVehiclePlate.text = newPlate.uppercase()
            tvOdometer.text = newOdometer
            tvModelYear.text = newYear
            vehiclePreferences.edit()
                .putString("type", newType)
                .putString("brand_model", newBrandModel)
                .putString("plate", newPlate.uppercase())
                .putString("odometer", newOdometer)
                .putString("year", newYear)
                .apply()

            // Efecto rebote en la tarjeta principal al guardar
            heroCardContainer.animate()
                .scaleX(1.02f)
                .scaleY(1.02f)
                .setDuration(120)
                .withEndAction {
                    heroCardContainer.animate().scaleX(1.0f).scaleY(1.0f).setDuration(120).start()
                }
                .start()

            Toast.makeText(this, getString(R.string.toast_updated_success), Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroy() {
        super.onDestroy()
        floatingAnimator?.cancel()
        haloPulseAnimator?.cancel()
    }
}