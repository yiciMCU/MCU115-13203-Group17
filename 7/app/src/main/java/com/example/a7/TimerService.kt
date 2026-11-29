package com.example.a7

import android.app.Service
import android.content.Intent
import android.os.CountDownTimer
import android.os.IBinder

class TimerService : Service() {

    private var timer: CountDownTimer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                timer?.cancel()
                stopSelf()
            }

            else -> startTimer()
        }

        return START_NOT_STICKY
    }

    private fun startTimer() {
        // 避免重複啟動時同時跑多個倒數
        timer?.cancel()

        timer = object : CountDownTimer(25 * 60 * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                sendTimeUpdate(millisUntilFinished)
            }

            override fun onFinish() {
                sendTimeUpdate(0L)

                val finishIntent = Intent(this@TimerService, FinishActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(finishIntent)

                stopSelf()
            }
        }.start()
    }

    private fun sendTimeUpdate(timeLeft: Long) {
        val update = Intent(ACTION_TIMER_UPDATE).apply {
            setPackage(packageName)
            putExtra(EXTRA_TIME_LEFT, timeLeft)
        }
        sendBroadcast(update)
    }

    override fun onDestroy() {
        timer?.cancel()
        timer = null
        super.onDestroy()
    }


    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_TIMER_UPDATE = "com.example.yourapp.TIMER_UPDATE"
        const val ACTION_STOP = "com.example.yourapp.STOP_TIMER"
        const val EXTRA_TIME_LEFT = "time_left"
    }
}