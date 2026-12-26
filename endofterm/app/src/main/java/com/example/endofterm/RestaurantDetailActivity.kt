package com.example.endofterm

import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.widget.PlaceDetailsFragment
import com.google.android.libraries.places.widget.PlaceLoadListener
import com.google.android.libraries.places.widget.model.Orientation
import java.io.IOException
import java.util.Locale

class RestaurantDetailActivity : AppCompatActivity(), OnMapReadyCallback {

    private var placeId = ""
    private var memberEmail = ""
    private var restaurantName = ""
    private var restaurantAddress = ""

    private var googleMap: GoogleMap? = null
    private var targetLatLng: LatLng? = null

    private lateinit var btnAddFavorite: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_restaurant_detail)

        placeId = intent.getStringExtra("place_id").orEmpty()
        memberEmail = intent.getStringExtra("member_email").orEmpty()
        restaurantName = intent.getStringExtra("name").orEmpty()
        restaurantAddress = intent.getStringExtra("address").orEmpty()

        if (placeId.isBlank()) {
            Toast.makeText(this, "找不到餐廳資料", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        btnAddFavorite = findViewById(R.id.btnAddFavorite)

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            finish()
        }

        btnAddFavorite.setOnClickListener {
            toggleFavorite()
        }

        refreshFavoriteButton()

        val mapFragment =
            supportFragmentManager.findFragmentById(R.id.mapContainer) as SupportMapFragment
        mapFragment.getMapAsync(this)

        val apiKey = BuildConfig.PLACES_API_KEY
        if (apiKey.isBlank() || apiKey.startsWith("DEFAULT_")) {
            Toast.makeText(this, "請檢查 Google Maps 金鑰設定", Toast.LENGTH_SHORT).show()
            return
        }

        if (!Places.isInitialized()) {
            Places.initializeWithNewPlacesApiEnabled(
                applicationContext,
                apiKey,
                Locale.TAIWAN
            )
        }

        showPlaceDetails()
    }

    private fun showPlaceDetails() {
        val detailsFragment = PlaceDetailsFragment.newInstance(
            PlaceDetailsFragment.ALL_CONTENT,
            Orientation.VERTICAL,
            R.style.EatTimePlaceDetailsTheme
        )

        detailsFragment.setPlaceLoadListener(object : PlaceLoadListener {
            override fun onSuccess(place: Place) {
                restaurantName =
                    place.displayName.orEmpty().ifBlank { restaurantName }

                restaurantAddress =
                    place.formattedAddress.orEmpty().ifBlank { restaurantAddress }

                val location = place.location ?: return
                targetLatLng = location

                googleMap?.let { map ->
                    showLocationOnMap(
                        map,
                        location,
                        restaurantName.ifBlank { restaurantAddress }
                    )
                }
            }

            override fun onFailure(exception: Exception) {
                Toast.makeText(
                    this@RestaurantDetailActivity,
                    "餐廳詳情載入失敗",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })

        supportFragmentManager.beginTransaction()
            .replace(R.id.placeDetailsContainer, detailsFragment)
            .commitNow()

        findViewById<android.view.View>(R.id.placeDetailsContainer).post {
            detailsFragment.loadWithPlaceId(placeId)
        }
    }

    private fun refreshFavoriteButton() {
        if (memberEmail.isBlank()) {
            btnAddFavorite.isEnabled = false
            btnAddFavorite.text = getString(R.string.add_to_favorites)
            return
        }

        val isSaved = DBHelper(this).isFavorite(memberEmail, placeId)
        btnAddFavorite.text = if (isSaved) {
            getString(R.string.already_favorite)
        } else {
            getString(R.string.add_to_favorites)
        }
    }

    private fun toggleFavorite() {
        if (memberEmail.isBlank()) {
            Toast.makeText(
                this,
                getString(R.string.favorite_login_required),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val dbHelper = DBHelper(this)

        if (dbHelper.isFavorite(memberEmail, placeId)) {
            dbHelper.removeFavorite(memberEmail, placeId)
            Toast.makeText(
                this,
                getString(R.string.favorite_removed),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            val added = dbHelper.addFavorite(
                memberEmail = memberEmail,
                placeId = placeId,
                restaurantName = restaurantName.ifBlank { "餐廳名稱未提供" },
                address = restaurantAddress
            )

            val message = if (added) {
                getString(R.string.favorite_added)
            } else {
                getString(R.string.favorite_add_failed)
            }

            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }

        refreshFavoriteButton()
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        targetLatLng?.let { location ->
            showLocationOnMap(
                map,
                location,
                restaurantName.ifBlank { restaurantAddress }
            )
            return
        }

        if (restaurantAddress.isBlank() || !Geocoder.isPresent()) {
            return
        }

        val geocoder = Geocoder(this, Locale.TAIWAN)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocationName(restaurantAddress, 1) { results ->
                runOnUiThread {
                    results.firstOrNull()?.let { result ->
                        showLocationOnMap(
                            map,
                            LatLng(result.latitude, result.longitude),
                            restaurantName.ifBlank { restaurantAddress }
                        )
                    }
                }
            }
        } else {
            Thread {
                @Suppress("DEPRECATION")
                val result = try {
                    geocoder.getFromLocationName(restaurantAddress, 1)?.firstOrNull()
                } catch (exception: IOException) {
                    null
                }

                runOnUiThread {
                    result?.let {
                        showLocationOnMap(
                            map,
                            LatLng(it.latitude, it.longitude),
                            restaurantName.ifBlank { restaurantAddress }
                        )
                    }
                }
            }.start()
        }
    }

    private fun showLocationOnMap(
        map: GoogleMap,
        location: LatLng,
        title: String
    ) {
        map.clear()
        map.addMarker(
            MarkerOptions()
                .position(location)
                .title(title)
        )
        map.moveCamera(
            CameraUpdateFactory.newLatLngZoom(location, 16f)
        )
    }
}