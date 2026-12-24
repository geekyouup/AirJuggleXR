package com.airjuggle.xr.xr

import androidx.xr.runtime.Session
import androidx.xr.runtime.math.Pose
import androidx.xr.runtime.math.Quaternion
import androidx.xr.runtime.math.Vector3
import androidx.xr.scenecore.Entity
import androidx.xr.scenecore.GltfModel
import androidx.xr.scenecore.GltfModelEntity
import androidx.xr.scenecore.SpatialCapability
import androidx.xr.scenecore.scene
import com.airjuggle.xr.engine.BallColor
import com.airjuggle.xr.engine.Hand
import com.airjuggle.xr.engine.SimulationFrame
import com.airjuggle.xr.engine.ViewPerspective
import java.nio.file.Paths

/**
 * Manages the live 3D Jetpack SceneCore entity hierarchy for the AirJuggle XR stage:
 * - Root [Entity] positioned according to POV or Third-Person perspective + calibration
 * - 4 colored PBR [GltfModelEntity] juggling balls
 * - Left & Right glowing hand target rings that track hand scoops and pulse on throw/catch beats
 * - Pooled 3D parabolic trajectory guide beads (standard + highlight arcs)
 */
class JugglingSceneController(private val session: Session) {

    companion object {
        private const val MAX_GUIDE_BEADS = 56
    }

    private var stageRoot: Entity? = null
    private val ballEntities = mutableListOf<GltfModelEntity>()
    private var leftHandRing: GltfModelEntity? = null
    private var rightHandRing: GltfModelEntity? = null
    private val standardGuideBeads = mutableListOf<GltfModelEntity>()
    private val highlightGuideBeads = mutableListOf<GltfModelEntity>()

    var isReady: Boolean = false
        private set

    fun handEntityFor(hand: Hand): Entity? = when (hand) {
        Hand.LEFT -> leftHandRing
        Hand.RIGHT -> rightHandRing
    }

    /**
     * Loads all `.glb` models asynchronously and populates the SceneCore scene graph.
     */
    suspend fun initialize(): Boolean {
        if (isReady) return true
        if (!session.scene.spatialCapabilities.contains(SpatialCapability.SPATIAL_3D_CONTENT)) {
            return false
        }

        return runCatching {
            val root = Entity.create(
                session = session,
                name = "AirJuggleStageRoot",
                pose = Pose.Identity,
                parent = session.scene.activitySpace
            )
            stageRoot = root

            // Load juggling ball models
            for (color in BallColor.entries) {
                val model = GltfModel.create(session, Paths.get(color.modelAssetPath))
                val entity = GltfModelEntity.create(session, model, Pose.Identity)
                entity.parent = root
                entity.setEnabled(false)
                ballEntities.add(entity)
            }

            // Load glowing hand rings
            val leftRingModel = GltfModel.create(session, Paths.get("models", "hand_ring_left.glb"))
            val rightRingModel = GltfModel.create(session, Paths.get("models", "hand_ring_right.glb"))

            leftHandRing = GltfModelEntity.create(session, leftRingModel, Pose.Identity).apply {
                parent = root
            }
            rightHandRing = GltfModelEntity.create(session, rightRingModel, Pose.Identity).apply {
                parent = root
            }

            // Load trajectory guide beads (pooled)
            val beadModel = GltfModel.create(session, Paths.get("models", "arc_marker.glb"))
            val highlightModel = GltfModel.create(session, Paths.get("models", "arc_marker_highlight.glb"))

            repeat(MAX_GUIDE_BEADS) {
                val bead = GltfModelEntity.create(session, beadModel, Pose.Identity).apply {
                    parent = root
                    setEnabled(false)
                }
                standardGuideBeads.add(bead)
            }
            repeat(MAX_GUIDE_BEADS / 2) {
                val hlBead = GltfModelEntity.create(session, highlightModel, Pose.Identity).apply {
                    parent = root
                    setEnabled(false)
                }
                highlightGuideBeads.add(hlBead)
            }

            isReady = true
            true
        }.getOrElse {
            dispose()
            false
        }
    }

    /**
     * Applies the current simulation snapshot, perspective, and calibration offsets to the 3D entities.
     */
    fun update(
        frame: SimulationFrame,
        perspective: ViewPerspective,
        distanceAdjustMeters: Float,
        heightAdjustMeters: Float,
        yawAdjustDegrees: Float,
        showHandRings: Boolean,
        showTrajectoryGuides: Boolean
    ) {
        val root = stageRoot ?: return
        if (!isReady) return

        val base = perspective.defaultStageOffset
        val stagePos = Vector3(
            base.x,
            base.y + heightAdjustMeters,
            base.z - distanceAdjustMeters
        )
        val totalYaw = perspective.defaultYawDegrees + yawAdjustDegrees
        val stageRot = Quaternion.fromEulerAngles(0f, totalYaw, 0f)
        root.setPose(Pose(stagePos, stageRot))
        root.setScale(perspective.stageScale)

        // Update balls
        for (i in ballEntities.indices) {
            val entity = ballEntities[i]
            val snapshot = frame.balls.getOrNull(i)
            if (snapshot == null || !snapshot.isVisible) {
                entity.setEnabled(false)
            } else {
                entity.setEnabled(true)
                val p = snapshot.position
                val spinAngle = if (snapshot.inAir) snapshot.flightProgress * 220f else 0f
                entity.setPose(
                    Pose(
                        Vector3(p.x, p.y, p.z),
                        Quaternion.fromEulerAngles(spinAngle, 0f, 0f)
                    )
                )
                val highlightScale = if (snapshot.isHighlight) 1.14f else 1.0f
                entity.setScale(highlightScale)
            }
        }

        // Update glowing Left & Right hand rings
        leftHandRing?.let { ring ->
            ring.setEnabled(showHandRings)
            if (showHandRings) {
                val lh = frame.leftHand
                val pulseScale = 1.0f + lh.throwPulse * 0.42f + lh.catchPulse * 0.18f
                val tiltZ = -12f * lh.throwPulse
                ring.setPose(
                    Pose(
                        Vector3(lh.position.x, lh.position.y - 0.032f, lh.position.z),
                        Quaternion.fromEulerAngles(0f, 0f, tiltZ)
                    )
                )
                ring.setScale(pulseScale)
            }
        }

        rightHandRing?.let { ring ->
            ring.setEnabled(showHandRings)
            if (showHandRings) {
                val rh = frame.rightHand
                val pulseScale = 1.0f + rh.throwPulse * 0.42f + rh.catchPulse * 0.18f
                val tiltZ = 12f * rh.throwPulse
                ring.setPose(
                    Pose(
                        Vector3(rh.position.x, rh.position.y - 0.032f, rh.position.z),
                        Quaternion.fromEulerAngles(0f, 0f, tiltZ)
                    )
                )
                ring.setScale(pulseScale)
            }
        }

        // Update 3D parabolic trajectory guides
        var stdIdx = 0
        var hlIdx = 0
        if (showTrajectoryGuides) {
            for (pt in frame.trajectoryGuides) {
                if (pt.isHighlight) {
                    if (hlIdx < highlightGuideBeads.size) {
                        val bead = highlightGuideBeads[hlIdx++]
                        bead.setEnabled(true)
                        bead.setPose(Pose(Vector3(pt.position.x, pt.position.y, pt.position.z), Quaternion.Identity))
                    }
                } else {
                    if (stdIdx < standardGuideBeads.size) {
                        val bead = standardGuideBeads[stdIdx++]
                        bead.setEnabled(true)
                        bead.setPose(Pose(Vector3(pt.position.x, pt.position.y, pt.position.z), Quaternion.Identity))
                    }
                }
            }
        }
        for (i in stdIdx until standardGuideBeads.size) {
            standardGuideBeads[i].setEnabled(false)
        }
        for (i in hlIdx until highlightGuideBeads.size) {
            highlightGuideBeads[i].setEnabled(false)
        }
    }

    fun dispose() {
        isReady = false
        ballEntities.forEach { runCatching { it.parent = null } }
        ballEntities.clear()
        runCatching { leftHandRing?.parent = null }
        leftHandRing = null
        runCatching { rightHandRing?.parent = null }
        rightHandRing = null
        standardGuideBeads.forEach { runCatching { it.parent = null } }
        standardGuideBeads.clear()
        highlightGuideBeads.forEach { runCatching { it.parent = null } }
        highlightGuideBeads.clear()
        runCatching { stageRoot?.parent = null }
        stageRoot = null
    }
}
