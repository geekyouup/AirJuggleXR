package com.airjuggle.xr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.platform.LocalSpatialCapabilities
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialColumn
import androidx.xr.compose.subspace.SpatialCurvedRow
import androidx.xr.compose.subspace.SpatialPanel
import androidx.xr.compose.subspace.SpatialSpacer
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.resizable
import androidx.xr.compose.subspace.layout.width
import androidx.xr.scenecore.scene
import com.airjuggle.xr.audio.RhythmAudioPlayer
import com.airjuggle.xr.ui.AirJuggleTheme
import com.airjuggle.xr.ui.CoachingAndViewPanel
import com.airjuggle.xr.ui.JugglingUiState
import com.airjuggle.xr.ui.JugglingViewModel
import com.airjuggle.xr.ui.PlaybackControlsBar
import com.airjuggle.xr.ui.StagePreviewCanvas
import com.airjuggle.xr.ui.TrickLibraryPanel
import com.airjuggle.xr.ui.XrPalette
import com.airjuggle.xr.xr.JugglingSceneController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AirJuggleTheme {
                AirJuggleRootApp()
            }
        }
    }
}

@Composable
private fun AirJuggleRootApp(
    viewModel: JugglingViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val xrSession = LocalSession.current
    val isSpatialUiEnabled = LocalSpatialCapabilities.current.isSpatialUiEnabled

    // Continuous frame loop synced to display refresh rate (60/90/120Hz on XR glasses)
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaSec = (frameNanos - lastNanos) / 1_000_000_000f
                    viewModel.onFrameTick(deltaSec)
                }
                lastNanos = frameNanos
            }
        }
    }

    // Audio rhythm player (spatialized when in XR Full Space, stereo-panned fallback otherwise)
    val audioPlayer = remember(context) { RhythmAudioPlayer(context.applicationContext) }
    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.release() }
    }

    // SceneCore 3D juggling stage controller (only active when XR session has Full Space 3D)
    val sceneController = remember(xrSession) {
        xrSession?.let { JugglingSceneController(it) }
    }
    DisposableEffect(sceneController) {
        onDispose { sceneController?.dispose() }
    }

    LaunchedEffect(sceneController, isSpatialUiEnabled) {
        if (sceneController != null && isSpatialUiEnabled) {
            sceneController.initialize()
        }
    }

    // Push every physics frame to the 3D SceneCore entities
    LaunchedEffect(
        sceneController,
        isSpatialUiEnabled,
        state.frame,
        state.perspective,
        state.stageDistanceAdjustMeters,
        state.stageHeightAdjustMeters,
        state.stageYawAdjustDegrees,
        state.showHandRings,
        state.showTrajectoryGuides
    ) {
        if (sceneController != null && isSpatialUiEnabled && sceneController.isReady) {
            sceneController.update(
                frame = state.frame,
                perspective = state.perspective,
                distanceAdjustMeters = state.stageDistanceAdjustMeters,
                heightAdjustMeters = state.stageHeightAdjustMeters,
                yawAdjustDegrees = state.stageYawAdjustDegrees,
                showHandRings = state.showHandRings,
                showTrajectoryGuides = state.showTrajectoryGuides
            )
        }
    }

    // Trigger spatialized throw/catch/accent audio cues
    LaunchedEffect(state.lastAudioCue?.id) {
        val cue = state.lastAudioCue ?: return@LaunchedEffect
        val emitter = sceneController?.handEntityFor(cue.hand)
        audioPlayer.playCue(
            hand = cue.hand,
            isHighlight = cue.isHighlight,
            isCatch = cue.isCatch,
            session = if (isSpatialUiEnabled) xrSession else null,
            emitterEntity = if (isSpatialUiEnabled) emitter else null
        )
    }

    val toggleSpaceMode: () -> Unit = {
        xrSession?.let { session ->
            if (isSpatialUiEnabled) {
                session.scene.requestHomeSpace()
            } else {
                session.scene.requestFullSpace()
            }
        }
    }

    if (isSpatialUiEnabled && xrSession != null) {
        // Immersive Android XR Full Space layout:
        // Curved flanking panels leave the center 3D space completely open for the floating juggling balls!
        SpatialFullSpaceUi(
            state = state,
            viewModel = viewModel,
            onToggleSpaceMode = toggleSpaceMode
        )
    } else {
        // Adaptive Home Space & non-XR fallback layout with interactive 2.5D projected stage
        HomeSpaceFallbackUi(
            state = state,
            viewModel = viewModel,
            canEnterFullSpace = xrSession != null,
            onEnterFullSpace = toggleSpaceMode
        )
    }
}

@Composable
private fun SpatialFullSpaceUi(
    state: JugglingUiState,
    viewModel: JugglingViewModel,
    onToggleSpaceMode: () -> Unit
) {
    Subspace {
        SpatialColumn {
            // Flanking Left & Right panels with a wide open central window for the 3D juggling stage
            SpatialCurvedRow(curveRadius = 900.dp) {
                SpatialPanel(
                    modifier = SubspaceModifier
                        .width(340.dp)
                        .height(640.dp)
                        .movable()
                        .resizable()
                ) {
                    TrickLibraryPanel(
                        state = state,
                        onSelectTrick = viewModel::selectTrick,
                        onSelectDrill = viewModel::selectDrill
                    )
                }

                // Clear unobstructed central arena where 3D SceneCore balls & hand rings float
                SpatialSpacer(modifier = SubspaceModifier.width(560.dp))

                SpatialPanel(
                    modifier = SubspaceModifier
                        .width(360.dp)
                        .height(640.dp)
                        .movable()
                        .resizable()
                ) {
                    CoachingAndViewPanel(
                        state = state,
                        onSelectPerspective = viewModel::setPerspective,
                        onAdjustDistance = viewModel::adjustStageDistance,
                        onAdjustHeight = viewModel::adjustStageHeight,
                        onAdjustYaw = viewModel::adjustStageYaw
                    )
                }
            }

            SpatialSpacer(modifier = SubspaceModifier.height(24.dp))

            // Floating bottom playback & slow-motion console
            SpatialPanel(
                modifier = SubspaceModifier
                    .width(920.dp)
                    .height(136.dp)
                    .movable()
            ) {
                PlaybackControlsBar(
                    state = state,
                    isInFullSpace = true,
                    canToggleSpace = true,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onStepBack = { viewModel.stepByBeats(-1f) },
                    onStepForward = { viewModel.stepByBeats(1f) },
                    onReset = viewModel::resetPattern,
                    onSpeedChange = viewModel::setSpeedMultiplier,
                    onToggleGuides = viewModel::toggleTrajectoryGuides,
                    onToggleHands = viewModel::toggleHandRings,
                    onToggleAudio = viewModel::toggleAudioCues,
                    onToggleSpaceMode = onToggleSpaceMode
                )
            }
        }
    }
}

@Composable
private fun HomeSpaceFallbackUi(
    state: JugglingUiState,
    viewModel: JugglingViewModel,
    canEnterFullSpace: Boolean,
    onEnterFullSpace: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(XrPalette.Background)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TrickLibraryPanel(
                state = state,
                onSelectTrick = viewModel::selectTrick,
                onSelectDrill = viewModel::selectDrill,
                modifier = Modifier
                    .weight(0.28f)
                    .fillMaxHeight()
            )

            Box(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
            ) {
                StagePreviewCanvas(
                    frame = state.frame,
                    perspective = state.perspective,
                    yawAdjustDegrees = state.stageYawAdjustDegrees,
                    showTrajectoryGuides = state.showTrajectoryGuides,
                    showHandRings = state.showHandRings,
                    modifier = Modifier.fillMaxSize()
                )
            }

            CoachingAndViewPanel(
                state = state,
                onSelectPerspective = viewModel::setPerspective,
                onAdjustDistance = viewModel::adjustStageDistance,
                onAdjustHeight = viewModel::adjustStageHeight,
                onAdjustYaw = viewModel::adjustStageYaw,
                modifier = Modifier
                    .weight(0.30f)
                    .fillMaxHeight()
            )
        }

        PlaybackControlsBar(
            state = state,
            isInFullSpace = false,
            canToggleSpace = canEnterFullSpace,
            onTogglePlayPause = viewModel::togglePlayPause,
            onStepBack = { viewModel.stepByBeats(-1f) },
            onStepForward = { viewModel.stepByBeats(1f) },
            onReset = viewModel::resetPattern,
            onSpeedChange = viewModel::setSpeedMultiplier,
            onToggleGuides = viewModel::toggleTrajectoryGuides,
            onToggleHands = viewModel::toggleHandRings,
            onToggleAudio = viewModel::toggleAudioCues,
            onToggleSpaceMode = onEnterFullSpace
        )
    }
}
