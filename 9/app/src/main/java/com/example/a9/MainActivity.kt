package com.example.a9

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.Request

class MainActivity : AppCompatActivity() {
    private lateinit var btnQuery: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        btnQuery = findViewById(R.id.btnQuery)
        btnQuery.setOnClickListener {
            btnQuery.isEnabled = false
            setRequest()
        }
    }

    private fun setRequest() {
        val apiKey = "a262fc9d0946cf09c19fa27bd4f68866"
        val cities = listOf(
            "臺北市" to "Taipei,TW",
            "新北市" to "New Taipei City,TW",
            "桃園市" to "Taoyuan,TW",
            "新竹市" to "Hsinchu,TW",
            "苗栗縣" to "Miaoli,TW",
            "臺中市" to "Taichung,TW",
            "彰化縣" to "Changhua,TW",
            "南投縣" to "Nantou,TW",
            "雲林縣" to "Yunlin,TW",
            "嘉義市" to "Chiayi,TW",
            "臺南市" to "Tainan,TW",
            "高雄市" to "Kaohsiung,TW",
            "屏東縣" to "Pingtung,TW",
            "宜蘭縣" to "Yilan,TW",
            "花蓮縣" to "Hualien,TW",
            "臺東縣" to "Taitung,TW",
            "基隆市" to "Keelung,TW",
            "澎湖縣" to "Magong,TW",
            "金門縣" to "Jincheng,TW",
            "連江縣" to "Nangan,TW"
        )

        val client = OkHttpClient()
        val weatherResults = mutableListOf<String>()

        Thread {
            try {
                for ((cityName, query) in cities) {
                    val url = "https://api.openweathermap.org/data/2.5/weather?q=$query&appid=$apiKey&units=metric&lang=zh_tw"
                    val req = Request.Builder().url(url).build()
                    val response = client.newCall(req).execute()
                    val json = response.body?.string()
                    if (json != null) {
                        val weatherObj = Gson().fromJson(json, MyObject::class.java)
                        val desc = weatherObj.weather.firstOrNull()?.description ?: "未知"
                        val temp = weatherObj.main.temp
                        weatherResults.add("地區: $cityName, 溫度: ${temp}°C, 天氣: $desc")
                    }
                }
                runOnUiThread {
                    btnQuery.isEnabled = true
                    showDialog(weatherResults)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    btnQuery.isEnabled = true
                    Toast.makeText(
                        this@MainActivity,
                        "查詢失敗：${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }.start()
    }

    private fun showDialog(items: List<String>) {
        AlertDialog.Builder(this@MainActivity)
            .setTitle("台灣主要城市天氣資訊")
            .setItems(items.toTypedArray(), null)
            .setPositiveButton("確定", null)
            .show()
    }
}
