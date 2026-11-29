package com.example.a7

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.CountDownTimer
import android.os.IBinder
import android.widget.Toast
import androidx.core.content.ContextCompat

class TimerService : Service() {

    private val totalDuration = 25 * 60 * 1000L

    private var timer: CountDownTimer? = null
    private var remainingTime = totalDuration
    private var nextReminderAt = totalDuration - 2 * 60 * 1000L
    private var isTimerRunning = false
    private var screenReceiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_ON && isTimerRunning) {
                showReminder()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        val filter = IntentFilter(Intent.ACTION_SCREEN_ON)
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        screenReceiverRegistered = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                isTimerRunning = false
                timer?.cancel()
                stopSelf()
            }

            else -> startTimer()
        }

        return START_NOT_STICKY
    }

    private fun startTimer() {
        timer?.cancel()

        remainingTime = totalDuration
        nextReminderAt = totalDuration - 2 * 60 * 1000L
        isTimerRunning = true

        timer = object : CountDownTimer(totalDuration, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                remainingTime = millisUntilFinished
                sendTimeUpdate(millisUntilFinished)

                if (remainingTime <= nextReminderAt) {
                    showReminder()
                    nextReminderAt -= 2 * 60 * 1000L
                }
            }

            override fun onFinish() {
                remainingTime = 0L
                isTimerRunning = false
                sendTimeUpdate(0L)

                val finishIntent =
                    Intent(this@TimerService, FinishActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                startActivity(finishIntent)

                stopSelf()
            }
        }.start()
    }

    private fun showReminder() {
        val minutesLeft = (remainingTime + 59_999) / 60_000

        Toast.makeText(
            this,
            "Focus Reminder: $minutesLeft mins remaining!",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun sendTimeUpdate(timeLeft: Long) {
        val update = Intent(ACTION_TIMER_UPDATE).apply {
            setPackage(packageName)
            putExtra(EXTRA_TIME_LEFT, timeLeft)
        }
        sendBroadcast(update)
    }

    override fun onDestroy() {
        isTimerRunning = false
        timer?.cancel()
        timer = null

        if (screenReceiverRegistered) {
            unregisterReceiver(screenReceiver)
            screenReceiverRegistered = false
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_TIMER_UPDATE = "com.example.a7.TIMER_UPDATE"
        const val ACTION_STOP = "com.example.a7.STOP_TIMER"
        const val EXTRA_TIME_LEFT = "time_left"
    }
}