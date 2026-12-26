package com.example.endofterm

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val nameInput = findViewById<EditText>(R.id.etRegisterName)
        val emailInput = findViewById<EditText>(R.id.etRegisterEmail)
        val passwordInput = findViewById<EditText>(R.id.etRegisterPassword)
        val confirmInput = findViewById<EditText>(R.id.etConfirmPassword)
        val createButton = findViewById<Button>(R.id.btnCreateAccount)

        createButton.setOnClickListener {
            val name = nameInput.text.toString().trim()
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            val confirmPassword = confirmInput.text.toString()

            if (name.isBlank() || email.isBlank() ||
                password.isBlank() || confirmPassword.isBlank()
            ) {
                Toast.makeText(this, "請填寫所有欄位", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "電子郵件格式不正確", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.length < 8) {
                Toast.makeText(this, "密碼至少需要 8 個字元", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                Toast.makeText(this, "兩次輸入的密碼不一致", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val date = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.getDefault()
            ).format(Date())

            val saved = DBHelper(this).insertMember(
                email = email,
                password = password,
                name = name,
                date = date
            )

            if (saved) {
                Toast.makeText(this, "註冊成功", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "這個電子郵件可能已註冊", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<Button>(R.id.btnBackToLogin).setOnClickListener {
            finish()
        }
    }
}