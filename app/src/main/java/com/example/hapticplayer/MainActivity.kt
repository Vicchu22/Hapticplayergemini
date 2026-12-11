package com.example.hapticplayer

import android.app.Activity
import android.content.Context
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        val statusText = TextView(this).apply {
            text = "Continuous LRA Waveform Ready (Amplitude Control: ${vibrator?.hasAmplitudeControl()})"
            textSize = 18f
        }

        val playButton = Button(this).apply {
            text = "Play Song with Continuous Haptics"
            setOnClickListener {
                stopAll()
                val rawAmps = resources.openRawResource(R.raw.haptic_curve).readBytes()
                val timings = LongArray(rawAmps.size) { 10L }
                val amplitudes = IntArray(rawAmps.size) { rawAmps[it].toInt() and 0xFF }

                val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                mediaPlayer = MediaPlayer.create(this@MainActivity, R.raw.song).apply {
                    start()
                    vibrator?.vibrate(effect)
                }
                statusText.text = "Playing Continuous 10ms LRA Waveform!"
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

    private fun stopAll() {
        vibrator?.cancel()
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
    }

    override fun onDestroy() {
        stopAll()
        super.onDestroy()
    }
}
