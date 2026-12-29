package com.example.game

/**
 * Tracks attack sequences, combo windows, multipliers, and named combos:
 * Combo A: Punch -> Punch -> Kick
 * Combo B: Punch -> Kick -> Heavy Punch
 * Combo C: Jump Attack -> Kick -> Special
 */
class ComboTracker {
    var count: Int = 0
        private set
    var maxCombo: Int = 0
        private set
    var lastNamedCombo: String = ""
        private set
    private var windowTimer: Float = 0f
    private val sequence = ArrayList<AttackType>(4)

    fun registerHit(attack: AttackType): ComboResult {
        if (windowTimer <= 0f) {
            count = 0
            sequence.clear()
            lastNamedCombo = ""
        }
        count += 1
        if (count > maxCombo) maxCombo = count
        windowTimer = 1.65f
        sequence.add(attack)
        if (sequence.size > 4) sequence.removeAt(0)

        val named = detectNamedCombo()
        if (named.isNotEmpty()) lastNamedCombo = named

        val mult = when {
            count >= 10 -> 1.65f
            count >= 5 -> 1.40f
            count >= 3 -> 1.22f
            count == 2 -> 1.10f
            else -> 1.0f
        }
        val bonusSpecial = when {
            named.isNotEmpty() -> 12f
            count == 5 || count == 10 -> 10f
            else -> 0f
        }
        return ComboResult(
            comboCount = count,
            damageMultiplier = mult,
            namedCombo = named,
            bonusSpecial = bonusSpecial,
        )
    }

    private fun detectNamedCombo(): String {
        if (sequence.size < 3) return ""
        val a = sequence[sequence.size - 3]
        val b = sequence[sequence.size - 2]
        val c = sequence[sequence.size - 1]
        return when {
            a == AttackType.LIGHT_PUNCH && b == AttackType.LIGHT_PUNCH &&
                (c == AttackType.LIGHT_KICK || c == AttackType.HEAVY_KICK) -> "DEBATE FLURRY"
            a == AttackType.LIGHT_PUNCH && b == AttackType.LIGHT_KICK &&
                c == AttackType.HEAVY_PUNCH -> "SENATE BREAKER"
            a == AttackType.JUMP_ATTACK &&
                (b == AttackType.LIGHT_KICK || b == AttackType.HEAVY_KICK) &&
                (c == AttackType.SPECIAL_ENERGY || c == AttackType.SPECIAL_ULTIMATE) -> "EXECUTIVE FINISHER"
            count >= 10 -> "LANDSLIDE 10-HIT!"
            count == 5 -> "UNSTOPPABLE 5-HIT!"
            else -> ""
        }
    }

    fun update(dt: Float) {
        if (windowTimer > 0f) {
            windowTimer -= dt
            if (windowTimer <= 0f) {
                reset()
            }
        }
    }

    fun interrupt() {
        reset()
    }

    fun reset() {
        count = 0
        windowTimer = 0f
        sequence.clear()
        lastNamedCombo = ""
    }

    fun resetMatch() {
        reset()
        maxCombo = 0
    }
}

data class ComboResult(
    val comboCount: Int,
    val damageMultiplier: Float,
    val namedCombo: String,
    val bonusSpecial: Float,
)
