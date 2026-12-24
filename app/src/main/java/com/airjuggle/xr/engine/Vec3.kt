package com.airjuggle.xr.engine

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Immutable 3D vector in meters using Android XR's right-handed coordinate system:
 * +X = right, +Y = up, -Z = forward (away from user).
 */
data class Vec3(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
) {
    operator fun plus(other: Vec3): Vec3 = Vec3(x + other.x, y + other.y, z + other.z)

    operator fun minus(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)

    operator fun times(scalar: Float): Vec3 = Vec3(x * scalar, y * scalar, z * scalar)

    fun distanceTo(other: Vec3): Float {
        val dx = x - other.x
        val dy = y - other.y
        val dz = z - other.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    /**
     * Rotates this vector around the vertical Y axis by [angleDegrees].
     */
    fun rotateY(angleDegrees: Float): Vec3 {
        val rad = Math.toRadians(angleDegrees.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return Vec3(
            x = x * c + z * s,
            y = y,
            z = -x * s + z * c
        )
    }

    companion object {
        val ZERO = Vec3(0f, 0f, 0f)

        fun lerp(start: Vec3, end: Vec3, fraction: Float): Vec3 {
            val t = fraction.coerceIn(0f, 1f)
            return Vec3(
                x = start.x + (end.x - start.x) * t,
                y = start.y + (end.y - start.y) * t,
                z = start.z + (end.z - start.z) * t
            )
        }
    }
}
