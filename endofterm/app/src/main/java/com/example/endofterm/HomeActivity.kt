package com.example.endofterm

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.libraries.places.api.net.SearchByTextRequest
import java.util.Locale

class HomeActivity : AppCompatActivity() {

    private lateinit var placesClient: PlacesClient
    private lateinit var searchInput: EditText
    private lateinit var categorySpinner: Spinner
    private lateinit var resultMessage: TextView
    private lateinit var resultList: LinearLayout
    private var memberEmail = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        memberEmail = intent.getStringExtra("member_email").orEmpty()

        searchInput = findViewById(R.id.etSearch)
        categorySpinner = findViewById(R.id.spCategory)
        resultMessage = findViewById(R.id.txtResultMessage)
        resultList = findViewById(R.id.resultList)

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

        val searchButton = findViewById<Button>(R.id.btnSearch)
        findViewById<Button>(R.id.btnFavorites).setOnClickListener {
            val favoritesIntent = Intent(this, FavoritesActivity::class.java)
            favoritesIntent.putExtra("member_email", memberEmail)
            startActivity(favoritesIntent)
        }
        val apiKey = BuildConfig.PLACES_API_KEY

        if (apiKey.isBlank() || apiKey.startsWith("DEFAULT_")) {
            resultMessage.text = "請先在 secrets.properties 設定 Google Maps 金鑰"
            resultMessage.visibility = View.VISIBLE
            searchButton.isEnabled = false
            return
        }

        Places.initializeWithNewPlacesApiEnabled(
            applicationContext,
            apiKey,
            Locale.TAIWAN
        )
        placesClient = Places.createClient(this)

        resultMessage.text = "輸入料理或地區名稱後按搜尋"
        resultMessage.visibility = View.VISIBLE

        searchButton.setOnClickListener {
            searchPlaces()
        }
    }

    private fun searchPlaces() {
        val keyword = searchInput.text.toString().trim()
        val category = categorySpinner.selectedItem.toString()

        if (keyword.isBlank() && category == "全部類別") {
            resultMessage.text = "請輸入餐廳、料理或地區名稱"
            resultMessage.visibility = View.VISIBLE
            return
        }

        val queryParts = mutableListOf<String>()

        if (keyword.isNotBlank()) {
            queryParts.add(keyword)
        }

        if (category != "全部類別") {
            queryParts.add(category)
        }

        queryParts.add("餐廳")
        val query = queryParts.joinToString(" ")

        resultList.removeAllViews()
        resultMessage.text = "搜尋中…"
        resultMessage.visibility = View.VISIBLE

        val request = SearchByTextRequest.builder(
            query,
            listOf(
                Place.Field.ID,
                Place.Field.DISPLAY_NAME,
                Place.Field.FORMATTED_ADDRESS
            )
        )
            .setMaxResultCount(10)
            .build()

        placesClient.searchByText(request)
            .addOnSuccessListener { response ->
                showPlaces(response.places)
            }
            .addOnFailureListener { error ->
                resultMessage.text =
                    "搜尋失敗：${error.localizedMessage ?: "請檢查網路或金鑰設定"}"
                resultMessage.visibility = View.VISIBLE
            }
    }

    private fun showPlaces(places: List<Place>) {
        resultList.removeAllViews()

        if (places.isEmpty()) {
            resultMessage.text = "找不到結果，試試其他關鍵字或地區。"
            resultMessage.visibility = View.VISIBLE
            return
        }

        resultMessage.visibility = View.GONE

        places.forEach { place ->
            val name = place.displayName ?: "餐廳名稱未提供"
            val address = place.formattedAddress ?: "地址未提供"

            val card = TextView(this).apply {
                text = "$name\n$address"
                textSize = 16f
                setTextColor(Color.parseColor("#654321"))
                setPadding(dp(18), dp(18), dp(18), dp(18))
                setBackgroundResource(R.drawable.bg_recommend_card)
                elevation = dp(3).toFloat()
            }

            card.setOnClickListener {
                openRestaurantDetails(place)
            }

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }

            resultList.addView(card, params)
        }
    }

    private fun openRestaurantDetails(place: Place) {
        val placeId = place.id

        if (placeId.isNullOrBlank()) {
            Toast.makeText(this, "找不到餐廳資料", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(this, RestaurantDetailActivity::class.java)
        intent.putExtra("place_id", placeId)
        intent.putExtra("address", place.formattedAddress.orEmpty())
        intent.putExtra("name", place.displayName.orEmpty())
        intent.putExtra("member_email", memberEmail)
        startActivity(intent)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}