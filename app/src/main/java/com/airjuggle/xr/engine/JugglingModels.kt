package com.airjuggle.xr.engine

enum class Hand(val label: String) {
    LEFT("Left"),
    RIGHT("Right");

    fun opposite(): Hand = if (this == LEFT) RIGHT else LEFT
}

enum class Difficulty(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

enum class ViewPerspective(
    val label: String,
    val shortLabel: String,
    val description: String,
    val defaultStageOffset: Vec3,
    val defaultYawDegrees: Float,
    val stageScale: Float
) {
    FIRST_PERSON_POV(
        label = "First-Person POV",
        shortLabel = "POV",
        description = "Real-scale arcs right in front of your hands so you can juggle along.",
        defaultStageOffset = Vec3(0f, -0.26f, -0.62f),
        defaultYawDegrees = 0f,
        stageScale = 1.0f
    ),
    THIRD_PERSON_MIRROR(
        label = "3rd-Person Mirror",
        shortLabel = "Mirror",
        description = "Step back to study the full pattern with left matching your left hand.",
        defaultStageOffset = Vec3(0f, -0.14f, -1.35f),
        defaultYawDegrees = 0f,
        stageScale = 1.05f
    ),
    THIRD_PERSON_COACH(
        label = "Coach Facing You",
        shortLabel = "Coach",
        description = "Face a virtual coach juggling across from you.",
        defaultStageOffset = Vec3(0f, -0.14f, -1.35f),
        defaultYawDegrees = 180f,
        stageScale = 1.05f
    ),
    SIDE_PROFILE(
        label = "Side 45° Depth",
        shortLabel = "45° Side",
        description = "Angled study view to inspect scoops, depth separation, and arm weaves.",
        defaultStageOffset = Vec3(0f, -0.14f, -1.30f),
        defaultYawDegrees = 45f,
        stageScale = 1.05f
    )
}

enum class BallColor(
    val label: String,
    val modelAssetPath: String,
    val argbHex: Long
) {
    CORAL("Coral", "models/ball_coral.glb", 0xFFFF5E5B),
    CYAN("Cyan", "models/ball_cyan.glb", 0xFF00E5FF),
    GOLD("Gold", "models/ball_gold.glb", 0xFFFFCA28),
    VIOLET("Violet", "models/ball_violet.glb", 0xFFC084FC);

    companion object {
        fun forBallIndex(index: Int): BallColor = entries[index % entries.size]
    }
}

/**
 * Defines a single rhythmic beat's throw geometry and coaching cue.
 */
data class ThrowSpec(
    val siteswap: Int,
    val hand: Hand,
    val throwOffset: Vec3,
    val catchOffset: Vec3,
    val apexBoostMeters: Float = 0f,
    val arcZCurve: Float = 0f,
    val isHighlight: Boolean = false,
    val cueText: String
)

/**
 * Progressive drill stage that filters active balls and provides targeted instructions.
 */
data class DrillStage(
    val id: String,
    val title: String,
    val subtitle: String,
    val instruction: String,
    val activeBallIndices: Set<Int>,
    val recommendedSpeed: Float = 0.8f
)

/**
 * Complete definition of a learnable juggling trick.
 */
data class JugglingTrick(
    val id: String,
    val name: String,
    val siteswapLabel: String,
    val ballCount: Int,
    val difficulty: Difficulty,
    val bpm: Float,
    val dwellRatio: Float,
    val summary: String,
    val keyTip: String,
    val commonMistake: String,
    val throws: List<ThrowSpec>,
    val drills: List<DrillStage>
)

data class BallSnapshot(
    val ballIndex: Int,
    val color: BallColor,
    val position: Vec3,
    val inAir: Boolean,
    val flightProgress: Float,
    val carryingHand: Hand?,
    val isHighlight: Boolean,
    val isVisible: Boolean
)

data class HandSnapshot(
    val hand: Hand,
    val position: Vec3,
    val throwPulse: Float,   // 0..1 glow spike near throw release
    val catchPulse: Float,   // 0..1 gentle pulse on catch
    val isHoldingBall: Boolean
)

data class TrajectoryPoint(
    val position: Vec3,
    val isHighlight: Boolean,
    val progress: Float
)

data class SimulationFrame(
    val beatTime: Float,
    val currentBeatIndex: Int,
    val activeHand: Hand,
    val activeCue: String,
    val isHighlightBeat: Boolean,
    val balls: List<BallSnapshot>,
    val leftHand: HandSnapshot,
    val rightHand: HandSnapshot,
    val trajectoryGuides: List<TrajectoryPoint>
)
