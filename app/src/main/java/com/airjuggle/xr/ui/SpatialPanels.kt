package com.airjuggle.xr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airjuggle.xr.engine.Difficulty
import com.airjuggle.xr.engine.Hand
import com.airjuggle.xr.engine.ViewPerspective
import kotlin.math.roundToInt

/**
 * Left Spatial Panel: Trick Library selector and progressive step-by-step drills.
 */
@Composable
fun TrickLibraryPanel(
    state: JugglingUiState,
    onSelectTrick: (String) -> Unit,
    onSelectDrill: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            .border(1.dp, XrPalette.PanelBorder, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = XrPalette.PanelSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "AIRJUGGLE XR",
                color = XrPalette.CyanLeft,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Text(
                text = "Trick Library",
                color = XrPalette.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            state.tricks.forEach { trick ->
                val isSelected = trick.id == state.selectedTrick.id
                val badgeColor = when (trick.difficulty) {
                    Difficulty.BEGINNER -> XrPalette.MintBeginner
                    Difficulty.INTERMEDIATE -> XrPalette.AmberRight
                    Difficulty.ADVANCED -> XrPalette.CoralAccent
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) XrPalette.CyanLeft.copy(alpha = 0.16f)
                            else XrPalette.PanelSurfaceElevated
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) XrPalette.CyanLeft else Color(0x22FFFFFF),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectTrick(trick.id) }
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = trick.name,
                            color = XrPalette.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(badgeColor.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = trick.difficulty.label,
                                color = badgeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${trick.ballCount} balls · ${trick.siteswapLabel}",
                        color = XrPalette.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            HorizontalDivider(color = Color(0x22FFFFFF), modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = "Guided Drills · ${state.selectedTrick.name}",
                color = XrPalette.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            state.selectedTrick.drills.forEachIndexed { idx, drill ->
                val active = idx == state.selectedDrillIndex
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) XrPalette.AmberRight.copy(alpha = 0.16f)
                            else XrPalette.PanelSurfaceElevated
                        )
                        .border(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) XrPalette.AmberRight else Color(0x22FFFFFF),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectDrill(idx) }
                        .padding(10.dp)
                ) {
                    Text(
                        text = drill.title,
                        color = if (active) XrPalette.AmberRight else XrPalette.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = drill.subtitle,
                        color = XrPalette.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

/**
 * Right Spatial Panel: Live throw/hand prompts, tutorial instructions, perspective switcher, and XR calibration.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachingAndViewPanel(
    state: JugglingUiState,
    onSelectPerspective: (ViewPerspective) -> Unit,
    onAdjustDistance: (Float) -> Unit,
    onAdjustHeight: (Float) -> Unit,
    onAdjustYaw: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            .border(1.dp, XrPalette.PanelBorder, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = XrPalette.PanelSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "LIVE COACH",
                color = XrPalette.AmberRight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            // Glowing Left / Right hand indicator cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HandBeatIndicator(
                    label = "LEFT HAND",
                    accentColor = XrPalette.CyanLeft,
                    isActive = state.frame.activeHand == Hand.LEFT,
                    pulse = state.frame.leftHand.throwPulse,
                    modifier = Modifier.weight(1f)
                )
                HandBeatIndicator(
                    label = "RIGHT HAND",
                    accentColor = XrPalette.AmberRight,
                    isActive = state.frame.activeHand == Hand.RIGHT,
                    pulse = state.frame.rightHand.throwPulse,
                    modifier = Modifier.weight(1f)
                )
            }

            // Current beat live throw cue
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (state.frame.isHighlightBeat) XrPalette.GoldHighlight.copy(alpha = 0.16f)
                        else XrPalette.PanelSurfaceElevated
                    )
                    .border(
                        width = 1.dp,
                        color = if (state.frame.isHighlightBeat) XrPalette.GoldHighlight else XrPalette.PanelBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(12.dp)
            ) {
                Text(
                    text = "Beat #${state.frame.currentBeatIndex + 1} Cue",
                    color = if (state.frame.isHighlightBeat) XrPalette.GoldHighlight else XrPalette.CyanLeft,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.frame.activeCue,
                    color = XrPalette.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 19.sp
                )
            }

            // Drill instruction + Tips
            InfoCard(
                title = state.selectedDrill.title,
                body = state.selectedDrill.instruction,
                accent = XrPalette.CyanLeft
            )
            InfoCard(
                title = "Key Technique",
                body = state.selectedTrick.keyTip,
                accent = XrPalette.MintBeginner
            )
            InfoCard(
                title = "Common Mistake",
                body = state.selectedTrick.commonMistake,
                accent = XrPalette.CoralAccent
            )

            HorizontalDivider(color = Color(0x22FFFFFF))

            // Switchable Perspective (POV vs. Third-Person)
            Text(
                text = "XR Perspective",
                color = XrPalette.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ViewPerspective.entries.forEach { mode ->
                    val selected = mode == state.perspective
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selected) XrPalette.CyanLeft.copy(alpha = 0.22f)
                                else XrPalette.PanelSurfaceElevated
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) XrPalette.CyanLeft else Color(0x33FFFFFF),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { onSelectPerspective(mode) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = mode.shortLabel,
                            color = if (selected) XrPalette.CyanLeft else XrPalette.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Text(
                text = state.perspective.description,
                color = XrPalette.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            // Fine-tune stage placement for XREAL Air FOV & arm reach
            CalibrationSlider(
                label = "Reach Distance",
                valueLabel = "${((state.perspective.defaultStageOffset.z * -1f) + state.stageDistanceAdjustMeters).times(100).roundToInt()} cm",
                value = state.stageDistanceAdjustMeters,
                valueRange = -0.35f..0.55f,
                onValueChange = onAdjustDistance
            )
            CalibrationSlider(
                label = "Stage Height",
                valueLabel = "${(state.stageHeightAdjustMeters * 100).roundToInt()} cm",
                value = state.stageHeightAdjustMeters,
                valueRange = -0.30f..0.30f,
                onValueChange = onAdjustHeight
            )
            CalibrationSlider(
                label = "Orbit Angle",
                valueLabel = "${(state.perspective.defaultYawDegrees + state.stageYawAdjustDegrees).roundToInt()}°",
                value = state.stageYawAdjustDegrees,
                valueRange = -180f..180f,
                onValueChange = onAdjustYaw
            )
        }
    }
}

/**
 * Floating bottom playback & slow-motion control bar (works inside XR SpatialPanel / Orbiter and 2D fallback).
 */
@Composable
fun PlaybackControlsBar(
    state: JugglingUiState,
    isInFullSpace: Boolean,
    canToggleSpace: Boolean,
    onTogglePlayPause: () -> Unit,
    onStepBack: () -> Unit,
    onStepForward: () -> Unit,
    onReset: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleGuides: () -> Unit,
    onToggleHands: () -> Unit,
    onToggleAudio: () -> Unit,
    onToggleSpaceMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, XrPalette.PanelBorder, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = XrPalette.PanelSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Transport + Toggles row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onStepBack,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = XrPalette.PanelSurfaceElevated,
                        contentColor = XrPalette.TextPrimary
                    )
                ) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous throw")
                }

                Button(
                    onClick = onTogglePlayPause,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = XrPalette.CyanLeft,
                        contentColor = Color(0xFF03151B)
                    )
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play"
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.isPlaying) "Pause" else "Play",
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalIconButton(
                    onClick = onStepForward,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = XrPalette.PanelSurfaceElevated,
                        contentColor = XrPalette.TextPrimary
                    )
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next throw")
                }

                FilledTonalIconButton(
                    onClick = onReset,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = XrPalette.PanelSurfaceElevated,
                        contentColor = XrPalette.TextPrimary
                    )
                ) {
                    Icon(Icons.Default.Replay, contentDescription = "Reset pattern")
                }

                Spacer(Modifier.weight(1f))

                TogglePill(
                    icon = Icons.Default.Timeline,
                    label = "Arcs",
                    active = state.showTrajectoryGuides,
                    onClick = onToggleGuides
                )
                TogglePill(
                    icon = Icons.Default.PanTool,
                    label = "Hands",
                    active = state.showHandRings,
                    onClick = onToggleHands
                )
                TogglePill(
                    icon = if (state.audioCuesEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    label = "Audio",
                    active = state.audioCuesEnabled,
                    onClick = onToggleAudio
                )

                if (canToggleSpace) {
                    TogglePill(
                        icon = if (isInFullSpace) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        label = if (isInFullSpace) "Home" else "Full XR",
                        active = isInFullSpace,
                        onClick = onToggleSpaceMode
                    )
                }
            }

            // Slow-motion speed slider & quick presets (0.1x to 1.5x)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Speed ${String.format("%.2fx", state.speedMultiplier)}",
                    color = XrPalette.CyanLeft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(86.dp)
                )

                Slider(
                    value = state.speedMultiplier,
                    onValueChange = onSpeedChange,
                    valueRange = 0.10f..1.50f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = XrPalette.CyanLeft,
                        activeTrackColor = XrPalette.CyanLeft,
                        inactiveTrackColor = Color(0x33FFFFFF)
                    )
                )

                listOf(0.25f, 0.50f, 0.75f, 1.00f).forEach { preset ->
                    val isNear = kotlin.math.abs(state.speedMultiplier - preset) < 0.04f
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isNear) XrPalette.CyanLeft.copy(alpha = 0.24f)
                                else XrPalette.PanelSurfaceElevated
                            )
                            .border(
                                1.dp,
                                if (isNear) XrPalette.CyanLeft else Color(0x22FFFFFF),
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSpeedChange(preset) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${preset}x",
                            color = if (isNear) XrPalette.CyanLeft else XrPalette.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HandBeatIndicator(
    label: String,
    accentColor: Color,
    isActive: Boolean,
    pulse: Float,
    modifier: Modifier = Modifier
) {
    val bgAlpha = (if (isActive) 0.16f else 0.05f) + pulse * 0.28f
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accentColor.copy(alpha = bgAlpha.coerceIn(0f, 0.55f)))
            .border(
                width = if (isActive || pulse > 0.3f) 1.5.dp else 1.dp,
                color = if (isActive || pulse > 0.3f) accentColor else Color(0x22FFFFFF),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size((9 + pulse * 5).dp)
                .clip(CircleShape)
                .background(if (isActive || pulse > 0.25f) accentColor else accentColor.copy(alpha = 0.35f))
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = label,
            color = if (isActive) accentColor else XrPalette.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun InfoCard(
    title: String,
    body: String,
    accent: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(XrPalette.PanelSurfaceElevated)
            .padding(11.dp)
    ) {
        Text(
            text = title,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = body,
            color = XrPalette.TextPrimary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun CalibrationSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = XrPalette.TextSecondary, fontSize = 11.sp)
            Text(valueLabel, color = XrPalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = XrPalette.AmberRight,
                activeTrackColor = XrPalette.AmberRight,
                inactiveTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}

@Composable
private fun TogglePill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (active) XrPalette.CyanLeft.copy(alpha = 0.20f)
                else XrPalette.PanelSurfaceElevated
            )
            .border(
                width = 1.dp,
                color = if (active) XrPalette.CyanLeft else Color(0x28FFFFFF),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) XrPalette.CyanLeft else XrPalette.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = if (active) XrPalette.TextPrimary else XrPalette.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
