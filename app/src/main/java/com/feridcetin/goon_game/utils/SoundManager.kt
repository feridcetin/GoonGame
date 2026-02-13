package com.feridcetin.goon_game.utils

import android.R.attr.start
import android.content.Context
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import com.feridcetin.goon_game.R
import kotlinx.coroutines.NonCancellable.start

class SoundManager(private val context: Context) {

    private var soundPool: SoundPool? = null
    private val soundMap = mutableMapOf<Int, Int>()
    private var backgroundPlayer: MediaPlayer? = null

    var isSoundEnabled = true
        set(value) {
            field = value
            if (!value) {
                stopBackgroundMusic()
            }
        }

    private var volume = 0.8f

    init {
        // SoundPool oluştur (API 21+)
        soundPool = SoundPool.Builder()
            .setMaxStreams(5)
            .build()

        // Sesleri yükle (raw klasöründen)
        loadSounds()
    }

    private fun loadSounds() {
        // Örnek: R.raw.select, R.raw.move, vb.
        // soundMap[SELECT] = soundPool?.load(context, R.raw.select, 1) ?: 0
    }

    fun setVolume(vol: Float) {
        volume = vol.coerceIn(0f, 1f)
        backgroundPlayer?.setVolume(volume, volume)
    }

    fun playSelectSound() {
        if (isSoundEnabled) playSound(SELECT)
    }

    fun playMoveSound() {
        if (isSoundEnabled) playSound(MOVE)
    }

    fun playPushSound() {
        if (isSoundEnabled) playSound(PUSH)
    }

    fun playCaptureSound() {
        if (isSoundEnabled) playSound(CAPTURE)
    }

    fun playClickSound() {
        if (isSoundEnabled) playSound(CLICK)
    }

    fun playWinSound() {
        if (isSoundEnabled) {
            // Uzun ses için MediaPlayer
            backgroundPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
            backgroundPlayer = MediaPlayer.create(context, R.raw.win).apply {
                setVolume(volume, volume)
                start()
            }
        }
    }

    fun playLoseSound() {
        if (isSoundEnabled) {
            backgroundPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
            backgroundPlayer = MediaPlayer.create(context, R.raw.lose).apply {
                setVolume(volume, volume)
                start()
            }
        }
    }

    fun startBackgroundMusic() {
      /*  if (isSoundEnabled && backgroundPlayer?.isPlaying != true) {
            backgroundPlayer = MediaPlayer.create(context, R.raw.background).apply {
                isLooping = true
                setVolume(volume * 0.3f, volume * 0.3f)
                start()
            }
        }*/
    }

    fun pauseBackgroundMusic() {
        backgroundPlayer?.pause()
    }

    fun stopBackgroundMusic() {
        backgroundPlayer?.stop()
    }

    private fun playSound(soundId: Int) {
        soundPool?.play(soundMap[soundId] ?: 0, volume, volume, 1, 0, 1f)
    }

    fun dispose() {
        soundPool?.release()
        soundPool = null
        backgroundPlayer?.release()
        backgroundPlayer = null
    }

    companion object {
        const val SELECT = 1
        const val MOVE = 2
        const val PUSH = 3
        const val CAPTURE = 4
        const val CLICK = 5
    }
}