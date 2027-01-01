package com.example.snakegame.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.ToneGenerator
import androidx.annotation.RawRes
import com.example.snakegame.R
import java.util.EnumMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random

enum class SoundEffect(
    @param:RawRes val rawResId: Int?,
    val fallbackTone: Int,
    val fallbackDurationMs: Int,
    val randomizePitch: Boolean = false,
) {
    // Przyciski klawiatury i menu — zawsze ToneGenerator
    MENU_MOVE(rawResId = null, fallbackTone = ToneGenerator.TONE_PROP_BEEP, fallbackDurationMs = 60),
    MENU_SELECT(rawResId = null, fallbackTone = ToneGenerator.TONE_PROP_BEEP, fallbackDurationMs = 80),
    KEYPAD_PRESS(rawResId = null, fallbackTone = ToneGenerator.TONE_PROP_BEEP, fallbackDurationMs = 45),

    // Efekty rozgrywki — pliki CC0 (Kenney Interface Sounds) w app/src/main/res/raw/
    START_GAME(rawResId = R.raw.sfx_start, fallbackTone = ToneGenerator.TONE_PROP_ACK, fallbackDurationMs = 80),
    EAT_FOOD(
        rawResId = R.raw.sfx_eat,
        fallbackTone = ToneGenerator.TONE_PROP_ACK,
        fallbackDurationMs = 70,
        randomizePitch = true,
    ),
    EAT_BONUS(rawResId = R.raw.sfx_bonus, fallbackTone = ToneGenerator.TONE_PROP_ACK, fallbackDurationMs = 110),
    LEVEL_EXIT(rawResId = R.raw.sfx_level_up, fallbackTone = ToneGenerator.TONE_PROP_ACK, fallbackDurationMs = 120),
    CAMPAIGN_COMPLETE(
        rawResId = R.raw.sfx_victory,
        fallbackTone = ToneGenerator.TONE_PROP_ACK,
        fallbackDurationMs = 150,
    ),
    GAME_OVER(
        rawResId = R.raw.sfx_game_over,
        fallbackTone = ToneGenerator.TONE_CDMA_ABBR_ALERT,
        fallbackDurationMs = 140,
    ),
}

class GameSoundManager(context: Context) {

    private val appContext = context.applicationContext
    private val released = AtomicBoolean(false)

    private val toneGen: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    } catch (_: Exception) {
        null
    }

    private val soundPool: SoundPool? = try {
        SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
    } catch (_: Exception) {
        null
    }

    private val loadedSoundIds = EnumMap<SoundEffect, Int>(SoundEffect::class.java)
    private val readySoundIds = mutableSetOf<Int>()

    init {
        soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                synchronized(readySoundIds) {
                    readySoundIds.add(sampleId)
                }
            }
        }
        preloadRawSounds()
    }

    private fun preloadRawSounds() {
        val pool = soundPool ?: return
        for (effect in SoundEffect.entries) {
            val resId = effect.rawResId ?: continue
            runCatching {
                val soundId = pool.load(appContext, resId, 1)
                if (soundId != 0) {
                    loadedSoundIds[effect] = soundId
                }
            }
        }
    }

    fun play(effect: SoundEffect) {
        if (released.get()) return

        val pool = soundPool
        val soundId = loadedSoundIds[effect]
        val isReady = (soundId != null) && synchronized(readySoundIds) { soundId in readySoundIds }

        if (pool != null && soundId != null && isReady) {
            val rate = if (effect.randomizePitch) {
                0.95f + Random.nextFloat() * 0.12f
            } else {
                1.0f
            }
            runCatching {
                pool.play(soundId, 1.0f, 1.0f, 1, 0, rate)
            }
            return
        }

        // Fallback lub domyślny ToneGenerator dla menu i klawiatury
        runCatching {
            toneGen?.startTone(effect.fallbackTone, effect.fallbackDurationMs)
        }
    }

    fun onPause() {
        if (released.get()) return
        runCatching { soundPool?.autoPause() }
    }

    fun onResume() {
        if (released.get()) return
        runCatching { soundPool?.autoResume() }
    }

    fun release() {
        if (!released.compareAndSet(false, true)) return
        runCatching { soundPool?.release() }
        runCatching { toneGen?.release() }
        loadedSoundIds.clear()
        synchronized(readySoundIds) {
            readySoundIds.clear()
        }
    }
}
