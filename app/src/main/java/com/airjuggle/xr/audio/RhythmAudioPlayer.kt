package com.airjuggle.xr.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.xr.runtime.Session
import androidx.xr.scenecore.Entity
import androidx.xr.scenecore.PointSourceParams
import androidx.xr.scenecore.SpatialCapability
import androidx.xr.scenecore.SpatialSoundPool
import androidx.xr.scenecore.scene
import com.airjuggle.xr.engine.Hand

/**
 * Plays crisp throw/catch/accent rhythm cues.
 *
 * When running in Android XR with [SpatialCapability.SPATIAL_AUDIO] and a live hand [Entity],
 * cues are emitted via [SpatialSoundPool] directly from the throwing/catching hand's 3D position.
 * Otherwise falls back to stereo-panned [SoundPool] playback (left ear vs. right ear).
 */
class RhythmAudioPlayer(context: Context) {

    private val soundPool: SoundPool
    private var throwLeftId: Int = 0
    private var throwRightId: Int = 0
    private var catchSoftId: Int = 0
    private var accentBeatId: Int = 0
    private var loadedCount: Int = 0

    init {
        val attributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attributes)
            .build()

        soundPool.setOnLoadCompleteListener { _, _, status ->
            if (status == 0) {
                loadedCount++
            }
        }

        val assets = context.assets
        throwLeftId = runCatching { soundPool.load(assets.openFd("sounds/throw_left.wav"), 1) }.getOrDefault(0)
        throwRightId = runCatching { soundPool.load(assets.openFd("sounds/throw_right.wav"), 1) }.getOrDefault(0)
        catchSoftId = runCatching { soundPool.load(assets.openFd("sounds/catch_soft.wav"), 1) }.getOrDefault(0)
        accentBeatId = runCatching { soundPool.load(assets.openFd("sounds/accent_beat.wav"), 1) }.getOrDefault(0)
    }

    fun playCue(
        hand: Hand,
        isHighlight: Boolean,
        isCatch: Boolean,
        session: Session? = null,
        emitterEntity: Entity? = null
    ) {
        if (loadedCount == 0) return

        val soundId = when {
            isCatch -> catchSoftId
            isHighlight -> accentBeatId
            hand == Hand.LEFT -> throwLeftId
            else -> throwRightId
        }
        if (soundId == 0) return

        val volume = if (isCatch) 0.35f else if (isHighlight) 0.90f else 0.75f

        val playedSpatially = tryPlaySpatial(
            session = session,
            entity = emitterEntity,
            soundId = soundId,
            volume = volume
        )

        if (!playedSpatially) {
            val leftVol = if (hand == Hand.LEFT) volume else volume * 0.35f
            val rightVol = if (hand == Hand.RIGHT) volume else volume * 0.35f
            soundPool.play(soundId, leftVol, rightVol, 1, 0, 1.0f)
        }
    }

    private fun tryPlaySpatial(
        session: Session?,
        entity: Entity?,
        soundId: Int,
        volume: Float
    ): Boolean {
        if (session == null || entity == null) return false
        return runCatching {
            if (!session.scene.spatialCapabilities.contains(SpatialCapability.SPATIAL_AUDIO)) {
                return false
            }
            SpatialSoundPool.play(
                session = session,
                soundPool = soundPool,
                soundID = soundId,
                params = PointSourceParams(),
                entity = entity,
                volume = volume,
                priority = 1,
                loop = 0,
                rate = 1.0f
            )
            true
        }.getOrDefault(false)
    }

    fun release() {
        soundPool.release()
    }
}
