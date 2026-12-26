package com.example.endofterm

import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import android.content.Intent
class ProfileActivity : AppCompatActivity() {

    private var memberEmail = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val txtName = findViewById<TextView>(R.id.txtProfileName)
        val txtEmail = findViewById<TextView>(R.id.txtProfileEmail)
        val txtDate = findViewById<TextView>(R.id.txtProfileDate)

        memberEmail = intent.getStringExtra("member_email").orEmpty()

        findViewById<Button>(R.id.btnProfileBack).setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btnChangePassword).setOnClickListener {
            showChangePasswordDialog()
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            startActivity(intent)
            finish()
        }

        val etFeedback = findViewById<EditText>(R.id.etFeedback)

        findViewById<Button>(R.id.btnSendFeedback).setOnClickListener {
            saveFeedback(etFeedback.text.toString())
        }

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

    private fun showChangePasswordDialog() {
        if (memberEmail.isBlank()) {
            Toast.makeText(this, "請先登入", Toast.LENGTH_SHORT).show()
            return
        }

        val padding =
            (20 * resources.displayMetrics.density).toInt()

        val inputLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, 0, padding, 0)
        }

        val oldPasswordInput = createPasswordInput("目前密碼")
        val newPasswordInput = createPasswordInput("新密碼")
        val confirmPasswordInput = createPasswordInput("再次輸入新密碼")

        inputLayout.addView(oldPasswordInput)
        inputLayout.addView(newPasswordInput)
        inputLayout.addView(confirmPasswordInput)

        val dialog = AlertDialog.Builder(this)
            .setTitle("修改密碼")
            .setView(inputLayout)
            .setNegativeButton("取消", null)
            .setPositiveButton("確認修改", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {
                    val oldPassword =
                        oldPasswordInput.text.toString()
                    val newPassword =
                        newPasswordInput.text.toString()
                    val confirmPassword =
                        confirmPasswordInput.text.toString()

                    if (oldPassword.isBlank() ||
                        newPassword.isBlank() ||
                        confirmPassword.isBlank()
                    ) {
                        Toast.makeText(
                            this,
                            "請填寫所有密碼欄位",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setOnClickListener
                    }

                    if (newPassword != confirmPassword) {
                        Toast.makeText(
                            this,
                            "兩次輸入的新密碼不一致",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setOnClickListener
                    }

                    val dbHelper = DBHelper(this)

                    if (!dbHelper.checkMember(memberEmail, oldPassword)) {
                        Toast.makeText(
                            this,
                            "目前密碼錯誤",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setOnClickListener
                    }

                    val updated =
                        dbHelper.updatePassword(memberEmail, newPassword)

                    if (updated) {
                        Toast.makeText(
                            this,
                            "密碼修改成功",
                            Toast.LENGTH_SHORT
                        ).show()
                        dialog.dismiss()
                    } else {
                        Toast.makeText(
                            this,
                            "密碼修改失敗，請再試一次",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
        }

        dialog.show()
    }

    private fun createPasswordInput(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            isSingleLine = true
            inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
    }
    private fun saveFeedback(rawContent: String) {
        val content = rawContent.trim()

        if (content.isBlank()) {
            Toast.makeText(this, "請先輸入問題或建議", Toast.LENGTH_SHORT).show()
            return
        }

        if (memberEmail.isBlank()) {
            Toast.makeText(this, "請先登入再送出意見", Toast.LENGTH_SHORT).show()
            return
        }

        val saved = DBHelper(this).addFeedback(memberEmail, content)

        if (saved) {
            Toast.makeText(this, "意見已保存在此裝置", Toast.LENGTH_SHORT).show()
            findViewById<EditText>(R.id.etFeedback).text.clear()
        } else {
            Toast.makeText(this, "儲存失敗，請再試一次", Toast.LENGTH_SHORT).show()
        }
    }
}