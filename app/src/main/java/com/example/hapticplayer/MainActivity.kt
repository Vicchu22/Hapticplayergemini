package com.example.hapticplayer

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.audiofx.Visualizer
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

class MainActivity : Activity() {
    private var mediaPlayer: MediaPlayer? = null
    private var visualizer: Visualizer? = null
    private var prevEnergy = 0.0
    private var lastHitTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }

        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        val statusText = TextView(this).apply {
            text = "Full-Spectrum LRA Haptics Ready"
            textSize = 18f
        }

        val playButton = Button(this).apply {
            text = "Play Song (Crisp Full-Spectrum)"
            setOnClickListener {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
                    return@setOnClickListener
                }
                releaseAll()
                mediaPlayer = MediaPlayer.create(this@MainActivity, R.raw.test).apply {
                    visualizer = Visualizer(audioSessionId).apply {
                        captureSize = Visualizer.getCaptureSizeRange()[1]
                        setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                            override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, rate: Int) {
                                if (waveform == null) return
                                // Calculate RMS loudness across ALL instruments
                                var sum = 0.0
                                for (b in waveform) {
                                    val sample = (b.toInt() and 0xFF) - 128
                                    sum += sample * sample
                                }
                                val rms = sqrt(sum / waveform.size)
                                val delta = rms - prevEnergy
                                prevEnergy = rms

                                val now = System.currentTimeMillis()
                                // 1. Sharp transient hit (kick, snare, pluck) -> crisp 14ms LRA tap
                                if (delta > 6.5 && now - lastHitTime > 55) {
                                    lastHitTime = now
                                    val hitAmp = (rms * 3.8).toInt().coerceIn(80, 255)
                                    vibrator.vibrate(VibrationEffect.createOneShot(14, hitAmp))
                                } else if (rms > 18.0 && now - lastHitTime > 35) {
                                    // 2. Subtle continuous body texture following melody/vocals
                                    val bodyAmp = ((rms - 15.0) * 1.6).toInt().coerceIn(15, 95)
                                    vibrator.vibrate(VibrationEffect.createOneShot(18, bodyAmp))
                                }
                            }
                            override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, rate: Int) {}
                        }, Visualizer.getMaxCaptureRate(), true, false)
                        enabled = true
                    }
                    start()
                    statusText.text = "Playing Full-Spectrum LRA Haptics"
                }
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(60, 120, 60, 60)
            addView(statusText)
            addView(playButton)
        }
        setContentView(layout)
    }

    private fun releaseAll() {
        visualizer?.release()
        visualizer = null
        mediaPlayer?.release()
        mediaPlayer = null
    }

    override fun onDestroy() {
        releaseAll()
        super.onDestroy()
    }
}
