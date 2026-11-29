package com.example.a7

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var timerText: TextView
    private lateinit var statusText: TextView

    private val timerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == TimerService.ACTION_TIMER_UPDATE) {
                val timeLeft = intent.getLongExtra(
                    TimerService.EXTRA_TIME_LEFT,
                    25 * 60 * 1000L
                )
                showTime(timeLeft)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val density = resources.displayMetrics.density
            val padding20dp = (20 * density).toInt()

            view.setPadding(
                systemBars.left + padding20dp,
                systemBars.top + padding20dp,
                systemBars.right + padding20dp,
                systemBars.bottom + padding20dp
            )
            insets
        }

        timerText = findViewById(R.id.timerText)
        statusText = findViewById(R.id.statusText)

        findViewById<Button>(R.id.button1).setOnClickListener {
            statusText.text = "Focusing..."
            statusText.setTextColor(Color.parseColor("#F44336"))

            startService(Intent(this, TimerService::class.java))
        }

        findViewById<Button>(R.id.button2).setOnClickListener {
            val stopIntent = Intent(this, TimerService::class.java).apply {
                action = TimerService.ACTION_STOP
            }
            startService(stopIntent)

            timerText.text = "25:00"
            statusText.text = "Reader to Focus"
            statusText.setTextColor(Color.parseColor("#00C853"))
        }
    }

    override fun onResume() {
        super.onResume()

        // 從 FinishActivity 返回首頁時重設狀態
        statusText.text = "Reader to Focus"
        statusText.setTextColor(Color.parseColor("#00C853"))
        timerText.text = "25:00"
    }

    override fun onStart() {
        super.onStart()

        val filter = IntentFilter(TimerService.ACTION_TIMER_UPDATE)
        ContextCompat.registerReceiver(
            this,
            timerReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStop() {
        unregisterReceiver(timerReceiver)
        super.onStop()
    }

    private fun showTime(timeLeft: Long) {
        val totalSeconds = timeLeft / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        timerText.text = String.format("%02d:%02d", minutes, seconds)
    }
}