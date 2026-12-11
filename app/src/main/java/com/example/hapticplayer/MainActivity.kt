package com.example.hapticplayer

import android.app.Activity
import android.media.MediaPlayer
import android.media.audiofx.HapticGenerator
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private var mediaPlayer: MediaPlayer? = null
    private var hapticGenerator: HapticGenerator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val statusText = TextView(this).apply {
            text = "Ready. Supported: ${Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && HapticGenerator.isAvailable()}"
            textSize = 18f
        }
        val playButton = Button(this).apply {
            text = "Play Song with Haptics"
            setOnClickListener {
                hapticGenerator?.release()
                mediaPlayer?.release()
                mediaPlayer = MediaPlayer.create(this@MainActivity, R.raw.test).apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && HapticGenerator.isAvailable()) {
                        hapticGenerator = HapticGenerator.create(audioSessionId).apply { enabled = true }
                        statusText.text = "Playing WITH Haptics!"
                    } else {
                        statusText.text = "Playing audio ONLY (Not supported on this ROM)"
                    }
                    start()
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

    override fun onDestroy() {
        hapticGenerator?.release()
        mediaPlayer?.release()
        super.onDestroy()
    }
}
