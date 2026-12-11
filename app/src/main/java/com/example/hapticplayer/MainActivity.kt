package com.example.hapticplayer

import android.app.Activity
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private var audioTrack: AudioTrack? = null
    @Volatile private var isPlaying = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val hapticChannelsSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            AudioTrack.isDirectPlaybackSupported(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(44100)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO or AudioFormat.CHANNEL_OUT_HAPTIC_A)
                    .build(),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
        } else false

        val statusText = TextView(this).apply {
            text = "Native Haptic Channel Supported: $hapticChannelsSupported"
            textSize = 18f
        }

        val playButton = Button(this).apply {
            text = "Play Native Audio-Coupled Haptics"
            setOnClickListener {
                stopPlayback()
                playHapticWav(statusText)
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

    private fun playHapticWav(statusText: TextView) {
        isPlaying = true
        thread {
            try {
                val inputStream = resources.openRawResource(R.raw.haptic_test)
                val header = ByteArray(44)
                inputStream.read(header)
                val sampleRate = ByteBuffer.wrap(header, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int

                val channelMask = AudioFormat.CHANNEL_OUT_STEREO or AudioFormat.CHANNEL_OUT_HAPTIC_A
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    channelMask,
                    AudioFormat.ENCODING_PCM_16BIT
                )

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(channelMask)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack = track
                track.play()
                runOnUiThread { statusText.text = "Streaming 3-Channel Audio + Haptics ($sampleRate Hz)" }

                val buffer = ByteArray(minBuf)
                while (isPlaying) {
                    val read = inputStream.read(buffer)
                    if (read <= 0) break
                    track.write(buffer, 0, read)
                }
                inputStream.close()
            } catch (e: Exception) {
                runOnUiThread { statusText.text = "Error: ${e.message}" }
            }
        }
    }

    private fun stopPlayback() {
        isPlaying = false
        audioTrack?.stop()
        audioTrack?.release()
        audioTrack = null
    }

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }
}
