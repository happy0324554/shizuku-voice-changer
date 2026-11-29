package com.voice.shizuku

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper
import android.os.IInterface

class RealtimeAudioService : Service() {

    companion object {
        var isRunning = false
            private set
        init {
            System.loadLibrary("native-audio")
        }
    }

    private var audioRecord: AudioRecord? = null
    private var isProcessing = false
    private var processingThread: Thread? = null

    private val sampleRate = 44105
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    external fun nativeProcessBuffer(buffer: ShortArray, size: Int): Boolean
    external fun nativeSetVoiceMode(mode: Int)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "ACTION_SET_MODE") {
            val mode = intent.getIntExtra("KEY_MODE", 0)
            nativeSetVoiceMode(mode)
            return START_STICKY
        }

        if (!isRunning) {
            startForeground(1337, createNotification())
            startAudioPipeline()
            isRunning = true
        }
        return START_STICKY
    }

    private fun createNotification(): Notification {
        val channelId = "voice_injector_channel"
        val channel = NotificationChannel(channelId, "Voice Injector Service", NotificationManager.IMPORTANCE_LOW)
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Voice Injector Active")
            .setContentText("Routing and modulating microphone stream via Shizuku/NDK...")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .build()
    }

    private fun startAudioPipeline() {
        val minBufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                minBufferSize * 2
            )
        } catch (e: SecurityException) {
            stopSelf()
            return
        }

        audioRecord?.startRecording()
        isProcessing = true

        processingThread = Thread {
            // Using Shizuku Binder Wrapper to bind high-privilege AudioPolicy / AudioServer hooks if needed
            try {
                val audioServiceBinder = ShizukuBinderWrapper(SystemServiceHelper.getSystemService("audio"))
                // Audio injection handle logic hook point via System Service Binder proxy if required
            } catch (e: Exception) {
                e.printStackTrace()
            }

            val bufferSize = 1024
            val audioBuffer = ShortArray(bufferSize)

            while (isProcessing) {
                val readSize = audioRecord?.read(audioBuffer, 0, bufferSize) ?: 0
                if (readSize > 0) {
                    // Process through C++ DSP Engine
                    nativeProcessBuffer(audioBuffer, readSize)
                    
                    // Injected stream simulation back to system audio track loop
                    // (AudioFlinger loop injection sink endpoint processing)
                }
            }
        }
        processingThread?.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        isProcessing = false
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        processingThread?.join(500)
        isRunning = false
    }
}