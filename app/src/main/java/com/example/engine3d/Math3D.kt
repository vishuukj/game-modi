package com.example.engine3d

import android.opengl.Matrix
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun lengthXZ(): Float = sqrt(x * x + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 0f)
    }
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
}

fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
fun lerpVec3(a: Vec3, b: Vec3, t: Float): Vec3 = Vec3(
    lerp(a.x, b.x, t),
    lerp(a.y, b.y, t),
    lerp(a.z, b.z, t),
)
fun damp(current: Float, target: Float, lambda: Float, dt: Float): Float =
    lerp(current, target, 1f - kotlin.math.exp(-lambda * dt))

fun dampAngleDeg(current: Float, target: Float, lambda: Float, dt: Float): Float {
    var diff = ((target - current + 540f) % 360f) - 180f
    if (diff < -180f) diff += 360f
    return current + diff * (1f - kotlin.math.exp(-lambda * dt))
}

fun clamp(v: Float, lo: Float, hi: Float): Float = if (v < lo) lo else if (v > hi) hi else v

object Mat4 {
    fun identity(): FloatArray = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
    fun copy(src: FloatArray, dst: FloatArray) = System.arraycopy(src, 0, dst, 0, 16)
    fun mul(out: FloatArray, a: FloatArray, b: FloatArray) = Matrix.multiplyMM(out, 0, a, 0, b, 0)
    fun translate(m: FloatArray, x: Float, y: Float, z: Float) = Matrix.translateM(m, 0, x, y, z)
    fun rotate(m: FloatArray, deg: Float, ax: Float, ay: Float, az: Float) {
        if (abs(deg) > 0.001f) Matrix.rotateM(m, 0, deg, ax, ay, az)
    }
    fun scale(m: FloatArray, x: Float, y: Float, z: Float) = Matrix.scaleM(m, 0, x, y, z)
    fun perspective(out: FloatArray, fovDeg: Float, aspect: Float, near: Float, far: Float) =
        Matrix.perspectiveM(out, 0, fovDeg, aspect, near, far)
    fun lookAt(out: FloatArray, eye: Vec3, center: Vec3, up: Vec3 = Vec3(0f, 1f, 0f)) =
        Matrix.setLookAtM(out, 0, eye.x, eye.y, eye.z, center.x, center.y, center.z, up.x, up.y, up.z)
}

fun degToRad(d: Float): Float = d * (Math.PI.toFloat() / 180f)
fun radToDeg(r: Float): Float = r * (180f / Math.PI.toFloat())
fun sinD(d: Float): Float = sin(degToRad(d))
fun cosD(d: Float): Float = cos(degToRad(d))
