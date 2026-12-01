package com.example.waysmart_mobile

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.view.MotionEvent
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog

class DeliveryDetailActivity : AppCompatActivity() {

    companion object {
        private const val SERVICE_PREFERENCES = "waysmart_demo_services"
        private const val STATE_PREFIX = "delivery_state_"
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delivery_detail)

        // Referencias a vistas
        val btnBack = findViewById<ImageButton>(R.id.btn_delivery_back)
        val tvEstado = findViewById<TextView>(R.id.tv_delivery_estado)
        val tvOrigen = findViewById<TextView>(R.id.tv_delivery_origen)
        val tvDestino = findViewById<TextView>(R.id.tv_delivery_destino)
        val tvCliente = findViewById<TextView>(R.id.tv_delivery_cliente)
        val tvMonto = findViewById<TextView>(R.id.tv_delivery_monto)
        val tvRouteMeta = findViewById<TextView>(R.id.tv_delivery_route_meta)
        val tvServiceId = findViewById<TextView>(R.id.tv_delivery_id)
        val tvProgress = findViewById<TextView>(R.id.tv_delivery_progress)
        val progress = findViewById<ProgressBar>(R.id.deliveryProgress)

        val btnAceptar = findViewById<Button>(R.id.btn_delivery_aceptar)
        val btnIniciar = findViewById<Button>(R.id.btn_delivery_iniciar)
        val btnEntregado = findViewById<Button>(R.id.btn_delivery_entregado)
        val serviceId = intent.getStringExtra("EXTRA_SERVICE_ID") ?: "standalone-demo"
        val servicePreferences = getSharedPreferences(SERVICE_PREFERENCES, Context.MODE_PRIVATE)

        // Configurar WebView con mapa interactivo Leaflet + ruta real OSRM
        val webViewMapa = findViewById<WebView>(R.id.webview_delivery_map)
        webViewMapa.settings.javaScriptEnabled = true
        webViewMapa.settings.domStorageEnabled = true
        webViewMapa.webViewClient = WebViewClient()

        // Evitar que el ScrollView robe el gesto al mover o hacer zoom en el mapa
        webViewMapa.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                    view.parent.requestDisallowInterceptTouchEvent(true)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    view.parent.requestDisallowInterceptTouchEvent(false)
            }
            false
        }

        val mapaHtml = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                <style>
                    html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; }
                </style>
            </head>
            <body>
                <div id="map"></div>
                <script>
                    var origen = [2.4419, -76.6063];
                    var destino = [2.4535, -76.5982];

                    var map = L.map('map').setView(origen, 14);
                    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                        attribution: 'OSM'
                    }).addTo(map);

                    L.marker(origen).addTo(map).bindPopup('Origen: Calle 10 # 5-20');
                    L.marker(destino).addTo(map).bindPopup('Destino: Av. Panamericana # 30-15');

                    // Ruta real respetando sentidos viales y contravías
                    var url = 'https://router.project-osrm.org/route/v1/driving/' +
                              origen[1] + ',' + origen[0] + ';' +
                              destino[1] + ',' + destino[0] +
                              '?overview=full&geometries=geojson';

                    fetch(url)
                        .then(res => res.json())
                        .then(data => {
                            if (data.routes && data.routes.length > 0) {
                                var coords = data.routes[0].geometry.coordinates.map(c => [c[1], c[0]]);
                                var linea = L.polyline(coords, { color: '#1967D2', weight: 5 }).addTo(map);
                                map.fitBounds(linea.getBounds(), { padding: [25, 25] });
                            }
                        });
                </script>
            </body>
            </html>
        """.trimIndent()

        webViewMapa.loadDataWithBaseURL("https://localhost", mapaHtml, "text/html", "UTF-8", null)

        // Recibir datos opcionales por Intent
        intent.getStringExtra("EXTRA_ORIGEN")?.let { tvOrigen.text = "Origen: $it" }
        intent.getStringExtra("EXTRA_DESTINO")?.let { tvDestino.text = "Destino: $it" }
        intent.getStringExtra("EXTRA_CLIENTE")?.let { tvCliente.text = "Cliente: $it" }
        intent.getStringExtra("EXTRA_MONTO")?.let { tvMonto.text = "Monto: $it" }
        val distanceKm = intent.getDoubleExtra("EXTRA_KM", -1.0)
        val minutes = intent.getIntExtra("EXTRA_MINUTOS", -1)
        if (distanceKm >= 0 && minutes >= 0) {
            tvRouteMeta.text = getString(R.string.services_distance_time, distanceKm, minutes)
        }
        intent.getStringExtra("EXTRA_SERVICE_ID")?.let { serviceId ->
            tvServiceId.text = getString(R.string.services_demo_id, serviceId)
        }

        // Botón regresar
        btnBack.setOnClickListener { finish() }
        BottomNavigation.setup(this, "services")

        fun renderDeliveryState(state: Int, animate: Boolean = false) {
            val safeState = state.coerceIn(0, 3)
            tvEstado.setText(
                when (safeState) {
                    0 -> R.string.delivery_status_pending
                    1 -> R.string.delivery_status_accepted
                    2 -> R.string.delivery_status_started
                    else -> R.string.delivery_status_complete
                }
            )
            btnAceptar.isEnabled = safeState == 0
            btnIniciar.isEnabled = safeState == 1
            btnEntregado.isEnabled = safeState == 2
            val progressValue = safeState
            if (animate) {
                android.animation.ObjectAnimator.ofInt(progress, "progress", progress.progress, progressValue).apply {
                    duration = 350
                    start()
                }
            } else {
                progress.progress = progressValue
            }
            tvProgress.text = getString(R.string.delivery_step_progress, progressValue)
            if (safeState >= 1) btnAceptar.text = getString(R.string.delivery_step_accepted)
            if (safeState >= 2) btnIniciar.text = getString(R.string.delivery_step_started)
            if (safeState >= 3) btnEntregado.text = getString(R.string.delivery_step_complete)
        }

        fun saveState(state: Int, toastMessage: Int) {
            servicePreferences.edit().putInt("$STATE_PREFIX$serviceId", state).apply()
            renderDeliveryState(state, animate = true)
            Toast.makeText(this, toastMessage, Toast.LENGTH_SHORT).show()
        }

        renderDeliveryState(servicePreferences.getInt("$STATE_PREFIX$serviceId", 0))

        btnAceptar.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.delivery_accept_confirm_title)
                .setMessage(R.string.delivery_accept_confirm_message)
                .setNegativeButton(R.string.delivery_confirm_no, null)
                .setPositiveButton(R.string.delivery_confirm_yes) { _, _ ->
                    saveState(1, R.string.delivery_accept_toast)
                }
                .show()
        }

        btnIniciar.setOnClickListener {
            saveState(2, R.string.delivery_start_toast)
        }

        btnEntregado.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.delivery_complete_confirm_title)
                .setMessage(R.string.delivery_complete_confirm_message)
                .setNegativeButton(R.string.delivery_confirm_no, null)
                .setPositiveButton(R.string.delivery_confirm_yes) { _, _ ->
                    saveState(3, R.string.delivery_complete_toast)
                }
                .show()
        }

        listOf(btnAceptar, btnIniciar, btnEntregado).forEach { button ->
            button.setOnTouchListener { view, event ->
                if (event.action == MotionEvent.ACTION_DOWN && view.isEnabled) {
                    view.animate().scaleX(0.98f).scaleY(0.98f).setDuration(80).start()
                } else if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                }
                false
            }
        }
    }
}