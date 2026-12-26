package com.example.endofterm

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class FavoritesActivity : AppCompatActivity() {

    private var memberEmail = ""
    private lateinit var favoriteList: LinearLayout
    private lateinit var favoritesMessage: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorites)

        memberEmail = intent.getStringExtra("member_email").orEmpty()
        favoriteList = findViewById(R.id.favoriteList)
        favoritesMessage = findViewById(R.id.txtFavoritesMessage)

        findViewById<Button>(R.id.btnBackFavorites).setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        loadFavorites()
    }

    private fun loadFavorites() {
        favoriteList.removeAllViews()

        if (memberEmail.isBlank()) {
            favoritesMessage.text = "請先登入後使用我的收藏。"
            favoritesMessage.visibility = View.VISIBLE
            return
        }

        val favorites = DBHelper(this).getFavorites(memberEmail)

        if (favorites.isEmpty()) {
            favoritesMessage.text = "目前還沒有收藏餐廳。"
            favoritesMessage.visibility = View.VISIBLE
            return
        }

        favoritesMessage.visibility = View.GONE

        favorites.forEach { favorite ->
            val card = TextView(this).apply {
                text = "${favorite.restaurantName}\n${favorite.address}"
                textSize = 16f
                setTextColor(Color.parseColor("#654321"))
                setPadding(dp(18), dp(18), dp(18), dp(18))
                setBackgroundResource(R.drawable.bg_recommend_card)
                elevation = dp(3).toFloat()
                isClickable = true
                isFocusable = true
            }

            card.setOnClickListener {
                val intent = Intent(this, RestaurantDetailActivity::class.java)
                intent.putExtra("place_id", favorite.placeId)
                intent.putExtra("name", favorite.restaurantName)
                intent.putExtra("address", favorite.address)
                intent.putExtra("member_email", memberEmail)
                startActivity(intent)
            }

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }

            favoriteList.addView(card, params)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}