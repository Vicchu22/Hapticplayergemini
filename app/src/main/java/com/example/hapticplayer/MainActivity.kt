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
import kotlin.math.hypot

class MainActivity : Activity() {
    private var mediaPlayer: MediaPlayer? = null
    private var visualizer: Visualizer? = null
    private var lastBuzzTime = 0L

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
            text = "Ready! Tap Allow if asked for audio permission."
            textSize = 18f
        }

        val playButton = Button(this).apply {
            text = "Play Song with Bass Haptics"
            setOnClickListener {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
                    statusText.text = "Please allow permission first, then tap Play again."
                    return@setOnClickListener
                }
                releaseAll()
                mediaPlayer = MediaPlayer.create(this@MainActivity, R.raw.test).apply {
                    visualizer = Visualizer(audioSessionId).apply {
                        captureSize = Visualizer.getCaptureSizeRange()[0]
                        setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                            override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, rate: Int) {}
                            override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, rate: Int) {
                                if (fft == null || fft.size < 10) return
                                // Measure low-frequency bass energy
                                var bassEnergy = 0.0
                                for (i in 2..8 step 2) {
                                    bassEnergy += hypot(fft[i].toDouble(), fft[i + 1].toDouble())
                                }
                                val now = System.currentTimeMillis()
                                if (bassEnergy > 90 && now - lastBuzzTime > 85) {
                                    lastBuzzTime = now
                                    val strength = (bassEnergy * 1.4).toInt().coerceIn(40, 255)
                                    vibrator.vibrate(VibrationEffect.createOneShot(45, strength))
                                }
                            }
                        }, Visualizer.getMaxCaptureRate() / 2, false, true)
                        enabled = true
                    }
                    start()
                    statusText.text = "Playing WITH Real-Time Bass Haptics!"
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
