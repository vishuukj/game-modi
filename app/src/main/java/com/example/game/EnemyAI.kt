package com.example.game

import com.example.engine3d.Vec3
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Finite State Machine AI with 10 states:
 * IDLE, PATROL, APPROACH, CHASE, ATTACK, BLOCK, DODGE, COUNTER, RECOVER, RETREAT.
 */
class EnemyAI(private var difficulty: Difficulty = Difficulty.MEDIUM) {
    var state: AIState = AIState.IDLE
        private set

    private var thinkTimer: Float = 0.25f
    private var stateTimer: Float = 0.5f
    private var strafeDir: Float = 1f
    private var pendingAttack: AttackType? = null
    private var holdBlockTimer: Float = 0f

    fun setDifficulty(diff: Difficulty) {
        difficulty = diff
    }

    fun reset() {
        state = AIState.IDLE
        thinkTimer = 0.3f
        stateTimer = 0.4f
        pendingAttack = null
        holdBlockTimer = 0f
    }

    fun computeInput(
        dt: Float,
        selfPos: Vec3,
        selfStamina: Float,
        selfSpecial: Float,
        selfHealthRatio: Float,
        oppPos: Vec3,
        oppAttacking: Boolean,
        oppBlocking: Boolean,
        oppInRecovery: Boolean,
        practiceMode: PracticeDummyMode? = null,
    ): FighterInput {
        if (practiceMode != null && practiceMode != PracticeDummyMode.SPAR) {
            return when (practiceMode) {
                PracticeDummyMode.STAND -> {
                    state = AIState.IDLE
                    FighterInput()
                }
                PracticeDummyMode.BLOCK -> {
                    state = AIState.BLOCK
                    FighterInput(block = true)
                }
                PracticeDummyMode.EVADE -> {
                    state = if (oppAttacking) AIState.DODGE else AIState.PATROL
                    FighterInput(dodge = oppAttacking)
                }
                PracticeDummyMode.SPAR -> FighterInput()
            }
        }

        val toOpp = oppPos - selfPos
        val dist = toOpp.lengthXZ()
        val dir = if (dist > 0.01f) Vec3(toOpp.x / dist, 0f, toOpp.z / dist) else Vec3(0f, 0f, 1f)
        val perp = Vec3(-dir.z * strafeDir, 0f, dir.x * strafeDir)

        thinkTimer -= dt
        stateTimer -= dt
        if (holdBlockTimer > 0f) holdBlockTimer -= dt

        // Reactive defense check on incoming attacks
        if (oppAttacking && dist < 3.4f && thinkTimer <= difficulty.reactionSec * 0.6f) {
            val roll = Random.nextFloat()
            if (roll < difficulty.dodgeChance * 0.45f && selfStamina >= 18f) {
                state = AIState.DODGE
                stateTimer = 0.32f
                thinkTimer = difficulty.reactionSec
                return FighterInput(moveX = perp.x, moveZ = perp.z, dodge = true)
            } else if (roll < difficulty.dodgeChance * 0.45f + difficulty.blockChance * 0.72f) {
                state = AIState.BLOCK
                holdBlockTimer = 0.36f + Random.nextFloat() * 0.25f
                thinkTimer = difficulty.reactionSec * 0.85f
            }
        }

        // Counter window when opponent whiffs/recovers
        if (oppInRecovery && dist < 2.5f && Random.nextFloat() < difficulty.aggression * 0.65f) {
            state = AIState.COUNTER
            pendingAttack = if (selfSpecial >= 50f && Random.nextFloat() < difficulty.specialChance) {
                AttackType.SPECIAL_ENERGY
            } else if (Random.nextFloat() < 0.5f) {
                AttackType.HEAVY_PUNCH
            } else {
                AttackType.HEAVY_KICK
            }
            stateTimer = 0.22f
            thinkTimer = difficulty.reactionSec
        }

        if (thinkTimer <= 0f) {
            thinkTimer = difficulty.reactionSec * (0.75f + Random.nextFloat() * 0.55f)
            if (Random.nextFloat() < 0.3f) strafeDir = -strafeDir

            state = when {
                selfStamina < 18f -> AIState.RECOVER
                selfHealthRatio < 0.28f && dist < 2.4f && Random.nextFloat() < 0.42f -> AIState.RETREAT
                dist > 5.2f -> AIState.CHASE
                dist > 2.3f -> if (Random.nextFloat() < difficulty.aggression) AIState.APPROACH else AIState.PATROL
                oppBlocking && Random.nextFloat() < 0.42f -> AIState.ATTACK // Grab attempt
                Random.nextFloat() < difficulty.aggression -> AIState.ATTACK
                Random.nextFloat() < 0.38f -> AIState.PATROL
                else -> AIState.IDLE
            }

            if (state == AIState.ATTACK) {
                pendingAttack = pickAttack(dist, selfSpecial, oppBlocking)
                stateTimer = 0.20f
            }
        }

        if (holdBlockTimer > 0f && state == AIState.BLOCK) {
            return FighterInput(block = true)
        }

        return when (state) {
            AIState.IDLE -> FighterInput()
            AIState.PATROL -> FighterInput(moveX = perp.x * 0.62f, moveZ = perp.z * 0.62f)
            AIState.APPROACH -> FighterInput(
                moveX = dir.x * 0.78f + perp.x * 0.24f,
                moveZ = dir.z * 0.78f + perp.z * 0.24f,
            )
            AIState.CHASE -> FighterInput(moveX = dir.x, moveZ = dir.z)
            AIState.RETREAT -> FighterInput(
                moveX = -dir.x * 0.85f + perp.x * 0.30f,
                moveZ = -dir.z * 0.85f + perp.z * 0.30f,
            )
            AIState.RECOVER -> FighterInput(
                moveX = (-dir.x * 0.55f + perp.x * 0.45f),
                moveZ = (-dir.z * 0.55f + perp.z * 0.45f),
                block = dist < 2.4f,
            )
            AIState.BLOCK -> FighterInput(block = true)
            AIState.DODGE -> FighterInput(moveX = perp.x, moveZ = perp.z, dodge = true)
            AIState.ATTACK, AIState.COUNTER -> {
                val atk = pendingAttack
                pendingAttack = null
                when (atk) {
                    AttackType.LIGHT_PUNCH -> FighterInput(lightPunch = true)
                    AttackType.HEAVY_PUNCH -> FighterInput(heavyPunch = true)
                    AttackType.LIGHT_KICK -> FighterInput(lightKick = true)
                    AttackType.HEAVY_KICK -> FighterInput(heavyKick = true)
                    AttackType.GRAB_PUSH -> FighterInput(grab = true)
                    AttackType.SPECIAL_ENERGY, AttackType.SPECIAL_ULTIMATE -> FighterInput(special = true)
                    AttackType.JUMP_ATTACK -> FighterInput(jump = true, lightKick = true)
                    null -> FighterInput(moveX = dir.x * 0.4f, moveZ = dir.z * 0.4f)
                }
            }
        }
    }

    private fun pickAttack(dist: Float, special: Float, oppBlocking: Boolean): AttackType {
        if (special >= 100f && dist < 4.1f && Random.nextFloat() < difficulty.specialChance + 0.15f) {
            return AttackType.SPECIAL_ULTIMATE
        }
        if (special >= 50f && dist < 3.4f && Random.nextFloat() < difficulty.specialChance * 0.8f) {
            return AttackType.SPECIAL_ENERGY
        }
        if (oppBlocking && dist < 1.8f && Random.nextFloat() < 0.5f) {
            return AttackType.GRAB_PUSH
        }
        val r = Random.nextFloat()
        return when {
            dist > 2.0f -> if (r < 0.55f) AttackType.HEAVY_KICK else AttackType.LIGHT_KICK
            r < 0.34f -> AttackType.LIGHT_PUNCH
            r < 0.58f -> AttackType.LIGHT_KICK
            r < 0.80f -> AttackType.HEAVY_PUNCH
            r < 0.94f -> AttackType.HEAVY_KICK
            else -> AttackType.GRAB_PUSH
        }
    }
}
