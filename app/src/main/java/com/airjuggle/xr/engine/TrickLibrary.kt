package com.airjuggle.xr.engine

/**
 * Curated library of 6 foundational and iconic juggling tricks with authentic siteswap
 * timing, 3D hand scoop offsets, and progressive step-by-step drills.
 */
object TrickLibrary {

    val tricks: List<JugglingTrick> = listOf(
        cascade(),
        jugglersTennis(),
        reverseCascade(),
        halfShower(),
        millsMess(),
        fourBallFountain()
    )

    fun byId(id: String): JugglingTrick = tricks.firstOrNull { it.id == id } ?: tricks.first()

    private fun cascade(): JugglingTrick = JugglingTrick(
        id = "cascade",
        name = "3-Ball Cascade",
        siteswapLabel = "Siteswap 3",
        ballCount = 3,
        difficulty = Difficulty.BEGINNER,
        bpm = 175f,
        dwellRatio = 0.62f,
        summary = "The foundation of 3-ball juggling. Hands alternate inside-out scoops, launching each ball to eye level in a smooth figure-8.",
        keyTip = "Look near the top peaks of the arcs, not at your hands. Release every throw from near your midline.",
        commonMistake = "Throwing forward away from your body — keep your elbows relaxed by your ribs and toss straight up in a flat plane.",
        throws = listOf(
            ThrowSpec(
                siteswap = 3,
                hand = Hand.RIGHT,
                throwOffset = Vec3(0.11f, 0.0f, 0.0f),
                catchOffset = Vec3(-0.27f, -0.02f, 0.0f),
                cueText = "RIGHT scoops inside → arc to eye level"
            ),
            ThrowSpec(
                siteswap = 3,
                hand = Hand.LEFT,
                throwOffset = Vec3(-0.11f, 0.0f, 0.0f),
                catchOffset = Vec3(0.27f, -0.02f, 0.0f),
                cueText = "LEFT scoops inside → mirror arc across"
            )
        ),
        drills = listOf(
            DrillStage(
                id = "cascade_1",
                title = "1. Single-Ball Arc",
                subtitle = "1 ball · Aim & peak height",
                instruction = "Track the single Coral ball. Match its exact peak height at eye level and soft outside catch.",
                activeBallIndices = setOf(0),
                recommendedSpeed = 0.75f
            ),
            DrillStage(
                id = "cascade_2",
                title = "2. Two-Ball Exchange",
                subtitle = "2 balls · Throw-throw rhythm",
                instruction = "Throw the second ball as the first reaches its peak. Never hand a ball horizontally across!",
                activeBallIndices = setOf(0, 1),
                recommendedSpeed = 0.70f
            ),
            DrillStage(
                id = "cascade_full",
                title = "3. Full 3-Ball Cascade",
                subtitle = "3 balls · Continuous figure-8",
                instruction = "Keep an even 1-2-3-4 rhythm. Follow the glowing hand rings and audio ticks at 0.6x first, then speed up.",
                activeBallIndices = setOf(0, 1, 2),
                recommendedSpeed = 0.85f
            )
        )
    )

    private fun jugglersTennis(): JugglingTrick = JugglingTrick(
        id = "tennis",
        name = "Juggler's Tennis",
        siteswapLabel = "Siteswap 3 (1 Over)",
        ballCount = 3,
        difficulty = Difficulty.BEGINNER,
        bpm = 172f,
        dwellRatio = 0.60f,
        summary = "One highlighted ball (Coral) continually arcs back and forth OVER the top of a standard cascade like a tennis ball over a net.",
        keyTip = "Keep the two Cyan/Gold cascade balls steady underneath. Only the Coral ball throws from the outside over the top.",
        commonMistake = "Rushing the under-throws while watching the over-ball. Keep the exact same beat tempo as Cascade!",
        throws = listOf(
            // Beat 0: Ball 0 (Coral) - OVER THE TOP (Right -> Left)
            ThrowSpec(
                siteswap = 3,
                hand = Hand.RIGHT,
                throwOffset = Vec3(0.28f, 0.02f, 0.03f),
                catchOffset = Vec3(-0.28f, 0.0f, 0.03f),
                apexBoostMeters = 0.16f,
                arcZCurve = 0.04f,
                isHighlight = true,
                cueText = "OVER THE TOP! Right arcs Coral ball outside → Left"
            ),
            // Beat 1: Ball 1 (Cyan) - under cascade (Left -> Right)
            ThrowSpec(
                siteswap = 3,
                hand = Hand.LEFT,
                throwOffset = Vec3(-0.11f, -0.02f, -0.02f),
                catchOffset = Vec3(0.24f, -0.03f, -0.02f),
                apexBoostMeters = -0.04f,
                cueText = "LEFT throws regular cascade underneath"
            ),
            // Beat 2: Ball 2 (Gold) - under cascade (Right -> Left)
            ThrowSpec(
                siteswap = 3,
                hand = Hand.RIGHT,
                throwOffset = Vec3(0.11f, -0.02f, -0.02f),
                catchOffset = Vec3(-0.24f, -0.03f, -0.02f),
                apexBoostMeters = -0.04f,
                cueText = "RIGHT throws regular cascade underneath"
            ),
            // Beat 3: Ball 0 (Coral) - OVER THE TOP (Left -> Right)
            ThrowSpec(
                siteswap = 3,
                hand = Hand.LEFT,
                throwOffset = Vec3(-0.28f, 0.02f, 0.03f),
                catchOffset = Vec3(0.28f, 0.0f, 0.03f),
                apexBoostMeters = 0.16f,
                arcZCurve = 0.04f,
                isHighlight = true,
                cueText = "OVER THE TOP! Left arcs Coral ball back → Right"
            ),
            // Beat 4: Ball 1 (Cyan) - under cascade (Right -> Left)
            ThrowSpec(
                siteswap = 3,
                hand = Hand.RIGHT,
                throwOffset = Vec3(0.11f, -0.02f, -0.02f),
                catchOffset = Vec3(-0.24f, -0.03f, -0.02f),
                apexBoostMeters = -0.04f,
                cueText = "RIGHT throws regular cascade underneath"
            ),
            // Beat 5: Ball 2 (Gold) - under cascade (Left -> Right)
            ThrowSpec(
                siteswap = 3,
                hand = Hand.LEFT,
                throwOffset = Vec3(-0.11f, -0.02f, -0.02f),
                catchOffset = Vec3(0.24f, -0.03f, -0.02f),
                apexBoostMeters = -0.04f,
                cueText = "LEFT throws regular cascade underneath"
            )
        ),
        drills = listOf(
            DrillStage(
                id = "tennis_over_only",
                title = "1. Track the Tennis Ball",
                subtitle = "1 ball · Outside-to-outside over-arc",
                instruction = "Follow only the Coral over-ball as it sweeps wide outside the pattern on every 3rd beat.",
                activeBallIndices = setOf(0),
                recommendedSpeed = 0.70f
            ),
            DrillStage(
                id = "tennis_two",
                title = "2. Over + One Under",
                subtitle = "2 balls · Timing the outside toss",
                instruction = "Notice how the Coral ball arcs cleanly above the Cyan ball without colliding.",
                activeBallIndices = setOf(0, 1),
                recommendedSpeed = 0.70f
            ),
            DrillStage(
                id = "tennis_full",
                title = "3. Full Juggler's Tennis",
                subtitle = "3 balls · Accent chime on every over-throw",
                instruction = "Listen for the higher chime — that's your cue to launch the Coral ball over the top!",
                activeBallIndices = setOf(0, 1, 2),
                recommendedSpeed = 0.85f
            )
        )
    )

    private fun reverseCascade(): JugglingTrick = JugglingTrick(
        id = "reverse_cascade",
        name = "Reverse Cascade",
        siteswapLabel = "Siteswap 3 (Outside-In)",
        ballCount = 3,
        difficulty = Difficulty.INTERMEDIATE,
        bpm = 174f,
        dwellRatio = 0.60f,
        summary = "Every ball is thrown from the outside over the top and caught near the center, spinning your hand circles in reverse.",
        keyTip = "Think of it as Juggler's Tennis where ALL three balls go over the top. Catch softly inside, scoop out wide to throw.",
        commonMistake = "Collisions at the center peak — throw slightly wider from the outside and catch slightly lower inside.",
        throws = listOf(
            ThrowSpec(
                siteswap = 3,
                hand = Hand.RIGHT,
                throwOffset = Vec3(0.29f, 0.01f, 0.01f),
                catchOffset = Vec3(-0.12f, -0.02f, -0.01f),
                apexBoostMeters = 0.06f,
                cueText = "RIGHT throws from OUTSIDE → catch inside Left"
            ),
            ThrowSpec(
                siteswap = 3,
                hand = Hand.LEFT,
                throwOffset = Vec3(-0.29f, 0.01f, -0.01f),
                catchOffset = Vec3(0.12f, -0.02f, 0.01f),
                apexBoostMeters = 0.06f,
                cueText = "LEFT throws from OUTSIDE → catch inside Right"
            )
        ),
        drills = listOf(
            DrillStage(
                id = "rev_1",
                title = "1. Outside-In Scoop",
                subtitle = "1 ball · Reverse hand circle",
                instruction = "Notice the hand ring now circles outward to release and pulls inward to catch.",
                activeBallIndices = setOf(0),
                recommendedSpeed = 0.75f
            ),
            DrillStage(
                id = "rev_2",
                title = "2. Reverse 2-Ball Exchange",
                subtitle = "2 balls · Over-over crossing",
                instruction = "Both throws go over the outside. Keep the second throw slightly tucked beneath the descending first ball.",
                activeBallIndices = setOf(0, 1),
                recommendedSpeed = 0.65f
            ),
            DrillStage(
                id = "rev_full",
                title = "3. Full Reverse Cascade",
                subtitle = "3 balls · Continuous outside throws",
                instruction = "Stay tall and rhythmic. Try Side 45° view to see how the hand scoops reverse direction.",
                activeBallIndices = setOf(0, 1, 2),
                recommendedSpeed = 0.85f
            )
        )
    )

    private fun halfShower(): JugglingTrick = JugglingTrick(
        id = "half_shower",
        name = "Half-Shower",
        siteswapLabel = "Siteswap 3 (High / Low)",
        ballCount = 3,
        difficulty = Difficulty.INTERMEDIATE,
        bpm = 178f,
        dwellRatio = 0.58f,
        summary = "An asymmetric pattern where your right hand always throws high over-the-top and your left hand fires a crisp cascade underneath.",
        keyTip = "Give the right-hand high throw extra height and an outside scoop so the left-hand throw glides freely underneath.",
        commonMistake = "Making the left-hand throw too high — keep it compact so the two streams stay clearly separated.",
        throws = listOf(
            ThrowSpec(
                siteswap = 3,
                hand = Hand.RIGHT,
                throwOffset = Vec3(0.28f, 0.03f, 0.02f),
                catchOffset = Vec3(-0.27f, 0.0f, 0.02f),
                apexBoostMeters = 0.22f,
                arcZCurve = 0.03f,
                isHighlight = true,
                cueText = "RIGHT HIGH OVER! Tall outside arc → Left"
            ),
            ThrowSpec(
                siteswap = 3,
                hand = Hand.LEFT,
                throwOffset = Vec3(-0.12f, -0.04f, -0.02f),
                catchOffset = Vec3(0.18f, -0.04f, -0.02f),
                apexBoostMeters = -0.16f,
                arcZCurve = -0.03f,
                isHighlight = false,
                cueText = "LEFT LOW UNDER! Quick compact pass → Right"
            )
        ),
        drills = listOf(
            DrillStage(
                id = "hs_2",
                title = "1. High / Low 2-Ball Drill",
                subtitle = "2 balls · Asymmetric height contrast",
                instruction = "Practice launching high from Right, then immediately tucking a low throw from Left underneath.",
                activeBallIndices = setOf(0, 1),
                recommendedSpeed = 0.70f
            ),
            DrillStage(
                id = "hs_full",
                title = "2. Full Half-Shower",
                subtitle = "3 balls · Continuous circular flow",
                instruction = "Watch how the balls appear to revolve in one big circle even though the beat stays evenly spaced!",
                activeBallIndices = setOf(0, 1, 2),
                recommendedSpeed = 0.85f
            )
        )
    )

    private fun millsMess(): JugglingTrick = JugglingTrick(
        id = "mills_mess",
        name = "Mills Mess",
        siteswapLabel = "Siteswap 3 (Cross-Arm Weave)",
        ballCount = 3,
        difficulty = Difficulty.ADVANCED,
        bpm = 164f,
        dwellRatio = 0.62f,
        summary = "The iconic flowing arm-crossing weave! Your arms alternate Right-over-Left and Left-over-Right while balls cascade under the top arm.",
        keyTip = "Remember the 3-beat mantra on each side: Crossed Top → Under-Arm → Uncross, then mirror to the other side.",
        commonMistake = "Uncrossing too early before the under-arm throw clears. Slow down to 0.4x and watch the glowing hand rings!",
        throws = listOf(
            // Beat 0: R crossed OVER L on the left side -> lands at L before beat 3
            ThrowSpec(
                siteswap = 3,
                hand = Hand.RIGHT,
                throwOffset = Vec3(-0.16f, 0.03f, 0.05f),
                catchOffset = Vec3(-0.20f, 0.0f, 0.02f),
                apexBoostMeters = 0.04f,
                arcZCurve = 0.03f,
                isHighlight = true,
                cueText = "RIGHT crossed OVER left → scoop up from left"
            ),
            // Beat 1: L tucked UNDER R on the right side -> lands at R before beat 4
            ThrowSpec(
                siteswap = 3,
                hand = Hand.LEFT,
                throwOffset = Vec3(0.16f, -0.06f, -0.05f),
                catchOffset = Vec3(-0.18f, -0.04f, -0.04f),
                apexBoostMeters = -0.03f,
                arcZCurve = -0.04f,
                cueText = "LEFT under-arm throw → tuck underneath Right"
            ),
            // Beat 2: R uncrosses back to right side -> lands at L before beat 5
            ThrowSpec(
                siteswap = 3,
                hand = Hand.RIGHT,
                throwOffset = Vec3(0.24f, -0.01f, 0.0f),
                catchOffset = Vec3(-0.22f, -0.01f, 0.0f),
                cueText = "RIGHT uncrosses wide → prepare Left-over-Right"
            ),
            // Beat 3: L crossed OVER R on the right side -> lands at R before beat 6 (0)
            ThrowSpec(
                siteswap = 3,
                hand = Hand.LEFT,
                throwOffset = Vec3(0.16f, 0.03f, 0.05f),
                catchOffset = Vec3(0.20f, 0.0f, 0.02f),
                apexBoostMeters = 0.04f,
                arcZCurve = 0.03f,
                isHighlight = true,
                cueText = "LEFT crossed OVER right → scoop up from right"
            ),
            // Beat 4: R tucked UNDER L on the left side -> lands at L before beat 7 (1)
            ThrowSpec(
                siteswap = 3,
                hand = Hand.RIGHT,
                throwOffset = Vec3(-0.16f, -0.06f, -0.05f),
                catchOffset = Vec3(0.18f, -0.04f, -0.04f),
                apexBoostMeters = -0.03f,
                arcZCurve = -0.04f,
                cueText = "RIGHT under-arm throw → tuck underneath Left"
            ),
            // Beat 5: L uncrosses back to left side -> lands at R before beat 8 (2)
            ThrowSpec(
                siteswap = 3,
                hand = Hand.LEFT,
                throwOffset = Vec3(-0.24f, -0.01f, 0.0f),
                catchOffset = Vec3(0.22f, -0.01f, 0.0f),
                cueText = "LEFT uncrosses wide → prepare Right-over-Left"
            )
        ),
        drills = listOf(
            DrillStage(
                id = "mm_1",
                title = "1. Hand-Weave Dry Run",
                subtitle = "1 ball · Master the arm crossings",
                instruction = "Put speed to 0.45x in POV mode and trace the glowing Left & Right hand rings with your own hands.",
                activeBallIndices = setOf(0),
                recommendedSpeed = 0.50f
            ),
            DrillStage(
                id = "mm_2",
                title = "2. Cross + Under-Arm Pair",
                subtitle = "2 balls · Under-arm clearance",
                instruction = "Use Side 45° view to see how the under-arm throw stays slightly closer to your chest than the top arm.",
                activeBallIndices = setOf(0, 1),
                recommendedSpeed = 0.55f
            ),
            DrillStage(
                id = "mm_full",
                title = "3. Full Mills Mess",
                subtitle = "3 balls · Hypnotic 6-beat weave",
                instruction = "Let your shoulders stay loose and follow the continuous flowing wave from side to side!",
                activeBallIndices = setOf(0, 1, 2),
                recommendedSpeed = 0.70f
            )
        )
    )

    private fun fourBallFountain(): JugglingTrick = JugglingTrick(
        id = "fountain_4",
        name = "4-Ball Fountain",
        siteswapLabel = "Siteswap 4 (Async)",
        ballCount = 4,
        difficulty = Difficulty.ADVANCED,
        bpm = 205f,
        dwellRatio = 0.60f,
        summary = "Four balls never cross the midline! Each hand independently juggles 2 balls in an out-of-phase inside-out circle.",
        keyTip = "Master 2-in-one-hand on both Left and Right separately first. Then start Right, and launch Left half a beat later.",
        commonMistake = "Letting balls drift toward the center — keep a clean vertical lane down the middle so Left and Right stay separate.",
        throws = listOf(
            ThrowSpec(
                siteswap = 4,
                hand = Hand.RIGHT,
                throwOffset = Vec3(0.15f, 0.0f, 0.0f),
                catchOffset = Vec3(0.32f, -0.02f, 0.0f),
                apexBoostMeters = -0.10f,
                cueText = "RIGHT inside → vertical column back to Right outside"
            ),
            ThrowSpec(
                siteswap = 4,
                hand = Hand.LEFT,
                throwOffset = Vec3(-0.15f, 0.0f, 0.0f),
                catchOffset = Vec3(-0.32f, -0.02f, 0.0f),
                apexBoostMeters = -0.10f,
                cueText = "LEFT inside → vertical column back to Left outside"
            )
        ),
        drills = listOf(
            DrillStage(
                id = "f4_right",
                title = "1. Right Hand 2-in-1",
                subtitle = "2 balls (Right) · Same-hand circle",
                instruction = "Only the 2 Right-hand balls are active. Scoop inside, throw straight up, catch outside with the same hand.",
                activeBallIndices = setOf(0, 2),
                recommendedSpeed = 0.75f
            ),
            DrillStage(
                id = "f4_left",
                title = "2. Left Hand 2-in-1",
                subtitle = "2 balls (Left) · Non-dominant hand",
                instruction = "Train your Left hand to match the exact height and crisp tempo of your Right hand.",
                activeBallIndices = setOf(1, 3),
                recommendedSpeed = 0.75f
            ),
            DrillStage(
                id = "f4_full",
                title = "3. Full 4-Ball Fountain",
                subtitle = "4 balls · Async alternating columns",
                instruction = "Listen to the steady Right-Left-Right-Left metronome — balls stay strictly on their own sides!",
                activeBallIndices = setOf(0, 1, 2, 3),
                recommendedSpeed = 0.80f
            )
        )
    )
}
