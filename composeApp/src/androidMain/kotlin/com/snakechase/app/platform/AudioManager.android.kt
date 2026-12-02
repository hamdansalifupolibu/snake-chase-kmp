package com.snakechase.app.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.snakechase.app.domain.model.SoundId

/** Android: SoundPool for effects, MediaPlayer for music, all from [SoundBank]'s files. */
actual class AudioManager(private val context: Context) {
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_GAME)
                .build(),
        )
        .build()
    private val loaded = mutableMapOf<String, Int>()
    private var bgmPlayer: MediaPlayer? = null
    private var bgmFile: String? = null
    private var sfxVol = 1.0f
    private var bgmVol = 0.75f
    private var isMuted = false

    init {
        SoundBank.sfxFiles.forEach { file -> runCatching { loaded[file] = soundPool.load(context.assets.openFd(assetPath(file)), 1) } }
    }

    /** Compose resources are packed as Android assets; the URI says where. */
    private fun assetPath(file: String) = SoundBank.uri(file).substringAfter("android_asset/")

    actual fun playSfx(soundId: SoundId, pitch: Float) {
        if (isMuted || sfxVol <= 0f) return
        val id = loaded[SoundBank.sfxFile(soundId)] ?: return
        val v = sfxVol * SoundBank.gain(SoundBank.sfxFile(soundId))
        runCatching { soundPool.play(id, v, v, 1, 0, pitch.coerceIn(0.5f, 2.0f)) }
    }

    actual fun playSfx(soundId: SoundId) = playSfx(soundId, 1.0f)

    actual fun playBgm(levelId: Int) {
        if (isMuted || bgmVol <= 0f) return
        val file = SoundBank.musicFile(levelId)
        if (bgmPlayer?.isPlaying == true && bgmFile == file) return
        stopBgm()
        runCatching {
            val afd = context.assets.openFd(assetPath(file))
            bgmPlayer = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                val v = bgmVol * SoundBank.gain(file)
                setVolume(v, v)
                prepare()
                seekTo(SoundBank.musicStartMs(file))
                start()
            }
            bgmFile = file
        }
    }

    actual fun stopBgm() {
        runCatching {
            bgmPlayer?.stop()
            bgmPlayer?.release()
        }
        bgmPlayer = null
        bgmFile = null
    }

    actual fun setVolume(sfxVolume: Float, bgmVolume: Float) {
        sfxVol = sfxVolume
        bgmVol = bgmVolume
        val v = if (isMuted) 0f else bgmVol * (bgmFile?.let(SoundBank::gain) ?: 1f)
        bgmPlayer?.setVolume(v, v)
    }

    /** MediaPlayer prepares a track from the APK in milliseconds, so nothing to warm up. */
    actual fun preloadMusic(levelId: Int) {}

    actual fun setMuted(muted: Boolean) {
        isMuted = muted
        if (isMuted) stopBgm()
    }
}
