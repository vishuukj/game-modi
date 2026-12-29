package com.example.engine3d

import com.example.game.CameraMode
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Cinematic third-person fighting camera with damped tracking, dynamic separation zoom,
 * lock-on mode, special attack orbit, KO slow-motion drama, victory showcase, and shake.
 */
class CameraController3D {
    var eye = Vec3(0f, 3.6f, 9.8f)
        private set
    var target = Vec3(0f, 1.3f, 0f)
        private set

    var sensitivity: Float = 1.0f
    var orbitOffsetDeg: Float = 0f

    private var shakeIntensity: Float = 0f
    private var modeTimer: Float = 0f

    fun triggerShake(intensity: Float) {
        shakeIntensity = maxOf(shakeIntensity, intensity.coerceIn(0f, 0.65f))
    }

    fun reset() {
        orbitOffsetDeg = 0f
        shakeIntensity = 0f
        modeTimer = 0f
    }

    fun updateShowcase(dt: Float, timeSec: Float) {
        val ang = timeSec * 0.42f + orbitOffsetDeg * 0.01745f
        val desiredEye = Vec3(sin(ang) * 4.2f, 2.05f, cos(ang) * 4.2f)
        val desiredTarget = Vec3(0f, 1.18f, 0f)
        eye = lerpVec3(eye, desiredEye, 1f - kotlin.math.exp(-5f * dt))
        target = lerpVec3(target, desiredTarget, 1f - kotlin.math.exp(-6f * dt))
    }

    fun updateCombat(
        dt: Float,
        p1Pos: Vec3,
        p2Pos: Vec3,
        mode: CameraMode,
        winnerPos: Vec3?,
    ) {
        modeTimer += dt
        val mid = (p1Pos + p2Pos) * 0.5f
        val diff = p2Pos - p1Pos
        val sep = diff.lengthXZ().coerceIn(1.6f, 12.0f)

        // Perpendicular axis to the fighting line keeps both fighters framed side-by-side
        val fightAngle = kotlin.math.atan2(diff.z.toDouble(), diff.x.toDouble()).toFloat()
        val camAngle = fightAngle + (Math.PI.toFloat() * 0.5f) + degToRad(orbitOffsetDeg)

        val desiredEye: Vec3
        val desiredTarget: Vec3
        val lambda: Float

        when (mode) {
            CameraMode.NORMAL -> {
                val dist = clamp(5.0f + sep * 0.72f, 5.6f, 11.4f)
                val height = clamp(2.15f + sep * 0.16f, 2.25f, 3.65f)
                desiredEye = Vec3(
                    mid.x + cos(camAngle) * dist,
                    height + mid.y * 0.25f,
                    mid.z + sin(camAngle) * dist,
                )
                desiredTarget = Vec3(mid.x, 1.25f + mid.y * 0.28f, mid.z)
                lambda = 6.5f * sensitivity
            }
            CameraMode.LOCK_ON -> {
                // Over-the-shoulder tactical lock behind Player 1
                val dirToP2 = diff.normalized()
                desiredEye = Vec3(
                    p1Pos.x - dirToP2.x * 4.4f + cos(camAngle) * 1.4f,
                    2.15f + p1Pos.y * 0.3f,
                    p1Pos.z - dirToP2.z * 4.4f + sin(camAngle) * 1.4f,
                )
                desiredTarget = Vec3(p2Pos.x, 1.28f, p2Pos.z)
                lambda = 7.5f * sensitivity
            }
            CameraMode.SPECIAL_CINEMATIC -> {
                val spin = camAngle + sin(modeTimer * 3.0f) * 0.45f
                desiredEye = Vec3(
                    mid.x + cos(spin) * 4.6f,
                    1.95f,
                    mid.z + sin(spin) * 4.6f,
                )
                desiredTarget = Vec3(mid.x, 1.32f, mid.z)
                lambda = 9.0f
            }
            CameraMode.KNOCKOUT -> {
                val spin = camAngle + modeTimer * 0.55f
                desiredEye = Vec3(
                    mid.x + cos(spin) * 4.8f,
                    1.75f,
                    mid.z + sin(spin) * 4.8f,
                )
                desiredTarget = Vec3(mid.x, 0.95f, mid.z)
                lambda = 5.5f
            }
            CameraMode.VICTORY -> {
                val focus = winnerPos ?: mid
                val spin = modeTimer * 0.68f
                desiredEye = Vec3(
                    focus.x + sin(spin) * 3.8f,
                    1.85f,
                    focus.z + cos(spin) * 3.8f,
                )
                desiredTarget = Vec3(focus.x, 1.25f, focus.z)
                lambda = 5.0f
            }
        }

        // Clamp camera inside stadium bowl walls to prevent clipping
        val clampedDist = desiredEye.lengthXZ()
        val finalEye = if (clampedDist > 12.2f) {
            val s = 12.2f / clampedDist
            Vec3(desiredEye.x * s, desiredEye.y, desiredEye.z * s)
        } else {
            desiredEye
        }

        eye = lerpVec3(eye, Vec3(finalEye.x, finalEye.y.coerceAtLeast(1.1f), finalEye.z), 1f - kotlin.math.exp(-lambda * dt))
        target = lerpVec3(target, desiredTarget, 1f - kotlin.math.exp(-(lambda + 1.5f) * dt))

        if (shakeIntensity > 0.001f) {
            shakeIntensity = (shakeIntensity - dt * 1.9f).coerceAtLeast(0f)
        }
    }

    fun shakenEye(): Vec3 {
        if (shakeIntensity <= 0.001f) return eye
        return Vec3(
            eye.x + (Random.nextFloat() - 0.5f) * shakeIntensity,
            eye.y + (Random.nextFloat() - 0.5f) * shakeIntensity * 0.8f,
            eye.z + (Random.nextFloat() - 0.5f) * shakeIntensity,
        )
    }
}
