package com.example.endofterm

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.CircularBounds
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.Pagination
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.libraries.places.api.net.SearchByTextRequest
import java.util.Locale

class HomeActivity : AppCompatActivity() {

    private lateinit var placesClient: PlacesClient
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private lateinit var searchInput: EditText
    private lateinit var categorySpinner: Spinner
    private lateinit var recommendationTitle: TextView
    private lateinit var resultMessage: TextView
    private lateinit var resultList: LinearLayout

    private var memberEmail = ""
    private var pendingQuery = ""

    private var currentPagination: Pagination? = null
    private var loadMoreButton: Button? = null

    private val placeFields = listOf(
        Place.Field.ID,
        Place.Field.DISPLAY_NAME,
        Place.Field.FORMATTED_ADDRESS,
        Place.Field.RATING,
        Place.Field.USER_RATING_COUNT
    )

    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                getCurrentLocationAndSearch(pendingQuery)
            } else {
                performPlaceSearch(pendingQuery, null)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        memberEmail = intent.getStringExtra("member_email").orEmpty()

        searchInput = findViewById(R.id.etSearch)
        categorySpinner = findViewById(R.id.spCategory)
        recommendationTitle = findViewById(R.id.txtRecommendationTitle)
        resultMessage = findViewById(R.id.txtResultMessage)
        resultList = findViewById(R.id.resultList)

        recommendationTitle.text = "我的推薦"
        resultMessage.visibility = View.GONE

        setupCategorySpinner()

        findViewById<Button>(R.id.btnSearch).setOnClickListener {
            searchPlaces()
        }

        findViewById<Button>(R.id.btnProfile).setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java)
            intent.putExtra("member_email", memberEmail)
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnFavorites).setOnClickListener {
            val intent = Intent(this, FavoritesActivity::class.java)
            intent.putExtra("member_email", memberEmail)
            startActivity(intent)
        }

        val apiKey = BuildConfig.PLACES_API_KEY

        if (apiKey.isBlank() || apiKey == "DEFAULT_API_KEY") {
            resultMessage.text =
                "找不到 Google Places API 金鑰，請檢查 Gradle 設定。"
            resultMessage.visibility = View.VISIBLE
            findViewById<Button>(R.id.btnSearch).isEnabled = false
            return
        }

        if (!Places.isInitialized()) {
            Places.initializeWithNewPlacesApiEnabled(
                applicationContext,
                apiKey,
                Locale.TAIWAN
            )
        }

        placesClient = Places.createClient(this)
        fusedLocationClient =
            LocationServices.getFusedLocationProviderClient(this)
    }

    private fun setupCategorySpinner() {
        val categories = listOf(
            "全部類別",
            "拉麵",
            "日式料理",
            "台式料理",
            "中式料理",
            "韓式料理",
            "法國料理",
            "義式料理",
            "泰式料理",
            "美式料理",
            "咖啡甜點"
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categories
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        categorySpinner.adapter = adapter
    }

    private fun searchPlaces() {
        recommendationTitle.text = "我的推薦-搜尋中……"

        resultList.removeAllViews()
        resultMessage.visibility = View.GONE
        loadMoreButton = null
        currentPagination = null

        val keyword = searchInput.text.toString().trim()
        val category = categorySpinner.selectedItem?.toString().orEmpty()

        val query = when {
            category == "全部類別" && keyword.isBlank() -> "美食"
            category == "全部類別" -> keyword
            keyword.isBlank() -> category
            else -> "$keyword $category"
        }

        pendingQuery = query

        val hasLocationPermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (hasLocationPermission) {
            getCurrentLocationAndSearch(query)
        } else {
            locationPermissionLauncher.launch(
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }
    }

    private fun getCurrentLocationAndSearch(query: String) {
        val hasLocationPermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!hasLocationPermission) {
            performPlaceSearch(query, null)
            return
        }

        try {
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                CancellationTokenSource().token
            )
                .addOnSuccessListener { location ->
                    if (location == null) {
                        performPlaceSearch(query, null)
                    } else {
                        val userLocation = LatLng(
                            location.latitude,
                            location.longitude
                        )
                        performPlaceSearch(query, userLocation)
                    }
                }
                .addOnFailureListener {
                    performPlaceSearch(query, null)
                }
        } catch (e: SecurityException) {
            performPlaceSearch(query, null)
        }
    }

    private fun performPlaceSearch(
        query: String,
        userLocation: LatLng?
    ) {
        recommendationTitle.text = "我的推薦-搜尋中……"
        resultList.removeAllViews()
        resultMessage.visibility = View.GONE
        loadMoreButton = null
        currentPagination = null

        val requestBuilder = SearchByTextRequest
            .builder(query, placeFields)
            .setMaxResultCount(10)

        if (userLocation != null) {
            requestBuilder.setLocationBias(
                CircularBounds.newInstance(userLocation, 5000.0)
            )
        }

        placesClient.searchByText(requestBuilder.build())
            .addOnSuccessListener { response ->
                currentPagination = response.pagination
                showPlaces(response.places, append = false)
            }
            .addOnFailureListener { error ->
                recommendationTitle.text = "我的推薦"
                resultMessage.text =
                    "搜尋失敗：${error.localizedMessage ?: "請稍後再試"}"
                resultMessage.visibility = View.VISIBLE
            }
    }

    private fun loadNextPage() {
        val pagination = currentPagination ?: return

        if (!pagination.hasNextPage()) {
            updateLoadMoreButton()
            return
        }

        pagination.setPageSize(10)

        loadMoreButton?.apply {
            isEnabled = false
            text = "載入中……"
        }

        resultMessage.visibility = View.GONE

        pagination.fetchNextPage()
            .addOnSuccessListener { response ->
                currentPagination = response.pagination
                showPlaces(response.places, append = true)
            }
            .addOnFailureListener { error ->
                loadMoreButton?.apply {
                    isEnabled = true
                    text = "載入更多餐廳"
                }

                resultMessage.text =
                    "載入失敗：${error.localizedMessage ?: "請稍後再試"}"
                resultMessage.visibility = View.VISIBLE
            }
    }

    private fun showPlaces(
        places: List<Place>,
        append: Boolean
    ) {

        loadMoreButton?.let { button ->
            resultList.removeView(button)
        }
        loadMoreButton = null

        if (!append) {
            resultList.removeAllViews()
        }

        if (places.isEmpty() && !append) {
            recommendationTitle.text = "我的推薦"
            resultMessage.text = "找不到餐廳，請試試其他關鍵字或類別。"
            resultMessage.visibility = View.VISIBLE
            return
        }

        places.forEach { place ->
            val placeId = place.id
            if (placeId.isNullOrBlank()) {
                return@forEach
            }

            val placeName = place.displayName ?: "未命名餐廳"
            val address = place.formattedAddress ?: "地址未提供"

            val ratingText = place.rating?.let { rating ->
                "⭐ $rating（${place.userRatingCount ?: 0} 則評價）"
            } ?: "尚無評價"

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.LTGRAY)
                }
                isClickable = true
                isFocusable = true
            }

            val nameView = TextView(this).apply {
                text = placeName
                textSize = 18f
                setTextColor(Color.BLACK)
            }

            val addressView = TextView(this).apply {
                text = address
                textSize = 14f
                setTextColor(Color.DKGRAY)
                setPadding(0, dp(6), 0, 0)
            }

            val ratingView = TextView(this).apply {
                text = ratingText
                textSize = 14f
                setTextColor(Color.DKGRAY)
                setPadding(0, dp(6), 0, 0)
            }

            card.addView(nameView)
            card.addView(addressView)
            card.addView(ratingView)

            card.setOnClickListener {
                val intent = Intent(
                    this,
                    RestaurantDetailActivity::class.java
                ).apply {
                    putExtra("place_id", placeId)
                    putExtra("name", placeName)
                    putExtra("address", address)
                    putExtra("member_email", memberEmail)
                }

                startActivity(intent)
            }

            val cardParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }

            resultList.addView(card, cardParams)
        }

        recommendationTitle.text = "我的推薦"
        resultMessage.visibility = View.GONE

        updateLoadMoreButton()
    }

    private fun updateLoadMoreButton() {
        val pagination = currentPagination

        if (pagination == null || !pagination.hasNextPage()) {
            loadMoreButton?.let { button ->
                resultList.removeView(button)
            }
            loadMoreButton = null
            return
        }

        val button = Button(this).apply {
            text = "載入更多餐廳"
            setOnClickListener {
                loadNextPage()
            }
        }

        val buttonParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(8)
            bottomMargin = dp(16)
        }

        loadMoreButton = button
        resultList.addView(button, buttonParams)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}