package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import com.example.R

enum class TapSoundStyle(
    val id: String,
    val label: String,
    val description: String
) {
    OFF("off", "Tắt âm", "Im lặng khi nhấn nút"),
    WOOD("wood", "Gõ gỗ", "Tiếng lạch cạch ấm áp như gõ lên gỗ"),
    KEYBOARD("keyboard", "Bàn phím", "Tiếng click cơ giòn giã khi gõ phím"),
    BUBBLE("bubble", "Bong bóng nổ", "Tiếng pop bong bóng vui tai"),
    SOFT_CHIME("chime", "Nhẹ nhàng", "Âm tick êm dịu, không gây phân tâm");

    companion object {
        fun fromId(id: String?): TapSoundStyle =
            entries.firstOrNull { it.id == id } ?: WOOD
    }
}

private enum class FeedbackCue {
    CORRECT,
    WRONG,
    SUCCESS_FANFARE
}

/**
 * Zero-latency audio engine backed by Android SoundPool + pre-bundled PCM WAV assets in res/raw.
 * Replaces per-tap AudioTrack threads to eliminate UI jank and guarantee reliable playback.
 */
object TapSoundManager {
    private const val TAG = "TapSoundManager"

    @Volatile
    private var currentStyle: TapSoundStyle = TapSoundStyle.WOOD

    @Volatile
    private var soundPool: SoundPool? = null

    @Volatile
    private var initialized = false

    private val styleSoundIds = mutableMapOf<TapSoundStyle, Int>()
    private val cueSoundIds = mutableMapOf<FeedbackCue, Int>()
    private val loadedIds = mutableSetOf<Int>()

    @Synchronized
    fun init(context: Context) {
        if (initialized && soundPool != null) return
        runCatching {
            val appCtx = context.applicationContext
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()

            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    synchronized(loadedIds) { loadedIds.add(sampleId) }
                } else {
                    Log.w(TAG, "Failed to load soundId=$sampleId status=$status")
                }
            }

            styleSoundIds.clear()
            styleSoundIds[TapSoundStyle.WOOD] = pool.load(appCtx, R.raw.sfx_wood, 1)
            styleSoundIds[TapSoundStyle.KEYBOARD] = pool.load(appCtx, R.raw.sfx_keyboard, 1)
            styleSoundIds[TapSoundStyle.BUBBLE] = pool.load(appCtx, R.raw.sfx_bubble, 1)
            styleSoundIds[TapSoundStyle.SOFT_CHIME] = pool.load(appCtx, R.raw.sfx_chime, 1)

            cueSoundIds.clear()
            cueSoundIds[FeedbackCue.CORRECT] = pool.load(appCtx, R.raw.sfx_correct, 1)
            cueSoundIds[FeedbackCue.WRONG] = pool.load(appCtx, R.raw.sfx_wrong, 1)
            cueSoundIds[FeedbackCue.SUCCESS_FANFARE] = pool.load(appCtx, R.raw.sfx_fanfare, 1)

            soundPool = pool
            initialized = true
        }.onFailure { err ->
            Log.w(TAG, "SoundPool init failed", err)
        }
    }

    fun warmUp() {
        // SoundPool preloads all assets asynchronously in init(context); kept for API compatibility.
    }

    fun setStyle(style: TapSoundStyle) {
        currentStyle = style
    }

    fun playCurrent() {
        val style = currentStyle
        if (style == TapSoundStyle.OFF) return
        playStyle(style)
    }

    fun playStyle(style: TapSoundStyle) {
        if (style == TapSoundStyle.OFF) return
        val soundId = styleSoundIds[style] ?: return
        playSoundId(soundId, volume = 0.95f)
    }

    fun playCorrect() {
        if (currentStyle == TapSoundStyle.OFF) return
        val soundId = cueSoundIds[FeedbackCue.CORRECT] ?: return
        playSoundId(soundId, volume = 1.0f)
    }

    fun playWrong() {
        if (currentStyle == TapSoundStyle.OFF) return
        val soundId = cueSoundIds[FeedbackCue.WRONG] ?: return
        playSoundId(soundId, volume = 0.88f)
    }

    fun playSuccessFanfare() {
        if (currentStyle == TapSoundStyle.OFF) return
        val soundId = cueSoundIds[FeedbackCue.SUCCESS_FANFARE] ?: return
        playSoundId(soundId, volume = 1.0f)
    }

    private fun playSoundId(soundId: Int, volume: Float) {
        val pool = soundPool ?: return
        val isReady = synchronized(loadedIds) { loadedIds.contains(soundId) }
        if (!isReady) return
        runCatching {
            val v = volume.coerceIn(0f, 1f)
            pool.play(soundId, v, v, 1, 0, 1.0f)
        }
    }

    @Synchronized
    fun release() {
        runCatching { soundPool?.release() }
        soundPool = null
        initialized = false
        styleSoundIds.clear()
        cueSoundIds.clear()
        synchronized(loadedIds) { loadedIds.clear() }
    }
}
