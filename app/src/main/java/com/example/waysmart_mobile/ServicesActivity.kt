package com.example.waysmart_mobile

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class ServicesActivity : AppCompatActivity() {

    private enum class Filter {
        ALL,
        NEAREST,
        BEST_PAY,
        SAVED
    }

    private data class Offer(
        val id: String,
        val category: String,
        val district: String,
        val origin: String,
        val destination: String,
        val distanceKm: Double,
        val minutes: Int,
        val payment: Int,
        val rating: String,
        val client: String
    )

    private val offers = listOf(
        Offer(
            "WS-DEMO-01", "📦 ENTREGA LOCAL", "Centro → El Campanario",
            "Calle 123 #45-67", "Carrera 15 #82-40", 1.3, 18, 10_000, "4.9", "María"
        ),
        Offer(
            "WS-DEMO-02", "🛍️ COMPRA Y ENTREGA", "La Esmeralda → Centro",
            "Calle 10 #6-25", "Avenida 30 #14-52", 2.1, 25, 14_500, "4.8", "Carlos"
        ),
        Offer(
            "WS-DEMO-03", "📄 DOCUMENTOS", "Valencia → Centro",
            "Carrera 8 #12-20", "Calle 5 #9-31", 0.8, 14, 8_000, "5.0", "Ana"
        ),
        Offer(
            "WS-DEMO-04", "📦 ENTREGA PROGRAMADA", "Loma de Cartagena → Centro",
            "Avenida 30 #14-52", "Calle 10 #6-25", 3.5, 32, 18_000, "4.7", "Julián"
        )
    )

    private lateinit var offerList: LinearLayout
    private lateinit var countLabel: TextView
    private lateinit var emptyState: TextView
    private var selectedFilter = Filter.ALL
    private val favorites = linkedSetOf<String>()
    private val servicePreferences by lazy {
        getSharedPreferences("waysmart_demo_services", MODE_PRIVATE)
    }
    private var searchQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_services)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.btnAtras).setOnClickListener { finish() }
        offerList = findViewById(R.id.serviceList)
        countLabel = findViewById(R.id.tvServiceCount)
        emptyState = findViewById(R.id.tvServiceEmpty)
        favorites.addAll(servicePreferences.getStringSet("favorite_ids", emptySet()).orEmpty())
        findViewById<TextView>(R.id.filterAll).setOnClickListener { applyFilter(Filter.ALL) }
        findViewById<TextView>(R.id.filterNearest).setOnClickListener { applyFilter(Filter.NEAREST) }
        findViewById<TextView>(R.id.filterPay).setOnClickListener { applyFilter(Filter.BEST_PAY) }
        findViewById<TextView>(R.id.filterSaved).setOnClickListener { applyFilter(Filter.SAVED) }
        findViewById<EditText>(R.id.etServiceSearch).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = text?.toString()?.trim().orEmpty()
                renderOffers()
            }
            override fun afterTextChanged(editable: Editable?) = Unit
        })
        renderOffers()
        BottomNavigation.setup(this, "services")
    }

    private fun applyFilter(filter: Filter) {
        selectedFilter = filter
        val filters = listOf(
            R.id.filterAll to Filter.ALL,
            R.id.filterNearest to Filter.NEAREST,
            R.id.filterPay to Filter.BEST_PAY,
            R.id.filterSaved to Filter.SAVED
        )
        filters.forEach { (id, value) ->
            val chip = findViewById<TextView>(id)
            chip.animate().cancel()
            chip.animate()
                .scaleX(if (value == filter) 1.04f else 1f)
                .scaleY(if (value == filter) 1.04f else 1f)
                .setDuration(130)
                .start()
            chip.setBackgroundResource(if (value == filter) R.drawable.bg_status_active else R.drawable.bg_auth_icon)
            chip.setTextColor(getColor(if (value == filter) R.color.ws_cyan_400 else R.color.ws_text_secondary))
        }
        renderOffers()
    }

    private fun renderOffers() {
        offerList.removeAllViews()
        val query = searchQuery.lowercase()
        val filtered = offers
            .filter { offer ->
                (selectedFilter != Filter.SAVED || offer.id in favorites) &&
                    (
                        query.isBlank() ||
                            listOf(
                                offer.category,
                                offer.district,
                                offer.origin,
                                offer.destination,
                                offer.client,
                                offer.id
                            ).any { it.lowercase().contains(query) }
                        )
            }
        val visibleOffers = when (selectedFilter) {
            Filter.ALL, Filter.SAVED -> filtered
            Filter.NEAREST -> filtered.sortedBy { it.distanceKm }
            Filter.BEST_PAY -> filtered.sortedByDescending { it.payment }
        }
        countLabel.text = getString(R.string.services_count, visibleOffers.size)
        emptyState.visibility = if (visibleOffers.isEmpty()) View.VISIBLE else View.GONE
        emptyState.setText(
            if (selectedFilter == Filter.SAVED && searchQuery.isBlank()) {
                R.string.services_no_saved
            } else {
                R.string.services_empty
            }
        )

        visibleOffers.forEachIndexed { index, offer ->
            val card = LayoutInflater.from(this)
                .inflate(R.layout.item_service_offer, offerList, false)
            card.alpha = 0f
            card.translationY = 18f
            card.findViewById<TextView>(R.id.tvOfferCategory).text = offer.category
            card.findViewById<TextView>(R.id.tvOfferRating).text =
                getString(R.string.services_client_rating, offer.rating)
            card.findViewById<TextView>(R.id.tvOfferRoute).text = offer.district
            card.findViewById<TextView>(R.id.tvOfferAddresses).text =
                getString(R.string.services_addresses, offer.origin, offer.destination)
            card.findViewById<TextView>(R.id.tvOfferDistance).text =
                getString(R.string.services_distance_time, offer.distanceKm, offer.minutes)
            card.findViewById<TextView>(R.id.tvOfferPayment).text =
                getString(R.string.services_payment, offer.payment)
            val favoriteButton = card.findViewById<TextView>(R.id.btnOfferFavorite)
            updateFavoriteButton(favoriteButton, offer.id)
            favoriteButton.setOnClickListener {
                if (!favorites.add(offer.id)) favorites.remove(offer.id)
                servicePreferences.edit().putStringSet("favorite_ids", favorites.toSet()).apply()
                updateFavoriteButton(favoriteButton, offer.id)
                if (selectedFilter == Filter.SAVED) renderOffers()
                Toast.makeText(
                    this,
                    if (offer.id in favorites) R.string.services_saved_toast
                    else R.string.services_unsaved_toast,
                    Toast.LENGTH_SHORT
                ).show()
            }
            card.findViewById<android.widget.Button>(R.id.btnVerDetalle).setOnClickListener {
                startActivity(
                    Intent(this, DeliveryDetailActivity::class.java).apply {
                        putExtra("EXTRA_ORIGEN", offer.origin)
                        putExtra("EXTRA_DESTINO", offer.destination)
                        putExtra("EXTRA_CLIENTE", offer.client)
                        putExtra("EXTRA_MONTO", getString(R.string.services_payment, offer.payment))
                        putExtra("EXTRA_KM", offer.distanceKm)
                        putExtra("EXTRA_MINUTOS", offer.minutes)
                        putExtra("EXTRA_SERVICE_ID", offer.id)
                    }
                )
            }
            offerList.addView(card)
            card.postDelayed({
                card.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(240)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
            }, index * 45L)
        }
    }

    private fun updateFavoriteButton(button: TextView, offerId: String) {
        val isFavorite = offerId in favorites
        button.text = if (isFavorite) "♥" else "♡"
        button.contentDescription = getString(
            if (isFavorite) R.string.services_remove_favorite else R.string.services_save_favorite
        )
        button.setTextColor(getColor(if (isFavorite) R.color.ws_violet_600 else R.color.ws_cyan_400))
    }
}
