package com.example.weekfiveassignment

import android.app.Application
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

class WorkViewModel(application: Application) : AndroidViewModel(application) {
    private var handlerThread: HandlerThread? = null
    private var worker: Handler? = null
    private var mediaPlayer: MediaPlayer? = null

    private val _progress = MutableLiveData(0)
    val progress: LiveData<Int> = _progress

    private val _status = MutableLiveData("Idle")
    val status: LiveData<String> = _status

    @Volatile
    private var running = false

    private fun playMusic() {
        stopMusic()
        try {
            val afd = getApplication<Application>().resources.openRawResourceFd(R.raw.background_music)
            if (afd != null) {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    setVolume(1.0f, 1.0f)
                    prepare()
                    isLooping = true
                    start()
                }
                Log.d("WorkViewModel", "Background music started.")
            } else {
                Log.e("WorkViewModel", "openRawResourceFd returned null.")
            }
        } catch (e: Exception) {
            Log.e("WorkViewModel", "Error playing music", e)
        }
    }

    private fun stopMusic() {
        mediaPlayer?.let {
            try {
                if (it.isPlaying) {
                    it.stop()
                }
            } catch (e: Exception) {
                Log.e("WorkViewModel", "Error stopping music", e)
            } finally {
                it.release()
            }
        }
        mediaPlayer = null
    }

    fun start() {
        if (running) return
        running = true

        if ((handlerThread == null) || (handlerThread?.isAlive == false)) {
            handlerThread = HandlerThread("VM-Work").apply { start() }
            worker = Handler(handlerThread!!.looper)
        }

        _status.postValue("Preparing")
        _progress.postValue(0)

        playMusic()

        worker?.post {
            try {
                // 準備階段
                repeat(15) {
                    if (!running) {
                        _status.postValue("Cancelled")
                        return@post
                    }
                    Thread.sleep(100)
                }

                if (!running) {
                    _status.postValue("Cancelled")
                    return@post
                }

                // 背景工作階段
                _status.postValue("Work")
                for (i in 1..100) {
                    if (!running) {
                        _status.postValue("Cancelled")
                        return@post
                    }
                    Thread.sleep(80)
                    _progress.postValue(i)
                }

                if (running) {
                    _status.postValue("背景工作結束")
                } else {
                    _status.postValue("Cancelled")
                }
            } catch (_: InterruptedException) {
                _status.postValue("Cancelled")
            } finally {
                running = false
                stopMusic()
            }
        }
    }

    fun cancel() {
        if (running) {
            running = false
            _status.postValue("Cancelled")
            stopMusic()
        }
    }

    override fun onCleared() {
        running = false
        stopMusic()
        handlerThread?.quitSafely()
        super.onCleared()
    }
}
