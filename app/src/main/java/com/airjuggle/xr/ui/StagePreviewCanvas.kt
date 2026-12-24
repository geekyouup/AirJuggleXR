package com.airjuggle.xr.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airjuggle.xr.engine.Hand
import com.airjuggle.xr.engine.SimulationFrame
import com.airjuggle.xr.engine.Vec3
import com.airjuggle.xr.engine.ViewPerspective

/**
 * Interactive 2.5D perspective-projected juggling stage renderer.
 * Used as the live visual stage in Home Space and on non-XR Android devices,
 * reflecting the exact same 3D physics, perspective yaw, hand rings, and arcs.
 */
@Composable
fun StagePreviewCanvas(
    frame: SimulationFrame,
    perspective: ViewPerspective,
    yawAdjustDegrees: Float,
    showTrajectoryGuides: Boolean,
    showHandRings: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF101C2E), Color(0xFF05080F))
                )
            )
            .border(1.dp, XrPalette.PanelBorder, RoundedCornerShape(20.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val totalYaw = perspective.defaultYawDegrees + yawAdjustDegrees
            val camDist = if (perspective == ViewPerspective.FIRST_PERSON_POV) 1.55f else 2.05f
            val focal = minOf(size.width, size.height) * 1.15f
            val centerX = size.width * 0.5f
            val baseY = size.height * 0.78f

            fun project(v: Vec3): Triple<Offset, Float, Float> {
                val r = v.rotateY(totalYaw)
                val depth = (camDist - r.z).coerceAtLeast(0.45f)
                val scale = focal / depth
                val px = centerX + r.x * scale
                val py = baseY - (r.y + 0.06f) * scale
                return Triple(Offset(px, py), scale, r.z)
            }

            // Subtle horizon / stage baseline
            drawLine(
                color = Color(0x2638BDF8),
                start = Offset(size.width * 0.12f, baseY + 24f),
                end = Offset(size.width * 0.88f, baseY + 24f),
                strokeWidth = 2f
            )

            // 1. Parabolic trajectory guide beads
            if (showTrajectoryGuides) {
                for (pt in frame.trajectoryGuides) {
                    val (pos, scale, _) = project(pt.position)
                    val radius = (if (pt.isHighlight) 0.013f else 0.009f) * scale
                    val beadColor = if (pt.isHighlight) {
                        XrPalette.GoldHighlight.copy(alpha = 0.78f)
                    } else {
                        XrPalette.CyanLeft.copy(alpha = 0.45f)
                    }
                    drawCircle(color = beadColor, radius = radius.coerceAtLeast(2.5f), center = pos)
                }
            }

            // 2. Glowing Left & Right Hand Target Rings
            if (showHandRings) {
                listOf(
                    frame.leftHand to XrPalette.CyanLeft,
                    frame.rightHand to XrPalette.AmberRight
                ).forEach { (handSnap, ringColor) ->
                    val (pos, scale, _) = project(
                        Vec3(handSnap.position.x, handSnap.position.y - 0.03f, handSnap.position.z)
                    )
                    val pulse = 1f + handSnap.throwPulse * 0.45f + handSnap.catchPulse * 0.2f
                    val ringR = (0.056f * scale * pulse).coerceAtLeast(14f)

                    if (handSnap.throwPulse > 0.05f) {
                        drawCircle(
                            color = ringColor.copy(alpha = handSnap.throwPulse * 0.35f),
                            radius = ringR * 1.45f,
                            center = pos
                        )
                    }
                    drawCircle(
                        color = ringColor.copy(alpha = 0.90f),
                        radius = ringR,
                        center = pos,
                        style = Stroke(width = (5f + handSnap.throwPulse * 5f))
                    )
                }
            }

            // 3. Depth-sorted 3D shaded juggling balls
            val sortedBalls = frame.balls
                .filter { it.isVisible }
                .map { ball -> ball to project(ball.position) }
                .sortedBy { it.second.third }

            for ((ball, projected) in sortedBalls) {
                val (pos, scale, _) = projected
                val ballR = (0.040f * scale * if (ball.isHighlight) 1.12f else 1.0f).coerceAtLeast(11f)
                val baseColor = Color(ball.color.argbHex)

                // Soft outer glow
                drawCircle(
                    color = baseColor.copy(alpha = if (ball.isHighlight) 0.35f else 0.20f),
                    radius = ballR * 1.45f,
                    center = pos
                )
                // 3D sphere shading gradient
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.92f), baseColor, baseColor.copy(alpha = 0.55f)),
                        center = Offset(pos.x - ballR * 0.32f, pos.y - ballR * 0.32f),
                        radius = ballR * 1.25f
                    ),
                    radius = ballR,
                    center = pos
                )
            }
        }

        // Top overlay: active perspective + glowing L/R beat pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0x9906090F))
                    .border(1.dp, XrPalette.PanelBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = perspective.label,
                    color = XrPalette.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.weight(1f))
            val activeColor = if (frame.activeHand == Hand.LEFT) XrPalette.CyanLeft else XrPalette.AmberRight
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(activeColor.copy(alpha = 0.18f))
                    .border(1.dp, activeColor, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(activeColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${frame.activeHand.label.uppercase()} THROW",
                    color = activeColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Bottom live cue banner
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xB806090F))
                .border(
                    width = 1.dp,
                    color = if (frame.isHighlightBeat) XrPalette.GoldHighlight else XrPalette.PanelBorder,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = frame.activeCue,
                color = if (frame.isHighlightBeat) XrPalette.GoldHighlight else XrPalette.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
