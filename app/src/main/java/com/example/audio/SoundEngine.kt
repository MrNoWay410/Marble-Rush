package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural PCM sound effects engine for Marble Rush.
 * Synthesizes crisp arcade waveforms offline with zero external audio assets.
 */
class SoundEngine {
  private val sampleRate = 22050
  private val executor = Executors.newSingleThreadExecutor()

  @Volatile var isEnabled: Boolean = true
  @Volatile private var lastClinkMs: Long = 0L
  @Volatile private var lastBoostMs: Long = 0L
  @Volatile private var lastBombMs: Long = 0L

  private var beepLow: ShortArray = ShortArray(0)
  private var beepGo: ShortArray = ShortArray(0)
  private var gateDrop: ShortArray = ShortArray(0)
  private var pegClinkHigh: ShortArray = ShortArray(0)
  private var pegClinkMid: ShortArray = ShortArray(0)
  private var boostWhoosh: ShortArray = ShortArray(0)
  private var bombBoom: ShortArray = ShortArray(0)
  private var trackShift: ShortArray = ShortArray(0)
  private var winFanfare: ShortArray = ShortArray(0)
  private var loseTone: ShortArray = ShortArray(0)
  private var coinTick: ShortArray = ShortArray(0)
  private var chipSelect: ShortArray = ShortArray(0)

  @Volatile private var ready = false

  init {
    executor.execute {
      try {
        beepLow = synthTone(freqStart = 580.0, freqEnd = 580.0, durationMs = 110, volume = 0.42f, harmonic = 0.25f)
        beepGo = synthChord(freqs = doubleArrayOf(880.0, 1108.7, 1318.5), durationMs = 280, volume = 0.48f)
        gateDrop = synthGateDrop()
        pegClinkHigh = synthClink(1480.0, 0.16f)
        pegClinkMid = synthClink(1080.0, 0.15f)
        boostWhoosh = synthBoostWhoosh()
        bombBoom = synthBombExplosion()
        trackShift = synthTrackShift()
        winFanfare = synthWinFanfare()
        loseTone = synthLoseTone()
        coinTick = synthTone(freqStart = 1280.0, freqEnd = 1640.0, durationMs = 45, volume = 0.22f, harmonic = 0.15f)
        chipSelect = synthTone(freqStart = 760.0, freqEnd = 980.0, durationMs = 60, volume = 0.26f, harmonic = 0.2f)
        ready = true
      } catch (t: Throwable) {
        Log.w("SoundEngine", "Failed to initialize synth buffers", t)
      }
    }
  }

  fun playCountdownBeep(isGo: Boolean) {
    if (!isEnabled) return
    playPcm(if (isGo) beepGo else beepLow)
  }

  fun playGateDrop() {
    if (!isEnabled) return
    playPcm(gateDrop)
  }

  fun playPegClink() {
    if (!isEnabled) return
    val now = System.currentTimeMillis()
    if (now - lastClinkMs < 55L) return
    lastClinkMs = now
    playPcm(if (Random.nextBoolean()) pegClinkHigh else pegClinkMid)
  }

  fun playBoost() {
    if (!isEnabled) return
    val now = System.currentTimeMillis()
    if (now - lastBoostMs < 110L) return
    lastBoostMs = now
    playPcm(boostWhoosh)
  }

  fun playBomb() {
    if (!isEnabled) return
    val now = System.currentTimeMillis()
    if (now - lastBombMs < 130L) return
    lastBombMs = now
    playPcm(bombBoom)
  }

  fun playTrackShift() {
    if (!isEnabled) return
    playPcm(trackShift)
  }

  fun playWinFanfare() {
    if (!isEnabled) return
    playPcm(winFanfare)
  }

  fun playLoseTone() {
    if (!isEnabled) return
    playPcm(loseTone)
  }

  fun playCoinTick() {
    if (!isEnabled) return
    playPcm(coinTick)
  }

  fun playChipSelect() {
    if (!isEnabled) return
    playPcm(chipSelect)
  }

  private fun playPcm(pcm: ShortArray) {
    if (!ready || pcm.isEmpty()) return
    executor.execute {
      try {
        val byteSize = pcm.size * 2
        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(byteSize)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

        track.write(pcm, 0, pcm.size)
        track.setNotificationMarkerPosition(pcm.size)
        track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
          override fun onMarkerReached(t: AudioTrack?) {
            try {
              t?.stop()
              t?.release()
            } catch (_: Throwable) {}
          }

          override fun onPeriodicNotification(t: AudioTrack?) {}
        })
        track.play()
      } catch (_: Throwable) {
        // Silently ignore on headless environments without audio sink
      }
    }
  }

  private fun synthTone(
    freqStart: Double,
    freqEnd: Double,
    durationMs: Int,
    volume: Float,
    harmonic: Float,
  ): ShortArray {
    val count = (sampleRate * durationMs) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = freqStart + (freqEnd - freqStart) * t
      phase += 2.0 * PI * freq / sampleRate
      val env = when {
        t < 0.05 -> t / 0.05
        else -> exp(-4.2 * (t - 0.05))
      }
      val sample = sin(phase) + harmonic * sin(phase * 2.0)
      out[i] = (sample * env * volume * Short.MAX_VALUE / (1.0 + harmonic)).toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthChord(freqs: DoubleArray, durationMs: Int, volume: Float): ShortArray {
    val count = (sampleRate * durationMs) / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val env = if (t < 0.04) t / 0.04 else exp(-3.2 * (t - 0.04))
      var sum = 0.0
      for (f in freqs) {
        sum += sin(2.0 * PI * f * i / sampleRate)
      }
      sum /= freqs.size
      out[i] = (sum * env * volume * Short.MAX_VALUE).toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthClink(baseFreq: Double, volume: Float): ShortArray {
    val count = (sampleRate * 72) / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val env = exp(-12.0 * t)
      val s = 0.65 * sin(2.0 * PI * baseFreq * i / sampleRate) +
        0.35 * sin(2.0 * PI * baseFreq * 2.13 * i / sampleRate)
      out[i] = (s * env * volume * Short.MAX_VALUE).toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthGateDrop(): ShortArray {
    val count = (sampleRate * 210) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    val rng = Random(42)
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = 340.0 * exp(-2.4 * t) + 75.0
      phase += 2.0 * PI * freq / sampleRate
      val env = exp(-4.8 * t)
      val click = if (t < 0.08) (rng.nextDouble() * 2.0 - 1.0) * 0.45 else 0.0
      val s = 0.75 * sin(phase) + click
      out[i] = (s * env * 0.48 * Short.MAX_VALUE).toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthBoostWhoosh(): ShortArray {
    val count = (sampleRate * 220) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = 260.0 + 1350.0 * t * t
      phase += 2.0 * PI * freq / sampleRate
      val env = sin(t * PI)
      val s = 0.7 * sin(phase) + 0.3 * sin(phase * 1.5)
      out[i] = (s * env * 0.38 * Short.MAX_VALUE).toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthBombExplosion(): ShortArray {
    val count = (sampleRate * 360) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    var noiseLP = 0.0
    val rng = Random(1337)
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = 145.0 * exp(-4.5 * t) + 32.0
      phase += 2.0 * PI * freq / sampleRate
      val rawNoise = rng.nextDouble() * 2.0 - 1.0
      // Simple low-pass filter sweep for punchy rumble
      val alpha = (0.35 * (1.0 - t * 0.7)).coerceIn(0.05, 0.35)
      noiseLP += alpha * (rawNoise - noiseLP)
      val env = exp(-4.1 * t)
      val punch = sin(phase) * 0.65 + noiseLP * 0.9
      out[i] = (punch * env * 0.58 * Short.MAX_VALUE).toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthTrackShift(): ShortArray {
    val count = (sampleRate * 360) / 1000
    val out = ShortArray(count)
    var phase1 = 0.0
    var phase2 = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val mod = sin(2.0 * PI * 14.0 * t) * 45.0
      val f1 = 290.0 + 480.0 * t + mod
      val f2 = f1 * 1.498
      phase1 += 2.0 * PI * f1 / sampleRate
      phase2 += 2.0 * PI * f2 / sampleRate
      val env = sin(t * PI)
      val s = 0.55 * sin(phase1) + 0.45 * sin(phase2)
      out[i] = (s * env * 0.36 * Short.MAX_VALUE).toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthWinFanfare(): ShortArray {
    val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
    val noteSamples = (sampleRate * 95) / 1000
    val tailSamples = (sampleRate * 340) / 1000
    val out = ShortArray(notes.size * noteSamples + tailSamples)
    for ((idx, freq) in notes.withIndex()) {
      val start = idx * noteSamples
      val len = if (idx == notes.lastIndex) noteSamples + tailSamples else noteSamples + 600
      for (j in 0 until len) {
        val pos = start + j
        if (pos >= out.size) break
        val t = j.toDouble() / len
        val env = if (t < 0.05) t / 0.05 else exp(-3.4 * (t - 0.05))
        val s = 0.72 * sin(2.0 * PI * freq * j / sampleRate) +
          0.28 * sin(2.0 * PI * freq * 2.0 * j / sampleRate)
        val mixed = out[pos] + (s * env * 0.35 * Short.MAX_VALUE).toInt()
        out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
    }
    return out
  }

  private fun synthLoseTone(): ShortArray {
    val notes = doubleArrayOf(349.23, 311.13, 261.63)
    val noteSamples = (sampleRate * 145) / 1000
    val out = ShortArray(notes.size * noteSamples + 2200)
    for ((idx, freq) in notes.withIndex()) {
      val start = idx * noteSamples
      val len = noteSamples + 900
      for (j in 0 until len) {
        val pos = start + j
        if (pos >= out.size) break
        val t = j.toDouble() / len
        val env = if (t < 0.06) t / 0.06 else exp(-3.0 * (t - 0.06))
        val s = 0.8 * sin(2.0 * PI * freq * j / sampleRate)
        val mixed = out[pos] + (s * env * 0.32 * Short.MAX_VALUE).toInt()
        out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
    }
    return out
  }

  fun release() {
    executor.shutdownNow()
  }
}
