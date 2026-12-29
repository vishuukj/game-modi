package com.example.engine3d

import android.opengl.GLES20
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates the grand octagonal stadium arena:
 * - Elevated octagon fighting mat with metallic beveled rim, LED strip, corner pads, and center crest
 * - Barrier rails & 4 grand entrance arches
 * - Multi-tier stadium seating bowl & overhead lighting ring with giant Jumbotron screens
 * - Dynamic crowd mesh scaled by GraphicsQuality
 * - Volumetric additive spotlight cones
 */
object StadiumBuilder {
    const val ARENA_RADIUS = 8.4f

    fun buildArenaBase(): Mesh3D {
        val mb = MeshBuilder()
        val octAngle = (PI / 8.0).toFloat()

        // Main dark slate octagonal fighting mat
        mb.addCylinder(
            0f, -0.55f, 0f,
            9.6f, 9.6f, 9.2f, 9.2f, 0.55f, 8,
            0.13f, 0.16f, 0.22f,
            angleOffset = octAngle,
        )
        // Glossy inner ring surface
        mb.addRing(0f, 0.006f, 0f, 0f, 7.6f, 32, 0.14f, 0.17f, 0.24f)
        // Championship center rings
        mb.addRing(0f, 0.012f, 0f, 2.2f, 2.42f, 32, 0.94f, 0.72f, 0.12f)
        mb.addRing(0f, 0.012f, 0f, 0.8f, 0.98f, 24, 0.0f, 0.78f, 0.98f)
        mb.addRing(0f, 0.012f, 0f, 5.4f, 5.56f, 32, 0.24f, 0.30f, 0.44f)
        mb.addRing(0f, 0.012f, 0f, 7.6f, 8.05f, 8, 0.85f, 0.20f, 0.30f, angleOffset = octAngle)

        // Outer P1 (cyan) & P2 (crimson) corner arcs
        mb.addBox(-5.6f, 0.018f, 0f, 1.3f, 0.02f, 3.2f, 0.0f, 0.75f, 1.0f)
        mb.addBox(5.6f, 0.018f, 0f, 1.3f, 0.02f, 3.2f, 1.0f, 0.22f, 0.36f)

        // Deep stadium apron floor below octagon
        mb.addRing(0f, -0.58f, 0f, 8.8f, 30f, 32, 0.04f, 0.055f, 0.09f)

        // 8 Corner Steel Barrier Pylons + glowing top caps
        for (i in 0 until 8) {
            val th = octAngle + i * (2f * PI.toFloat() / 8f)
            val px = cos(th) * 8.85f
            val pz = sin(th) * 8.85f
            mb.addCylinder(px, 0f, pz, 0.22f, 0.22f, 0.18f, 0.18f, 1.35f, 8, 0.18f, 0.22f, 0.30f)
            // Side light accent on pylon
            val isLeft = px < 0f
            val lr = if (isLeft) 0.0f else 1.0f
            val lg = if (isLeft) 0.82f else 0.25f
            val lb = if (isLeft) 1.0f else 0.38f
            mb.addCylinder(px, 1.25f, pz, 0.20f, 0.20f, 0.20f, 0.20f, 0.18f, 8, lr, lg, lb)

            // Horizontal low translucent-look rail bar to next pylon
            val th2 = octAngle + ((i + 1) % 8) * (2f * PI.toFloat() / 8f)
            val nx = cos(th2) * 8.85f
            val nz = sin(th2) * 8.85f
            val mx = (px + nx) * 0.5f
            val mz = (pz + nz) * 0.5f
            val barR = 0.06f
            mb.quadFlat(px, 0.95f - barR, pz, nx, 0.95f - barR, nz, nx, 0.95f + barR, nz, px, 0.95f + barR, pz, 0.28f, 0.35f, 0.48f)
            mb.quadFlat(px, 0.35f - barR, pz, nx, 0.35f - barR, nz, nx, 0.35f + barR, nz, px, 0.35f + barR, pz, 0.20f, 0.26f, 0.38f)
            // Subtle bottom rim trim
            mb.quadFlat(px, 0.02f, pz, nx, 0.02f, nz, nx, 0.14f, nz, px, 0.14f, pz, 0.94f, 0.72f, 0.12f)
            // Mid connector post
            mb.addCylinder(mx, 0f, mz, 0.08f, 0.08f, 0.08f, 0.08f, 1.0f, 6, 0.18f, 0.22f, 0.30f)
        }

        // 4 Towering Stadium Seating Tiers
        for (tier in 0 until 4) {
            val innerR = 11.8f + tier * 3.1f
            val outerR = innerR + 2.9f
            val y = 0.4f + tier * 2.2f
            val shade = 0.07f + tier * 0.014f
            mb.addRing(0f, y, 0f, innerR, outerR, 28, shade, shade + 0.02f, shade + 0.055f)
            mb.addCylinder(0f, y - 2.2f, 0f, innerR, innerR, innerR, innerR, 2.2f, 28, shade * 0.75f, shade * 0.85f, shade * 1.1f, capBottom = false, capTop = false)
            // Glowing tier fascia strip
            val sr = if (tier % 2 == 0) 0.0f else 0.95f
            val sg = if (tier % 2 == 0) 0.72f else 0.22f
            val sb = if (tier % 2 == 0) 0.98f else 0.35f
            mb.addCylinder(0f, y - 0.18f, 0f, innerR - 0.05f, innerR - 0.05f, innerR - 0.05f, innerR - 0.05f, 0.16f, 28, sr, sg, sb, capBottom = false, capTop = false)
        }

        // 4 Overhead Lighting Rig Columns & Roof Ring
        for (i in 0 until 4) {
            val ang = (i * PI / 2.0 + PI / 4.0).toFloat()
            val px = cos(ang) * 14.5f
            val pz = sin(ang) * 14.5f
            mb.addCylinder(px, -0.5f, pz, 0.65f, 0.65f, 0.45f, 0.45f, 15.5f, 8, 0.11f, 0.14f, 0.20f)
        }
        // Suspended steel roof lighting truss ring
        mb.addRing(0f, 13.8f, 0f, 10.2f, 11.4f, 24, 0.13f, 0.16f, 0.22f)
        mb.addRing(0f, 13.5f, 0f, 10.5f, 11.1f, 24, 0.96f, 0.84f, 0.45f)

        // 4 Grand Entrance Tunnel Arches & Suspended Jumbotrons
        for (i in 0 until 4) {
            val ang = (i * PI / 2.0).toFloat()
            val cx = cos(ang) * 11.2f
            val cz = sin(ang) * 11.2f
            val screenColor = when (i) {
                0 -> Triple(1.0f, 0.22f, 0.36f)
                2 -> Triple(0.0f, 0.82f, 1.0f)
                else -> Triple(0.95f, 0.72f, 0.10f)
            }
            // Jumbotron frame hanging high
            val jx = cos(ang) * 14.2f
            val jz = sin(ang) * 14.2f
            if (i == 1 || i == 3) {
                mb.addBox(jx, 9.8f, jz, 7.2f, 3.2f, 0.45f, 0.09f, 0.11f, 0.16f)
                mb.addBox(jx, 9.8f, jz + (if (jz > 0) -0.25f else 0.25f), 6.6f, 2.6f, 0.08f, screenColor.first * 0.7f, screenColor.second * 0.7f, screenColor.third * 0.7f)
            } else {
                mb.addBox(jx, 9.8f, jz, 0.45f, 3.2f, 7.2f, 0.09f, 0.11f, 0.16f)
                mb.addBox(jx + (if (jx > 0) -0.25f else 0.25f), 9.8f, jz, 0.08f, 2.6f, 6.6f, screenColor.first * 0.7f, screenColor.second * 0.7f, screenColor.third * 0.7f)
            }
            // Archway beacon
            mb.addBox(cx, 1.5f, cz, 1.2f, 3.0f, 1.2f, 0.06f, 0.08f, 0.12f)
        }

        return mb.build()
    }

    /** Dynamic LED ring overlaid directly around the octagon rim (changes color on KO/Special). */
    fun buildLedRimMesh(): Mesh3D {
        val mb = MeshBuilder()
        mb.addRing(0f, 0.024f, 0f, 8.05f, 8.55f, 8, 1f, 1f, 1f, angleOffset = (PI / 8.0).toFloat())
        return mb.build()
    }

    /** Batched spectator crowd figures arranged across 4 tiers (zero per-spectator draw calls). */
    fun buildCrowdMesh(count: Int): Mesh3D {
        val mb = MeshBuilder()
        val rng = Random(42)
        val palette = listOf(
            Triple(0.18f, 0.30f, 0.56f),
            Triple(0.58f, 0.18f, 0.26f),
            Triple(0.24f, 0.26f, 0.34f),
            Triple(0.66f, 0.52f, 0.18f),
            Triple(0.16f, 0.46f, 0.42f),
            Triple(0.42f, 0.24f, 0.52f),
        )
        for (i in 0 until count) {
            val tier = i % 4
            val r = 12.2f + tier * 3.1f + rng.nextFloat() * 2.2f
            val ang = (i.toFloat() / count) * 2f * PI.toFloat() + rng.nextFloat() * 0.18f
            val x = cos(ang) * r
            val z = sin(ang) * r
            val y = 0.42f + tier * 2.2f
            val (cr, cg, cb) = palette[rng.nextInt(palette.size)]
            val h = 0.72f + rng.nextFloat() * 0.26f
            // Torso + head silhouette
            mb.addCylinder(x, y, z, 0.20f, 0.16f, 0.22f, 0.18f, h, 5, cr, cg, cb, capBottom = false)
            mb.addEllipsoid(x, y + h + 0.16f, z, 0.13f, 0.15f, 0.13f, 4, 5, 0.76f, 0.58f, 0.48f)
        }
        return mb.build()
    }

    /** Volumetric additive spotlight cones descending from overhead lighting rig. */
    fun buildSpotBeamsMesh(): Mesh3D {
        val mb = MeshBuilder()
        val beamSpecs = listOf(
            Triple(-6.5f, -5.5f, Triple(0.0f, 0.85f, 1.0f)),
            Triple(6.5f, -5.5f, Triple(1.0f, 0.28f, 0.42f)),
            Triple(-6.5f, 5.5f, Triple(1.0f, 0.82f, 0.25f)),
            Triple(6.5f, 5.5f, Triple(0.95f, 0.78f, 0.30f)),
        )
        for ((bx, bz, rgb) in beamSpecs) {
            mb.addCylinder(
                bx * 0.45f, 0.05f, bz * 0.45f,
                2.8f, 2.8f, 0.35f, 0.35f, 13.5f, 14,
                rgb.first, rgb.second, rgb.third, 0.14f,
                capBottom = false, capTop = false,
                topAlpha = 0.02f,
            )
        }
        return mb.build()
    }

    fun buildContactShadow(): Mesh3D {
        val mb = MeshBuilder()
        mb.addRing(0f, 0.022f, 0f, 0f, 0.88f, 18, 0.0f, 0.0f, 0.0f, 0.55f, outerAlpha = 0.0f)
        return mb.build()
    }

    fun buildShockwaveUnit(): Mesh3D {
        val mb = MeshBuilder()
        mb.addRing(0f, 0f, 0f, 0.72f, 1.0f, 28, 1f, 1f, 1f, 0.90f, outerAlpha = 0.0f)
        return mb.build()
    }

    fun buildParticleUnit(): Mesh3D {
        val mb = MeshBuilder()
        mb.addBox(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f, 1f)
        return mb.build()
    }

    fun buildHitboxWire(r: Float, g: Float, b: Float): Mesh3D {
        val mb = MeshBuilder()
        mb.addWireBox(0f, 0f, 0f, 1f, 1f, 1f, r, g, b, 0.9f)
        return mb.build(GLES20.GL_LINES)
    }
}
