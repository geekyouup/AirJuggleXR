package com.airjuggle.xr.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JugglingEngineTest {

    private val engine = JugglingEngine()

    @Test
    fun allSixTricksCompileAndEvaluateWithoutNaN() {
        assertEquals(6, TrickLibrary.tricks.size)
        for (trick in TrickLibrary.tricks) {
            val fullDrill = trick.drills.last()
            for (step in 0..120) {
                val beat = step * 0.1f
                val frame = engine.evaluate(trick, fullDrill, beat)
                assertEquals(trick.ballCount, frame.balls.size)
                for (ball in frame.balls) {
                    assertFalse("NaN x in ${trick.id}", ball.position.x.isNaN())
                    assertFalse("NaN y in ${trick.id}", ball.position.y.isNaN())
                    assertFalse("NaN z in ${trick.id}", ball.position.z.isNaN())
                }
                assertFalse(frame.leftHand.position.x.isNaN())
                assertFalse(frame.rightHand.position.x.isNaN())
            }
        }
    }

    @Test
    fun cascadeBallPositionsAreContinuousAcrossBeats() {
        val cascade = TrickLibrary.byId("cascade")
        val fullDrill = cascade.drills.last()
        var prev = engine.evaluate(cascade, fullDrill, 0f)
        val dt = 0.02f
        for (i in 1..300) {
            val curr = engine.evaluate(cascade, fullDrill, i * dt)
            for (b in 0 until cascade.ballCount) {
                val dist = prev.balls[b].position.distanceTo(curr.balls[b].position)
                assertTrue(
                    "Discontinuity for ball $b at beat ${i * dt}: jump=$dist m",
                    dist < 0.08f
                )
            }
            prev = curr
        }
    }

    @Test
    fun jugglersTennisKeepsBallZeroAsHighlightedOverBall() {
        val tennis = TrickLibrary.byId("tennis")
        val fullDrill = tennis.drills.last()
        var ball0Apex = Float.NEGATIVE_INFINITY
        var ball1Apex = Float.NEGATIVE_INFINITY
        for (step in 0..300) {
            val frame = engine.evaluate(tennis, fullDrill, step * 0.02f, includeTrajectoryGuides = false)
            ball0Apex = maxOf(ball0Apex, frame.balls[0].position.y)
            ball1Apex = maxOf(ball1Apex, frame.balls[1].position.y)
            assertTrue("Ball 0 should always be highlighted in Tennis", frame.balls[0].isHighlight)
            assertFalse("Ball 1 should stay underneath in Tennis", frame.balls[1].isHighlight)
        }
        assertTrue(
            "Over-the-top ball ($ball0Apex) must peak higher than under ball ($ball1Apex)",
            ball0Apex > ball1Apex + 0.12f
        )
    }

    @Test
    fun fourBallFountainBallsNeverCrossMidline() {
        val fountain = TrickLibrary.byId("fountain_4")
        val fullDrill = fountain.drills.last()
        for (step in 0..200) {
            val frame = engine.evaluate(fountain, fullDrill, step * 0.02f, includeTrajectoryGuides = false)
            // Balls 0 and 2 belong to Right (+X), Balls 1 and 3 belong to Left (-X)
            assertTrue("Right ball 0 crossed midline", frame.balls[0].position.x > 0.05f)
            assertTrue("Right ball 2 crossed midline", frame.balls[2].position.x > 0.05f)
            assertTrue("Left ball 1 crossed midline", frame.balls[1].position.x < -0.05f)
            assertTrue("Left ball 3 crossed midline", frame.balls[3].position.x < -0.05f)
        }
    }

    @Test
    fun millsMessCrossesArmsAlternately() {
        val mills = TrickLibrary.byId("mills_mess")
        val fullDrill = mills.drills.last()
        // At beat 0.0 right hand is crossed over to the left (-X)
        val beat0 = engine.evaluate(mills, fullDrill, 0.01f, includeTrajectoryGuides = false)
        assertTrue(
            "Right hand should cross over to -X at beat 0 (actual x=${beat0.rightHand.position.x})",
            beat0.rightHand.position.x < -0.05f
        )
        // At beat 3.0 left hand is crossed over to the right (+X)
        val beat3 = engine.evaluate(mills, fullDrill, 3.01f, includeTrajectoryGuides = false)
        assertTrue(
            "Left hand should cross over to +X at beat 3 (actual x=${beat3.leftHand.position.x})",
            beat3.leftHand.position.x > 0.05f
        )
    }

    @Test
    fun drillStageFiltersActiveBallVisibility() {
        val cascade = TrickLibrary.byId("cascade")
        val oneBallDrill = cascade.drills.first()
        val frame = engine.evaluate(cascade, oneBallDrill, 0.5f)
        assertEquals(1, frame.balls.count { it.isVisible })
        assertTrue(frame.balls[0].isVisible)
        assertFalse(frame.balls[1].isVisible)
        assertFalse(frame.balls[2].isVisible)
    }

    @Test
    fun negativeBeatWraparoundWorksForSteppingBackward() {
        val cascade = TrickLibrary.byId("cascade")
        val fullDrill = cascade.drills.last()
        val frame = engine.evaluate(cascade, fullDrill, -1.25f)
        assertEquals(3, frame.balls.size)
        assertTrue(frame.currentBeatIndex >= 0)
    }
}
