package com.airjuggle.xr.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

/**
 * Pure, deterministic juggling physics & siteswap trajectory engine.
 *
 * All positions are computed analytically as a function of continuous [beatTime], guaranteeing
 * smooth parabolic gravity arcs, continuous hand-carry scoops, zero drift at any slow-motion
 * playback speed, and exact single-beat stepping.
 */
class JugglingEngine {

    companion object {
        const val GRAVITY_MPS2 = 9.81f
        private const val HAND_SCOOP_DIP_METERS = 0.065f
        private const val GUIDE_SAMPLES_PER_ARC = 10
    }

    internal data class BallEvent(
        val ballIndex: Int,
        val throwBeat: Int,
        val catchBeat: Float,
        val nextThrowBeat: Int,
        val spec: ThrowSpec,
        val nextSpec: ThrowSpec
    )

    internal data class CompiledTrick(
        val trick: JugglingTrick,
        val cycleBeats: Int,
        val eventsByBall: Map<Int, List<BallEvent>>,
        val beatDurationSec: Float
    )

    private val compiledCache = mutableMapOf<String, CompiledTrick>()

    /**
     * Evaluates the full 3D scene snapshot for [trick] and [drill] at continuous [beatTime].
     */
    fun evaluate(
        trick: JugglingTrick,
        drill: DrillStage,
        beatTime: Float,
        includeTrajectoryGuides: Boolean = true
    ): SimulationFrame {
        val compiled = getOrCompile(trick)
        val cycle = compiled.cycleBeats.toFloat()
        val wrappedBeat = positiveMod(beatTime, cycle)
        val currentBeatIndex = floor(wrappedBeat).toInt()
        val throwSpec = trick.throws[currentBeatIndex % trick.throws.size]

        val ballSnapshots = ArrayList<BallSnapshot>(trick.ballCount)
        var leftHolding = false
        var rightHolding = false
        var leftTargetPos: Vec3? = null
        var rightTargetPos: Vec3? = null
        var leftThrowPulse = 0f
        var rightThrowPulse = 0f
        var leftCatchPulse = 0f
        var rightCatchPulse = 0f

        for (ballIndex in 0 until trick.ballCount) {
            val events = compiled.eventsByBall[ballIndex].orEmpty()
            val event = findActiveEvent(events, wrappedBeat, cycle)
            val isVisible = ballIndex in drill.activeBallIndices
            val color = BallColor.forBallIndex(ballIndex)

            if (event == null) {
                ballSnapshots.add(
                    BallSnapshot(
                        ballIndex = ballIndex,
                        color = color,
                        position = Vec3.ZERO,
                        inAir = false,
                        flightProgress = 0f,
                        carryingHand = null,
                        isHighlight = false,
                        isVisible = false
                    )
                )
                continue
            }

            val localBeat = unwrapBeatForEvent(wrappedBeat, event.throwBeat.toFloat(), cycle)
            val flightBeats = (event.catchBeat - event.throwBeat).coerceAtLeast(0.05f)
            val dwellBeats = (event.nextThrowBeat - event.catchBeat).coerceAtLeast(0.05f)

            if (localBeat < event.catchBeat) {
                // Parabolic ballistic flight under gravity
                val u = ((localBeat - event.throwBeat) / flightBeats).coerceIn(0f, 1f)
                val pos = evaluateFlightPosition(
                    spec = event.spec,
                    flightDurationSec = flightBeats * compiled.beatDurationSec,
                    u = u
                )
                ballSnapshots.add(
                    BallSnapshot(
                        ballIndex = ballIndex,
                        color = color,
                        position = pos,
                        inAir = true,
                        flightProgress = u,
                        carryingHand = null,
                        isHighlight = event.spec.isHighlight,
                        isVisible = isVisible
                    )
                )

                // Pulse throwing hand right around release
                val releasePulse = pulseAround(localBeat - event.throwBeat, width = 0.24f)
                if (isVisible) {
                    if (event.spec.hand == Hand.LEFT) {
                        leftThrowPulse = maxOf(leftThrowPulse, releasePulse)
                    } else {
                        rightThrowPulse = maxOf(rightThrowPulse, releasePulse)
                    }
                }
            } else {
                // Smooth elliptical hand-carry scoop from catchOffset -> nextSpec.throwOffset
                val v = ((localBeat - event.catchBeat) / dwellBeats).coerceIn(0f, 1f)
                val pos = evaluateHandCarryPosition(
                    catchPos = event.spec.catchOffset,
                    nextThrowPos = event.nextSpec.throwOffset,
                    v = v
                )
                val hand = event.nextSpec.hand
                ballSnapshots.add(
                    BallSnapshot(
                        ballIndex = ballIndex,
                        color = color,
                        position = pos,
                        inAir = false,
                        flightProgress = 0f,
                        carryingHand = hand,
                        isHighlight = event.nextSpec.isHighlight,
                        isVisible = isVisible
                    )
                )

                val catchP = pulseAround(localBeat - event.catchBeat, width = 0.18f)
                val preThrowP = pulseAround(event.nextThrowBeat - localBeat, width = 0.22f)
                if (hand == Hand.LEFT) {
                    leftHolding = leftHolding || isVisible
                    leftTargetPos = pos
                    if (isVisible) {
                        leftCatchPulse = maxOf(leftCatchPulse, catchP)
                        leftThrowPulse = maxOf(leftThrowPulse, preThrowP)
                    }
                } else {
                    rightHolding = rightHolding || isVisible
                    rightTargetPos = pos
                    if (isVisible) {
                        rightCatchPulse = maxOf(rightCatchPulse, catchP)
                        rightThrowPulse = maxOf(rightThrowPulse, preThrowP)
                    }
                }
            }
        }

        // Compute smooth empty-hand positions when a hand is between throw and next catch
        val leftPos = leftTargetPos ?: evaluateEmptyHandPosition(compiled, Hand.LEFT, wrappedBeat)
        val rightPos = rightTargetPos ?: evaluateEmptyHandPosition(compiled, Hand.RIGHT, wrappedBeat)

        val guides = if (includeTrajectoryGuides) {
            buildTrajectoryGuides(compiled, trick)
        } else {
            emptyList()
        }

        return SimulationFrame(
            beatTime = beatTime,
            currentBeatIndex = currentBeatIndex,
            activeHand = throwSpec.hand,
            activeCue = throwSpec.cueText,
            isHighlightBeat = throwSpec.isHighlight,
            balls = ballSnapshots,
            leftHand = HandSnapshot(
                hand = Hand.LEFT,
                position = leftPos,
                throwPulse = leftThrowPulse,
                catchPulse = leftCatchPulse,
                isHoldingBall = leftHolding
            ),
            rightHand = HandSnapshot(
                hand = Hand.RIGHT,
                position = rightPos,
                throwPulse = rightThrowPulse,
                catchPulse = rightCatchPulse,
                isHoldingBall = rightHolding
            ),
            trajectoryGuides = guides
        )
    }

    /**
     * Converts elapsed real seconds at [speedMultiplier] into beat units for [trick].
     */
    fun secondsToBeats(trick: JugglingTrick, deltaSeconds: Float, speedMultiplier: Float): Float {
        val beatsPerSecond = trick.bpm / 60f
        return deltaSeconds * beatsPerSecond * speedMultiplier
    }

    /**
     * Returns the exact ballistic 3D position along a parabolic throw arc at normalized time [u] in [0, 1].
     */
    fun evaluateFlightPosition(spec: ThrowSpec, flightDurationSec: Float, u: Float): Vec3 {
        val clampedU = u.coerceIn(0f, 1f)
        val base = Vec3.lerp(spec.throwOffset, spec.catchOffset, clampedU)
        val naturalApex = 0.125f * GRAVITY_MPS2 * flightDurationSec * flightDurationSec
        val apexHeight = (naturalApex + spec.apexBoostMeters).coerceAtLeast(0.18f)
        // Exact parabola: 4 * apex * u * (1 - u) equals 0 at u=0,1 and apexHeight at u=0.5
        val arcY = 4f * apexHeight * clampedU * (1f - clampedU)
        val arcZ = 4f * spec.arcZCurve * clampedU * (1f - clampedU)
        return Vec3(
            x = base.x,
            y = base.y + arcY,
            z = base.z + arcZ
        )
    }

    private fun evaluateHandCarryPosition(catchPos: Vec3, nextThrowPos: Vec3, v: Float): Vec3 {
        val smoothV = smoothStep(v)
        val base = Vec3.lerp(catchPos, nextThrowPos, smoothV)
        val dip = -HAND_SCOOP_DIP_METERS * sin(PI * v.toDouble()).toFloat()
        return Vec3(base.x, base.y + dip, base.z)
    }

    private fun evaluateEmptyHandPosition(
        compiled: CompiledTrick,
        hand: Hand,
        wrappedBeat: Float
    ): Vec3 {
        val throws = compiled.trick.throws
        val period = throws.size
        // Find the most recent throw by this hand and the upcoming catch by this hand
        val handBeats = (0 until compiled.cycleBeats).filter { b ->
            throws[b % period].hand == hand
        }
        if (handBeats.isEmpty()) {
            return if (hand == Hand.LEFT) Vec3(-0.22f, -0.02f, 0f) else Vec3(0.22f, -0.02f, 0f)
        }

        val cycle = compiled.cycleBeats.toFloat()
        // Pick the last throw beat <= wrappedBeat (with wraparound)
        var prevThrowBeat = handBeats.last() - compiled.cycleBeats
        var nextThrowBeat = handBeats.first()
        for (i in handBeats.indices) {
            val b = handBeats[i]
            if (b <= wrappedBeat) {
                prevThrowBeat = b
                nextThrowBeat = if (i + 1 < handBeats.size) handBeats[i + 1] else handBeats[0] + compiled.cycleBeats
            }
        }

        val prevSpec = throws[positiveMod(prevThrowBeat, period)]
        val nextCatchSpec = findIncomingSpecForHandBeat(compiled, nextThrowBeat)
        val targetCatch = nextCatchSpec?.catchOffset ?: prevSpec.catchOffset
        val emptyWindowEnd = nextThrowBeat - compiled.trick.dwellRatio
        val span = (emptyWindowEnd - prevThrowBeat).coerceAtLeast(0.1f)
        val t = ((wrappedBeat - prevThrowBeat) / span).coerceIn(0f, 1f)
        val eased = smoothStep(t)
        val base = Vec3.lerp(prevSpec.throwOffset, targetCatch, eased)
        val subtleLift = 0.02f * sin(PI * t.toDouble()).toFloat()
        return Vec3(base.x, base.y + subtleLift, base.z)
    }

    private fun findIncomingSpecForHandBeat(compiled: CompiledTrick, targetThrowBeat: Int): ThrowSpec? {
        val modBeat = positiveMod(targetThrowBeat, compiled.cycleBeats)
        for (events in compiled.eventsByBall.values) {
            for (event in events) {
                if (positiveMod(event.nextThrowBeat, compiled.cycleBeats) == modBeat) {
                    return event.spec
                }
            }
        }
        return null
    }

    private fun buildTrajectoryGuides(compiled: CompiledTrick, trick: JugglingTrick): List<TrajectoryPoint> {
        val points = ArrayList<TrajectoryPoint>(trick.throws.size * GUIDE_SAMPLES_PER_ARC)
        // Deduplicate visually identical throw specs while keeping distinct paths
        val distinctSpecs = trick.throws.distinctBy {
            Triple(it.throwOffset, it.catchOffset, it.apexBoostMeters)
        }
        for (spec in distinctSpecs) {
            val flightBeats = (spec.siteswap - trick.dwellRatio).coerceAtLeast(0.5f)
            val flightDurationSec = flightBeats * compiled.beatDurationSec
            for (step in 1 until GUIDE_SAMPLES_PER_ARC) {
                val u = step.toFloat() / GUIDE_SAMPLES_PER_ARC.toFloat()
                points.add(
                    TrajectoryPoint(
                        position = evaluateFlightPosition(spec, flightDurationSec, u),
                        isHighlight = spec.isHighlight,
                        progress = u
                    )
                )
            }
        }
        return points
    }

    internal fun getOrCompile(trick: JugglingTrick): CompiledTrick {
        return compiledCache.getOrPut(trick.id) { compileTrick(trick) }
    }

    private fun compileTrick(trick: JugglingTrick): CompiledTrick {
        val period = trick.throws.size
        val ballAtBeat = mutableMapOf<Int, Int>()
        var nextBallId = 0

        // Simulate enough beats to stabilize and find exact repeating cycle
        val maxSimBeats = period * trick.ballCount * 4 + 24
        val rawThrows = mutableListOf<Triple<Int, Int, ThrowSpec>>() // (beat, ballId, spec)

        for (beat in 0 until maxSimBeats) {
            val spec = trick.throws[beat % period]
            if (spec.siteswap <= 0) continue
            val ballId = ballAtBeat[beat] ?: run {
                val assigned = nextBallId++
                assigned
            }
            ballAtBeat[beat + spec.siteswap] = ballId
            rawThrows.add(Triple(beat, ballId, spec))
        }

        // Determine exact repeating period (multiple of pattern period where ball assignments repeat)
        val cycleBeats = findCyclePeriod(ballAtBeat, period, trick.ballCount)
        val eventsByBall = mutableMapOf<Int, MutableList<BallEvent>>()

        for (ballIndex in 0 until trick.ballCount) {
            val ballThrows = rawThrows.filter { it.second == ballIndex }
            val cycleEvents = mutableListOf<BallEvent>()
            for (i in 0 until ballThrows.size - 1) {
                val (beat, _, spec) = ballThrows[i]
                if (beat >= cycleBeats) break
                val (nextBeat, _, nextSpec) = ballThrows[i + 1]
                val catchBeat = nextBeat - trick.dwellRatio
                cycleEvents.add(
                    BallEvent(
                        ballIndex = ballIndex,
                        throwBeat = beat,
                        catchBeat = catchBeat,
                        nextThrowBeat = nextBeat,
                        spec = spec,
                        nextSpec = nextSpec
                    )
                )
            }
            eventsByBall[ballIndex] = cycleEvents
        }

        return CompiledTrick(
            trick = trick,
            cycleBeats = cycleBeats,
            eventsByBall = eventsByBall,
            beatDurationSec = 60f / trick.bpm
        )
    }

    private fun findCyclePeriod(
        ballAtBeat: Map<Int, Int>,
        patternPeriod: Int,
        ballCount: Int
    ): Int {
        // Check multiples of patternPeriod starting from patternPeriod
        val maxHeight = ballCount + 2
        val baseOffset = patternPeriod * 2
        var candidate = patternPeriod
        while (candidate <= patternPeriod * ballCount * 3) {
            var matches = true
            for (delta in 0 until maxHeight) {
                val a = ballAtBeat[baseOffset + delta]
                val b = ballAtBeat[baseOffset + candidate + delta]
                if (a != b) {
                    matches = false
                    break
                }
            }
            if (matches) return candidate
            candidate += patternPeriod
        }
        return patternPeriod * ballCount
    }

    private fun findActiveEvent(
        events: List<BallEvent>,
        wrappedBeat: Float,
        cycle: Float
    ): BallEvent? {
        for (event in events) {
            val local = unwrapBeatForEvent(wrappedBeat, event.throwBeat.toFloat(), cycle)
            if (local >= event.throwBeat && local < event.nextThrowBeat) {
                return event
            }
        }
        return events.firstOrNull()
    }

    private fun unwrapBeatForEvent(wrappedBeat: Float, startBeat: Float, cycle: Float): Float {
        return if (wrappedBeat < startBeat) wrappedBeat + cycle else wrappedBeat
    }

    private fun pulseAround(distanceBeats: Float, width: Float): Float {
        val d = abs(distanceBeats)
        if (d > width * 2.5f) return 0f
        return exp(-(d * d) / (2f * width * width * 0.25f)).coerceIn(0f, 1f)
    }

    private fun smoothStep(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    private fun positiveMod(value: Float, modulus: Float): Float {
        val m = value % modulus
        return if (m < 0f) m + modulus else m
    }

    private fun positiveMod(value: Int, modulus: Int): Int {
        val m = value % modulus
        return if (m < 0) m + modulus else m
    }
}
