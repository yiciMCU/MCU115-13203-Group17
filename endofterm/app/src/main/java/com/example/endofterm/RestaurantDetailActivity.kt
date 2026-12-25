package com.example.endofterm

import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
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
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.PlacesClient
import java.io.IOException
import java.util.Locale

class RestaurantDetailActivity : AppCompatActivity(), OnMapReadyCallback {

    private var googleMap: GoogleMap? = null
    private var restaurantAddress = ""
    private var restaurantName = ""
    private var targetLatLng: LatLng? = null
    private lateinit var placesClient: PlacesClient

    private lateinit var txtName: TextView
    private lateinit var txtRating: TextView
    private lateinit var txtAddress: TextView
    private lateinit var txtPhone: TextView
    private lateinit var txtStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_restaurant_detail)

        val placeId = intent.getStringExtra("place_id")
        restaurantAddress = intent.getStringExtra("address").orEmpty()

        if (placeId.isNullOrBlank()) {
            Toast.makeText(this, "找不到餐廳資料", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        txtName = findViewById(R.id.txtDetailName)
        txtRating = findViewById(R.id.txtDetailRating)
        txtAddress = findViewById(R.id.txtDetailAddress)
        txtPhone = findViewById(R.id.txtDetailPhone)
        txtStatus = findViewById(R.id.txtDetailStatus)

        txtAddress.text = if (restaurantAddress.isNotBlank()) restaurantAddress else "未提供地址"

        val apiKey = BuildConfig.PLACES_API_KEY
        if (apiKey.isNotBlank() && !apiKey.startsWith("DEFAULT_")) {
            if (!Places.isInitialized()) {
                Places.initializeWithNewPlacesApiEnabled(applicationContext, apiKey)
            }
            placesClient = Places.createClient(this)
            loadPlaceDetails(placeId)
        }

        val mapFragment =
            supportFragmentManager.findFragmentById(R.id.mapContainer) as SupportMapFragment
        mapFragment.getMapAsync(this)

        val btnBack = findViewById<Button>(R.id.btnBack)
        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun loadPlaceDetails(placeId: String) {
        val placeFields = listOf(
            Place.Field.ID,
            Place.Field.DISPLAY_NAME,
            Place.Field.FORMATTED_ADDRESS,
            Place.Field.NATIONAL_PHONE_NUMBER,
            Place.Field.RATING,
            Place.Field.USER_RATING_COUNT,
            Place.Field.LOCATION,
            Place.Field.OPENING_HOURS
        )

        val request = FetchPlaceRequest.newInstance(placeId, placeFields)

        placesClient.fetchPlace(request)
            .addOnSuccessListener { response ->
                val place = response.place

                restaurantName = place.displayName ?: ""
                if (restaurantName.isNotBlank()) {
                    txtName.text = restaurantName
                }

                val address = place.formattedAddress ?: restaurantAddress
                if (address.isNotBlank()) {
                    txtAddress.text = address
                    restaurantAddress = address
                }

                val rating = place.rating
                val totalRatings = place.userRatingCount
                if (rating != null) {
                    val countText = if (totalRatings != null) " ($totalRatings 則評價)" else ""
                    txtRating.text = "⭐ $rating $countText"
                    txtRating.visibility = View.VISIBLE
                }

                val phone = place.nationalPhoneNumber
                txtPhone.text = if (!phone.isNullOrBlank()) phone else "未提供電話"

                val openingHours = place.openingHours
                if (openingHours != null && openingHours.weekdayText.isNotEmpty()) {
                    txtStatus.text = formatWeekdayText(openingHours.weekdayText)
                } else {
                    txtStatus.text = "無營業時間資訊"
                }

                place.location?.let { latLng ->
                    targetLatLng = latLng
                    googleMap?.let { map ->
                        showLocationOnMap(map, latLng, restaurantName.ifBlank { restaurantAddress })
                    }
                }
            }
            .addOnFailureListener {
                txtStatus.text = "無法取得完整營業資訊"
            }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        targetLatLng?.let { latLng ->
            showLocationOnMap(map, latLng, restaurantName.ifBlank { restaurantAddress })
            return
        }

        if (restaurantAddress.isBlank()) {
            return
        }

        if (!Geocoder.isPresent()) {
            return
        }

        val geocoder = Geocoder(this, Locale.TAIWAN)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocationName(restaurantAddress, 1) { results ->
                runOnUiThread {
                    val location = results.firstOrNull()
                    if (location != null) {
                        showLocationOnMap(map, LatLng(location.latitude, location.longitude), restaurantAddress)
                    }
                }
            }
        } else {
            Thread {
                @Suppress("DEPRECATION")
                val result = try {
                    geocoder.getFromLocationName(restaurantAddress, 1)?.firstOrNull()
                } catch (e: IOException) {
                    null
                }

                runOnUiThread {
                    if (result != null) {
                        showLocationOnMap(map, LatLng(result.latitude, result.longitude), restaurantAddress)
                    }
                }
            }.start()
        }
    }

    private fun showLocationOnMap(map: GoogleMap, location: LatLng, title: String) {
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

    private fun formatWeekdayText(weekdayText: List<String>): String {
        val daysMap = mapOf(
            "Monday" to "星期一",
            "Tuesday" to "星期二",
            "Wednesday" to "星期三",
            "Thursday" to "星期四",
            "Friday" to "星期五",
            "Saturday" to "星期六",
            "Sunday" to "星期日",
            "Mon" to "星期一",
            "Tue" to "星期二",
            "Wed" to "星期三",
            "Thu" to "星期四",
            "Fri" to "星期五",
            "Sat" to "星期六",
            "Sun" to "星期日"
        )

        return weekdayText.joinToString("\n") { line ->
            var result = line
            daysMap.forEach { (eng, chi) ->
                if (result.startsWith(eng, ignoreCase = true)) {
                    result = result.replaceFirst(eng, chi, ignoreCase = true)
                }
            }
            result.replace("Closed", "公休 / 未營業", ignoreCase = true)
        }
    }
}
