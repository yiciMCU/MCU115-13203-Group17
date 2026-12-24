package com.example.endofterm

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val email = intent.getStringExtra("member_email")
        val member = email?.let { DBHelper(this).getMemberByEmail(it) }

        val welcome = findViewById<TextView>(R.id.txtWelcome)
        welcome.text = member?.let {
            "${it.memberName}，今天想吃點什麼？"
        } ?: "今天想吃點什麼？"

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

        findViewById<Spinner>(R.id.spCategory).adapter = adapter
    }
}