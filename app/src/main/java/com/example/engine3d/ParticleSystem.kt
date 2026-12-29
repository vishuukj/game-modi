package com.example.engine3d

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class Particle(
    var x: Float = 0f, var y: Float = 0f, var z: Float = 0f,
    var vx: Float = 0f, var vy: Float = 0f, var vz: Float = 0f,
    var r: Float = 1f, var g: Float = 1f, var b: Float = 1f,
    var size: Float = 0.12f,
    var life: Float = 0f,
    var maxLife: Float = 1f,
    var gravity: Float = 9f,
)

class Shockwave(
    var x: Float = 0f, var y: Float = 0.06f, var z: Float = 0f,
    var radius: Float = 0.2f,
    var maxRadius: Float = 3.5f,
    var r: Float = 1f, var g: Float = 0.8f, var b: Float = 0.2f,
    var life: Float = 0f,
    var maxLife: Float = 0.45f,
)

/**
 * Pooled GPU-friendly particle and shockwave manager for punches, kicks,
 * dust landings, ground impacts, and special energy trails.
 */
class ParticleSystem {
    val particles = ArrayList<Particle>(160)
    val shockwaves = ArrayList<Shockwave>(16)

    fun clear() {
        particles.clear()
        shockwaves.clear()
    }

    fun spawnHitSparks(x: Float, y: Float, z: Float, colorHex: Long, count: Int, heavy: Boolean) {
        val cr = ((colorHex shr 16) and 0xFF) / 255f
        val cg = ((colorHex shr 8) and 0xFF) / 255f
        val cb = (colorHex and 0xFF) / 255f
        val n = count.coerceAtMost(28)
        for (i in 0 until n) {
            if (particles.size >= 160) particles.removeAt(0)
            val ang = Random.nextFloat() * Math.PI.toFloat() * 2f
            val spd = (if (heavy) 3.8f else 2.4f) + Random.nextFloat() * (if (heavy) 5.2f else 3.2f)
            val up = 1.4f + Random.nextFloat() * (if (heavy) 4.4f else 2.5f)
            particles.add(
                Particle(
                    x = x, y = y, z = z,
                    vx = cos(ang) * spd,
                    vy = up,
                    vz = sin(ang) * spd,
                    r = if (i % 3 == 0) 1f else cr,
                    g = if (i % 3 == 0) 0.96f else cg,
                    b = if (i % 3 == 0) 0.82f else cb,
                    size = if (heavy) 0.13f + Random.nextFloat() * 0.08f else 0.09f + Random.nextFloat() * 0.05f,
                    life = 0.28f + Random.nextFloat() * 0.24f,
                    maxLife = 0.52f,
                    gravity = 11f,
                ),
            )
        }
        if (heavy) {
            spawnShockwave(x, 0.09f, z, colorHex, maxRadius = 2.9f, duration = 0.42f)
        }
    }

    fun spawnDustPuff(x: Float, z: Float, count: Int = 8) {
        for (i in 0 until count) {
            if (particles.size >= 160) particles.removeAt(0)
            val ang = Random.nextFloat() * Math.PI.toFloat() * 2f
            val spd = 1.2f + Random.nextFloat() * 2.0f
            particles.add(
                Particle(
                    x = x, y = 0.12f, z = z,
                    vx = cos(ang) * spd,
                    vy = 0.6f + Random.nextFloat() * 1.1f,
                    vz = sin(ang) * spd,
                    r = 0.72f, g = 0.76f, b = 0.86f,
                    size = 0.18f + Random.nextFloat() * 0.12f,
                    life = 0.35f + Random.nextFloat() * 0.22f,
                    maxLife = 0.55f,
                    gravity = 2.2f,
                ),
            )
        }
    }

    fun spawnEnergyTrail(x: Float, y: Float, z: Float, colorHex: Long) {
        val cr = ((colorHex shr 16) and 0xFF) / 255f
        val cg = ((colorHex shr 8) and 0xFF) / 255f
        val cb = (colorHex and 0xFF) / 255f
        repeat(4) {
            if (particles.size >= 160) particles.removeAt(0)
            particles.add(
                Particle(
                    x = x + (Random.nextFloat() - 0.5f) * 0.45f,
                    y = y + (Random.nextFloat() - 0.5f) * 0.45f,
                    z = z + (Random.nextFloat() - 0.5f) * 0.45f,
                    vx = (Random.nextFloat() - 0.5f) * 1.8f,
                    vy = 0.9f + Random.nextFloat() * 2.0f,
                    vz = (Random.nextFloat() - 0.5f) * 1.8f,
                    r = cr, g = cg, b = cb,
                    size = 0.15f + Random.nextFloat() * 0.10f,
                    life = 0.30f + Random.nextFloat() * 0.20f,
                    maxLife = 0.50f,
                    gravity = -1.2f,
                ),
            )
        }
    }

    fun spawnShockwave(x: Float, y: Float, z: Float, colorHex: Long, maxRadius: Float = 3.8f, duration: Float = 0.50f) {
        if (shockwaves.size >= 16) shockwaves.removeAt(0)
        shockwaves.add(
            Shockwave(
                x = x, y = y, z = z,
                radius = 0.35f,
                maxRadius = maxRadius,
                r = ((colorHex shr 16) and 0xFF) / 255f,
                g = ((colorHex shr 8) and 0xFF) / 255f,
                b = (colorHex and 0xFF) / 255f,
                life = duration,
                maxLife = duration,
            ),
        )
    }

    fun update(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) {
                it.remove()
                continue
            }
            p.vy -= p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            if (p.y < 0.05f) {
                p.y = 0.05f
                p.vy *= -0.35f
                p.vx *= 0.72f
                p.vz *= 0.72f
            }
        }

        val sw = shockwaves.iterator()
        while (sw.hasNext()) {
            val s = sw.next()
            s.life -= dt
            if (s.life <= 0f) {
                sw.remove()
                continue
            }
            val t = 1f - (s.life / s.maxLife)
            s.radius = lerp(0.35f, s.maxRadius, 1f - (1f - t) * (1f - t))
        }
    }
}
