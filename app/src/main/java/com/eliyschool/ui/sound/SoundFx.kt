package com.eliyschool.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import com.eliyschool.R

/** The app's sound effects. All are synthesised by tools/make_sounds.py, so they carry no licence. */
enum class Sfx(val res: Int) {
    CORRECT(R.raw.sfx_correct),
    WRONG(R.raw.sfx_wrong),
    TAP(R.raw.sfx_tap),
    VICTORY(R.raw.sfx_victory),
    DEFEAT(R.raw.sfx_defeat),
    APPLAUSE(R.raw.sfx_applause),
    LEVEL_UP(R.raw.sfx_level_up),
    MESSAGE(R.raw.sfx_message)
}

/** Plays short sounds with low latency. Muted when the learner turns sounds off in their profile. */
class SoundFx(context: Context) {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val ids: Map<Sfx, Int> = Sfx.entries.associateWith { pool.load(context.applicationContext, it.res, 1) }

    @Volatile
    var enabled: Boolean = true

    fun play(sfx: Sfx, volume: Float = 0.9f) {
        if (!enabled) return
        val id = ids[sfx] ?: return
        pool.play(id, volume, volume, 1, 0, 1f)
    }

    fun release() = pool.release()
}

/** Sound player for the current screen; a silent no-op player in previews and tests. */
val LocalSoundFx = staticCompositionLocalOf<SoundFx?> { null }
