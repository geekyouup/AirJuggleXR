package com.airjuggle.xr.ui

import androidx.lifecycle.ViewModel
import com.airjuggle.xr.engine.DrillStage
import com.airjuggle.xr.engine.Hand
import com.airjuggle.xr.engine.JugglingEngine
import com.airjuggle.xr.engine.JugglingTrick
import com.airjuggle.xr.engine.SimulationFrame
import com.airjuggle.xr.engine.TrickLibrary
import com.airjuggle.xr.engine.ViewPerspective
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.floor

data class AudioCueEvent(
    val id: Long,
    val hand: Hand,
    val isHighlight: Boolean,
    val isCatch: Boolean
)

data class JugglingUiState(
    val tricks: List<JugglingTrick> = TrickLibrary.tricks,
    val selectedTrick: JugglingTrick = TrickLibrary.tricks.first(),
    val selectedDrillIndex: Int = TrickLibrary.tricks.first().drills.lastIndex,
    val perspective: ViewPerspective = ViewPerspective.FIRST_PERSON_POV,
    val isPlaying: Boolean = true,
    val speedMultiplier: Float = 0.75f,
    val beatTime: Float = 0f,
    val showTrajectoryGuides: Boolean = true,
    val showHandRings: Boolean = true,
    val audioCuesEnabled: Boolean = true,
    val stageDistanceAdjustMeters: Float = 0f,
    val stageHeightAdjustMeters: Float = 0f,
    val stageYawAdjustDegrees: Float = 0f,
    val frame: SimulationFrame = JugglingEngine().evaluate(
        trick = TrickLibrary.tricks.first(),
        drill = TrickLibrary.tricks.first().drills.last(),
        beatTime = 0f,
        includeTrajectoryGuides = true
    ),
    val lastAudioCue: AudioCueEvent? = null
) {
    val selectedDrill: DrillStage
        get() = selectedTrick.drills.getOrElse(selectedDrillIndex) { selectedTrick.drills.last() }
}

class JugglingViewModel : ViewModel() {

    private val engine = JugglingEngine()
    private val _uiState = MutableStateFlow(JugglingUiState())
    val uiState: StateFlow<JugglingUiState> = _uiState.asStateFlow()

    private var lastTriggeredThrowBeat: Int = Int.MIN_VALUE
    private var lastTriggeredCatchBeat: Int = Int.MIN_VALUE
    private var audioEventSeq: Long = 0L

    fun selectTrick(trickId: String) {
        val trick = TrickLibrary.byId(trickId)
        val drillIndex = trick.drills.lastIndex
        val drill = trick.drills[drillIndex]
        lastTriggeredThrowBeat = Int.MIN_VALUE
        lastTriggeredCatchBeat = Int.MIN_VALUE
        _uiState.update { state ->
            state.copy(
                selectedTrick = trick,
                selectedDrillIndex = drillIndex,
                beatTime = 0f,
                frame = engine.evaluate(trick, drill, 0f, state.showTrajectoryGuides)
            )
        }
    }

    fun selectDrill(drillIndex: Int) {
        _uiState.update { state ->
            val clamped = drillIndex.coerceIn(0, state.selectedTrick.drills.lastIndex)
            val drill = state.selectedTrick.drills[clamped]
            lastTriggeredThrowBeat = Int.MIN_VALUE
            lastTriggeredCatchBeat = Int.MIN_VALUE
            state.copy(
                selectedDrillIndex = clamped,
                speedMultiplier = drill.recommendedSpeed,
                beatTime = 0f,
                frame = engine.evaluate(state.selectedTrick, drill, 0f, state.showTrajectoryGuides)
            )
        }
    }

    fun setPerspective(perspective: ViewPerspective) {
        _uiState.update {
            it.copy(
                perspective = perspective,
                stageDistanceAdjustMeters = 0f,
                stageHeightAdjustMeters = 0f,
                stageYawAdjustDegrees = 0f
            )
        }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun setSpeedMultiplier(speed: Float) {
        val clamped = speed.coerceIn(0.10f, 1.50f)
        _uiState.update { it.copy(speedMultiplier = clamped) }
    }

    /**
     * Pauses and steps the simulation cleanly by [deltaBeats] (e.g., +1f for next throw, -1f for previous).
     */
    fun stepByBeats(deltaBeats: Float) {
        _uiState.update { state ->
            val targetBeat = if (deltaBeats > 0f) {
                floor(state.beatTime + 0.001f) + deltaBeats
            } else {
                floor(state.beatTime - 0.001f) + deltaBeats
            }
            val safeBeat = if (targetBeat < 0f) targetBeat + 12f else targetBeat
            val newFrame = engine.evaluate(
                trick = state.selectedTrick,
                drill = state.selectedDrill,
                beatTime = safeBeat,
                includeTrajectoryGuides = state.showTrajectoryGuides
            )
            val audioCue = if (state.audioCuesEnabled) {
                AudioCueEvent(
                    id = ++audioEventSeq,
                    hand = newFrame.activeHand,
                    isHighlight = newFrame.isHighlightBeat,
                    isCatch = false
                )
            } else {
                state.lastAudioCue
            }
            state.copy(
                isPlaying = false,
                beatTime = safeBeat,
                frame = newFrame,
                lastAudioCue = audioCue
            )
        }
    }

    fun resetPattern() {
        lastTriggeredThrowBeat = Int.MIN_VALUE
        lastTriggeredCatchBeat = Int.MIN_VALUE
        _uiState.update { state ->
            state.copy(
                beatTime = 0f,
                frame = engine.evaluate(
                    trick = state.selectedTrick,
                    drill = state.selectedDrill,
                    beatTime = 0f,
                    includeTrajectoryGuides = state.showTrajectoryGuides
                )
            )
        }
    }

    fun toggleTrajectoryGuides() {
        _uiState.update { state ->
            val next = !state.showTrajectoryGuides
            state.copy(
                showTrajectoryGuides = next,
                frame = engine.evaluate(state.selectedTrick, state.selectedDrill, state.beatTime, next)
            )
        }
    }

    fun toggleHandRings() {
        _uiState.update { it.copy(showHandRings = !it.showHandRings) }
    }

    fun toggleAudioCues() {
        _uiState.update { it.copy(audioCuesEnabled = !it.audioCuesEnabled) }
    }

    fun adjustStageDistance(deltaMeters: Float) {
        _uiState.update {
            it.copy(stageDistanceAdjustMeters = deltaMeters.coerceIn(-0.35f, 0.55f))
        }
    }

    fun adjustStageHeight(deltaMeters: Float) {
        _uiState.update {
            it.copy(stageHeightAdjustMeters = deltaMeters.coerceIn(-0.30f, 0.30f))
        }
    }

    fun adjustStageYaw(deltaDegrees: Float) {
        _uiState.update {
            it.copy(stageYawAdjustDegrees = deltaDegrees.coerceIn(-180f, 180f))
        }
    }

    /**
     * Advances simulation by [deltaSeconds] on each animation frame.
     */
    fun onFrameTick(deltaSeconds: Float) {
        val clampedDelta = deltaSeconds.coerceIn(0f, 0.1f)
        val current = _uiState.value
        if (!current.isPlaying) return

        val beatDelta = engine.secondsToBeats(
            trick = current.selectedTrick,
            deltaSeconds = clampedDelta,
            speedMultiplier = current.speedMultiplier
        )
        val nextBeat = current.beatTime + beatDelta
        val nextFrame = engine.evaluate(
            trick = current.selectedTrick,
            drill = current.selectedDrill,
            beatTime = nextBeat,
            includeTrajectoryGuides = current.showTrajectoryGuides
        )

        var newAudioEvent = current.lastAudioCue
        if (current.audioCuesEnabled) {
            val wholeBeat = floor(nextBeat).toInt()
            val catchPhaseBeat = floor(nextBeat + current.selectedTrick.dwellRatio).toInt()
            if (wholeBeat != lastTriggeredThrowBeat) {
                lastTriggeredThrowBeat = wholeBeat
                // Only play audio if the hand throwing on this beat has an active ball in the drill
                val spec = current.selectedTrick.throws[wholeBeat % current.selectedTrick.throws.size]
                val anyBallVisible = nextFrame.balls.any { it.isVisible }
                if (anyBallVisible) {
                    newAudioEvent = AudioCueEvent(
                        id = ++audioEventSeq,
                        hand = spec.hand,
                        isHighlight = spec.isHighlight,
                        isCatch = false
                    )
                }
            } else if (catchPhaseBeat != lastTriggeredCatchBeat) {
                lastTriggeredCatchBeat = catchPhaseBeat
                val prevSpec = current.selectedTrick.throws[
                    ((catchPhaseBeat - 1).mod(current.selectedTrick.throws.size))
                ]
                newAudioEvent = AudioCueEvent(
                    id = ++audioEventSeq,
                    hand = prevSpec.hand,
                    isHighlight = false,
                    isCatch = true
                )
            }
        }

        _uiState.update {
            it.copy(
                beatTime = nextBeat,
                frame = nextFrame,
                lastAudioCue = newAudioEvent
            )
        }
    }
}
