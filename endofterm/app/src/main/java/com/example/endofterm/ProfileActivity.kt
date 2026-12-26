package com.example.endofterm

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val txtName = findViewById<TextView>(R.id.txtProfileName)
        val txtEmail = findViewById<TextView>(R.id.txtProfileEmail)
        val txtDate = findViewById<TextView>(R.id.txtProfileDate)

        findViewById<Button>(R.id.btnProfileBack).setOnClickListener {
            finish()
        }

        val memberEmail = intent.getStringExtra("member_email").orEmpty()

        if (memberEmail.isBlank()) {
            txtName.text = "尚未登入"
            txtEmail.text = "—"
            txtDate.text = "—"
            return
        }

        val member = DBHelper(this).getMemberByEmail(memberEmail)

        if (member == null) {
            txtName.text = "找不到會員資料"
            txtEmail.text = memberEmail
            txtDate.text = "—"
            return
        }

        txtName.text = member.memberName
        txtEmail.text = member.email
        txtDate.text = member.registerDate
    }
}