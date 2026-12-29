package com.example.engine3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex mesh: [px, py, pz, nx, ny, nz, r, g, b, a] = 10 floats (40 bytes).
 */
class Mesh3D(data: FloatArray, val drawMode: Int = GLES20.GL_TRIANGLES) {
    val vertexCount: Int = data.size / 10
    private val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }

    fun drawLit(aPos: Int, aNormal: Int, aColor: Int) {
        val stride = 40
        buffer.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(aPos)
        buffer.position(3)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(aNormal)
        buffer.position(6)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glDrawArrays(drawMode, 0, vertexCount)
    }

    fun drawFx(aPos: Int, aColor: Int) {
        val stride = 40
        buffer.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(aPos)
        buffer.position(6)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glDrawArrays(drawMode, 0, vertexCount)
    }
}

class MeshBuilder {
    private val list = ArrayList<Float>(1024)

    fun vert(
        px: Float, py: Float, pz: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
    ) {
        list.add(px); list.add(py); list.add(pz)
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len > 1e-5f) {
            list.add(nx / len); list.add(ny / len); list.add(nz / len)
        } else {
            list.add(0f); list.add(1f); list.add(0f)
        }
        list.add(r); list.add(g); list.add(b); list.add(a)
    }

    fun tri(
        x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float,
        x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float,
        x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
    ) {
        vert(x1, y1, z1, nx1, ny1, nz1, r, g, b, a)
        vert(x2, y2, z2, nx2, ny2, nz2, r, g, b, a)
        vert(x3, y3, z3, nx3, ny3, nz3, r, g, b, a)
    }

    fun quadFlat(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        val nx = uy * vz - uz * vy
        val ny = uz * vx - ux * vz
        val nz = ux * vy - uy * vx
        tri(x1, y1, z1, nx, ny, nz, x2, y2, z2, nx, ny, nz, x3, y3, z3, nx, ny, nz, r, g, b, a)
        tri(x1, y1, z1, nx, ny, nz, x3, y3, z3, nx, ny, nz, x4, y4, z4, nx, ny, nz, r, g, b, a)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
    ) {
        val x0 = cx - sx * 0.5f; val x1 = cx + sx * 0.5f
        val y0 = cy - sy * 0.5f; val y1 = cy + sy * 0.5f
        val z0 = cz - sz * 0.5f; val z1 = cz + sz * 0.5f
        quadFlat(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a)
        quadFlat(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a)
        quadFlat(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a)
        quadFlat(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a)
        quadFlat(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, a)
        quadFlat(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a)
    }

    /** Smooth curved ellipsoid (organic heads, hands, muscles, hair crests). */
    fun addEllipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        stacks: Int, slices: Int,
        r: Float, g: Float, b: Float, a: Float = 1f,
        taperBottom: Float = 1f,
    ) {
        for (i in 0 until stacks) {
            val phi0 = (i.toFloat() / stacks) * PI.toFloat() - PI.toFloat() / 2f
            val phi1 = ((i + 1).toFloat() / stacks) * PI.toFloat() - PI.toFloat() / 2f
            val y0 = sin(phi0); val c0 = cos(phi0)
            val y1 = sin(phi1); val c1 = cos(phi1)
            val t0 = if (y0 < 0f) lerp(1f, taperBottom, -y0) else 1f
            val t1 = if (y1 < 0f) lerp(1f, taperBottom, -y1) else 1f
            for (j in 0 until slices) {
                val th0 = (j.toFloat() / slices) * (2f * PI.toFloat())
                val th1 = ((j + 1).toFloat() / slices) * (2f * PI.toFloat())
                val x00 = c0 * cos(th0); val z00 = c0 * sin(th0)
                val x01 = c0 * cos(th1); val z01 = c0 * sin(th1)
                val x10 = c1 * cos(th0); val z10 = c1 * sin(th0)
                val x11 = c1 * cos(th1); val z11 = c1 * sin(th1)

                tri(
                    cx + rx * x00 * t0, cy + ry * y0, cz + rz * z00 * t0, x00, y0, z00,
                    cx + rx * x10 * t1, cy + ry * y1, cz + rz * z10 * t1, x10, y1, z10,
                    cx + rx * x11 * t1, cy + ry * y1, cz + rz * z11 * t1, x11, y1, z11,
                    r, g, b, a,
                )
                tri(
                    cx + rx * x00 * t0, cy + ry * y0, cz + rz * z00 * t0, x00, y0, z00,
                    cx + rx * x11 * t1, cy + ry * y1, cz + rz * z11 * t1, x11, y1, z11,
                    cx + rx * x01 * t0, cy + ry * y0, cz + rz * z01 * t0, x01, y0, z01,
                    r, g, b, a,
                )
            }
        }
    }

    /** Tapered smooth cylinder (torso, arms, legs, arena columns). */
    fun addCylinder(
        cx: Float, yBottom: Float, cz: Float,
        rBottomX: Float, rBottomZ: Float,
        rTopX: Float, rTopZ: Float,
        height: Float, slices: Int,
        r: Float, g: Float, b: Float, a: Float = 1f,
        capBottom: Boolean = true,
        capTop: Boolean = true,
        angleOffset: Float = 0f,
        topAlpha: Float = a,
    ) {
        val yTop = yBottom + height
        for (j in 0 until slices) {
            val th0 = angleOffset + (j.toFloat() / slices) * (2f * PI.toFloat())
            val th1 = angleOffset + ((j + 1).toFloat() / slices) * (2f * PI.toFloat())
            val c0 = cos(th0); val s0 = sin(th0)
            val c1 = cos(th1); val s1 = sin(th1)

            val bx0 = cx + rBottomX * c0; val bz0 = cz + rBottomZ * s0
            val bx1 = cx + rBottomX * c1; val bz1 = cz + rBottomZ * s1
            val tx0 = cx + rTopX * c0; val tz0 = cz + rTopZ * s0
            val tx1 = cx + rTopX * c1; val tz1 = cz + rTopZ * s1

            val ny = (rBottomX - rTopX) / height.coerceAtLeast(0.01f)
            vert(bx0, yBottom, bz0, c0, ny, s0, r, g, b, a)
            vert(bx1, yBottom, bz1, c1, ny, s1, r, g, b, a)
            vert(tx1, yTop, tz1, c1, ny, s1, r, g, b, topAlpha)

            vert(bx0, yBottom, bz0, c0, ny, s0, r, g, b, a)
            vert(tx1, yTop, tz1, c1, ny, s1, r, g, b, topAlpha)
            vert(tx0, yTop, tz0, c0, ny, s0, r, g, b, topAlpha)

            if (capBottom) {
                tri(
                    cx, yBottom, cz, 0f, -1f, 0f,
                    bx1, yBottom, bz1, 0f, -1f, 0f,
                    bx0, yBottom, bz0, 0f, -1f, 0f,
                    r, g, b, a,
                )
            }
            if (capTop) {
                tri(
                    cx, yTop, cz, 0f, 1f, 0f,
                    tx0, yTop, tz0, 0f, 1f, 0f,
                    tx1, yTop, tz1, 0f, 1f, 0f,
                    r, g, b, topAlpha,
                )
            }
        }
    }

    /** Flat horizontal ring (arena mat markings, shockwave pulses). */
    fun addRing(
        cx: Float, y: Float, cz: Float,
        innerR: Float, outerR: Float,
        slices: Int,
        r: Float, g: Float, b: Float, a: Float = 1f,
        angleOffset: Float = 0f,
        outerAlpha: Float = a,
    ) {
        for (j in 0 until slices) {
            val th0 = angleOffset + (j.toFloat() / slices) * (2f * PI.toFloat())
            val th1 = angleOffset + ((j + 1).toFloat() / slices) * (2f * PI.toFloat())
            val c0 = cos(th0); val s0 = sin(th0)
            val c1 = cos(th1); val s1 = sin(th1)

            val ix0 = cx + innerR * c0; val iz0 = cz + innerR * s0
            val ix1 = cx + innerR * c1; val iz1 = cz + innerR * s1
            val ox0 = cx + outerR * c0; val oz0 = cz + outerR * s0
            val ox1 = cx + outerR * c1; val oz1 = cz + outerR * s1

            vert(ix0, y, iz0, 0f, 1f, 0f, r, g, b, a)
            vert(ox0, y, oz0, 0f, 1f, 0f, r, g, b, outerAlpha)
            vert(ox1, y, oz1, 0f, 1f, 0f, r, g, b, outerAlpha)

            vert(ix0, y, iz0, 0f, 1f, 0f, r, g, b, a)
            vert(ox1, y, oz1, 0f, 1f, 0f, r, g, b, outerAlpha)
            vert(ix1, y, iz1, 0f, 1f, 0f, r, g, b, a)
        }
    }

    /** Wireframe box edges (GL_LINES) for Practice Mode hitbox/hurtbox visualization. */
    fun addWireBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, a: Float = 1f) {
        val x0 = cx - sx * 0.5f; val x1 = cx + sx * 0.5f
        val y0 = cy - sy * 0.5f; val y1 = cy + sy * 0.5f
        val z0 = cz - sz * 0.5f; val z1 = cz + sz * 0.5f
        val edges = arrayOf(
            floatArrayOf(x0, y0, z0, x1, y0, z0), floatArrayOf(x1, y0, z0, x1, y0, z1),
            floatArrayOf(x1, y0, z1, x0, y0, z1), floatArrayOf(x0, y0, z1, x0, y0, z0),
            floatArrayOf(x0, y1, z0, x1, y1, z0), floatArrayOf(x1, y1, z0, x1, y1, z1),
            floatArrayOf(x1, y1, z1, x0, y1, z1), floatArrayOf(x0, y1, z1, x0, y1, z0),
            floatArrayOf(x0, y0, z0, x0, y1, z0), floatArrayOf(x1, y0, z0, x1, y1, z0),
            floatArrayOf(x1, y0, z1, x1, y1, z1), floatArrayOf(x0, y0, z1, x0, y1, z1),
        )
        for (e in edges) {
            vert(e[0], e[1], e[2], 0f, 1f, 0f, r, g, b, a)
            vert(e[3], e[4], e[5], 0f, 1f, 0f, r, g, b, a)
        }
    }

    fun build(drawMode: Int = GLES20.GL_TRIANGLES): Mesh3D {
        val arr = FloatArray(list.size)
        for (i in list.indices) arr[i] = list[i]
        return Mesh3D(arr, drawMode)
    }
}
