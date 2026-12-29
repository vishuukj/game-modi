package com.example.game

import com.example.engine3d.CameraController3D
import com.example.engine3d.FighterPose
import com.example.engine3d.ParticleSystem
import com.example.engine3d.PoseLibrary
import com.example.engine3d.StadiumBuilder
import com.example.engine3d.Vec3
import com.example.engine3d.dampAngleDeg
import com.example.engine3d.radToDeg
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class ActiveFighter(
    var def: CharacterDef,
    var skin: FighterSkin,
    var isPlayer2: Boolean,
) {
    var pos = Vec3(if (isPlayer2) 2.9f else -2.9f, 0f, 0f)
    var vel = Vec3()
    var facingDeg: Float = if (isPlayer2) -90f else 90f

    var health: Float = def.maxHealth
    var stamina: Float = 100f
    var special: Float = 0f
    var roundsWon: Int = 0

    var animState: AnimState = AnimState.IDLE
    var animTime: Float = 0f
    var pose = FighterPose()
    var targetPose = FighterPose()

    var currentAttack: AttackType? = null
    var attackElapsed: Float = 0f
    var attackHitApplied: Boolean = false

    var isBlocking: Boolean = false
    var dodgeTimer: Float = 0f
    var dodgeCooldown: Float = 0f
    var hitStunTimer: Float = 0f
    var flashTimer: Float = 0f
    var knockbackTimer: Float = 0f

    var totalDamageDealt: Float = 0f
    var landedHits: Int = 0
    var totalAttacks: Int = 0
    var blocksLanded: Int = 0

    val combo = ComboTracker()
    var lastHitboxActive: Boolean = false
    var lastHitboxPos = Vec3()
    var lastHitboxRadius: Float = 0.85f

    fun isOnGround(): Boolean = pos.y <= 0.01f
    fun isDodging(): Boolean = dodgeTimer > 0f
    fun isAttacking(): Boolean = currentAttack != null
    fun isInRecovery(): Boolean {
        val atk = currentAttack ?: return false
        return attackElapsed > atk.startupSec + atk.activeSec
    }

    fun resetForRound(startX: Float, preserveHealth: Boolean = false) {
        pos = Vec3(startX, 0f, 0f)
        vel = Vec3()
        facingDeg = if (startX > 0f) -90f else 90f
        if (!preserveHealth) health = def.maxHealth
        stamina = 100f
        animState = AnimState.IDLE
        animTime = 0f
        currentAttack = null
        attackElapsed = 0f
        attackHitApplied = false
        isBlocking = false
        dodgeTimer = 0f
        dodgeCooldown = 0f
        hitStunTimer = 0f
        knockbackTimer = 0f
        flashTimer = 0f
        lastHitboxActive = false
        combo.reset()
    }

    fun resetForMatch(newDef: CharacterDef, newSkin: FighterSkin) {
        def = newDef
        skin = newSkin
        roundsWon = 0
        special = 25f
        totalDamageDealt = 0f
        landedHits = 0
        totalAttacks = 0
        blocksLanded = 0
        combo.resetMatch()
        resetForRound(if (isPlayer2) 2.9f else -2.9f, preserveHealth = false)
    }

    fun toSnapshot(aiState: AIState): FighterSnapshot = FighterSnapshot(
        id = def.id,
        name = def.name,
        title = def.title,
        portraitRes = def.portraitRes,
        accentColor = def.accentColor,
        specialName = def.specialName,
        health = health.coerceIn(0f, def.maxHealth),
        maxHealth = def.maxHealth,
        stamina = stamina.coerceIn(0f, 100f),
        maxStamina = 100f,
        special = special.coerceIn(0f, 100f),
        roundsWon = roundsWon,
        comboCount = combo.count,
        lastComboName = combo.lastNamedCombo,
        isBlocking = isBlocking,
        isDodging = isDodging(),
        animState = animState,
        aiState = aiState,
    )
}

/**
 * Pure Kotlin fixed-timestep combat engine managing physics, hitbox/hurtbox detection,
 * combos, AI, survival waves, practice mode, slow-mo finishers, and match stats.
 */
class GameEngine(
    val particles: ParticleSystem = ParticleSystem(),
    val camera: CameraController3D = CameraController3D(),
) {
    var mode: GameMode = GameMode.VS_AI
    var difficulty: Difficulty = Difficulty.MEDIUM
    var showcaseMode: Boolean = true
    var paused: Boolean = false
    var lockOnCamera: Boolean = false
    var showHitboxes: Boolean = false
    var practiceUnlimitedHp: Boolean = true
    var practiceDummyMode: PracticeDummyMode = PracticeDummyMode.STAND

    val p1 = ActiveFighter(RosterConfig.characters[0], RosterConfig.characters[0].skins[0], false)
    val p2 = ActiveFighter(RosterConfig.characters[1], RosterConfig.characters[1].skins[0], true)

    private val ai = EnemyAI(difficulty)

    @Volatile var p1Input = FighterInput()
    @Volatile var p2Input = FighterInput()

    var phase: MatchPhase = MatchPhase.INTRO
    var roundNumber: Int = 1
    var roundTimerSec: Float = 99f
    var announcement: String = ""
    var survivalWave: Int = 1
    var screenFlash: Float = 0f
    var arenaLedColor: Triple<Float, Float, Float> = Triple(0.95f, 0.72f, 0.12f)
    var cameraMode: CameraMode = CameraMode.NORMAL

    private var phaseTimer: Float = 0f
    private var hitstopTimer: Float = 0f
    private var slowMoTimer: Float = 0f
    private var specialCamTimer: Float = 0f
    private var matchStartElapsed: Float = 0f
    private var lastCountdownInt: Int = 4
    private var popupSeq: Long = 1L
    private val popups = ArrayList<DamagePopup>(12)
    private var finishedStats: MatchStats? = null

    var onSound: ((GameSoundEvent) -> Unit)? = null
    var onHaptic: ((Boolean) -> Unit)? = null
    var onMatchFinished: ((MatchStats) -> Unit)? = null

    fun setShowcaseCharacter(charDef: CharacterDef, skin: FighterSkin) {
        p1.def = charDef
        p1.skin = skin
        p1.pos = Vec3(0f, 0f, 0f)
        p1.facingDeg = 0f
        p1.animState = AnimState.IDLE
        PoseLibrary.sample(AnimState.IDLE, p1.animTime, p1.pose)
    }

    fun startMatch(
        newMode: GameMode,
        playerDef: CharacterDef,
        playerSkin: FighterSkin,
        oppDef: CharacterDef,
        oppSkin: FighterSkin,
        diff: Difficulty,
    ) {
        showcaseMode = false
        paused = false
        mode = newMode
        difficulty = diff
        ai.setDifficulty(diff)
        ai.reset()
        particles.clear()
        camera.reset()
        popups.clear()
        finishedStats = null
        roundNumber = 1
        survivalWave = 1
        matchStartElapsed = 0f
        specialCamTimer = 0f
        hitstopTimer = 0f
        slowMoTimer = 0f
        screenFlash = 0f

        p1.resetForMatch(playerDef, playerSkin)
        p2.resetForMatch(oppDef, oppSkin)
        p1Input = FighterInput()
        p2Input = FighterInput()

        if (mode == GameMode.PRACTICE) {
            phase = MatchPhase.FIGHTING
            roundTimerSec = 999f
            announcement = "PRACTICE DOJO"
            phaseTimer = 1.4f
        } else {
            beginCountdown()
        }
    }

    private fun beginCountdown() {
        phase = MatchPhase.COUNTDOWN
        phaseTimer = 3.2f
        roundTimerSec = if (mode == GameMode.PRACTICE) 999f else 99f
        lastCountdownInt = 4
        announcement = "ROUND $roundNumber"
        cameraMode = CameraMode.NORMAL
        arenaLedColor = Triple(0.95f, 0.72f, 0.12f)
    }

    fun resetPracticePositions() {
        p1.resetForRound(-2.6f, preserveHealth = false)
        p2.resetForRound(2.6f, preserveHealth = false)
        p1.special = 100f
        p2.special = 100f
        particles.clear()
        announcement = "POSITIONS RESET"
        phaseTimer = 1.0f
    }

    fun update(rawDt: Float, totalTimeSec: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)

        if (showcaseMode) {
            p1.animTime += dt
            PoseLibrary.sample(AnimState.IDLE, p1.animTime, p1.targetPose)
            p1.pose.lerpToward(p1.targetPose, 1f - kotlin.math.exp(-8f * dt))
            camera.updateShowcase(dt, totalTimeSec)
            return
        }

        if (paused) return

        // Update floating damage popups
        val pIt = popups.iterator()
        while (pIt.hasNext()) {
            val pop = pIt.next()
            val idx = popups.indexOf(pop)
            val updated = pop.copy(ageSec = pop.ageSec + dt)
            if (updated.ageSec > 1.05f) {
                pIt.remove()
            } else if (idx >= 0) {
                popups[idx] = updated
            }
        }

        if (screenFlash > 0f) screenFlash = (screenFlash - dt * 2.8f).coerceAtLeast(0f)

        // Hitstop freeze frame for meaty AAA impact feel
        if (hitstopTimer > 0f) {
            hitstopTimer -= dt
            camera.updateCombat(dt * 0.4f, p1.pos, p2.pos, cameraMode, winnerPos())
            return
        }

        val simDt = if (slowMoTimer > 0f) {
            slowMoTimer -= dt
            dt * 0.28f
        } else {
            dt
        }

        particles.update(simDt)
        if (specialCamTimer > 0f) specialCamTimer -= dt

        // Update camera mode smoothly
        cameraMode = when {
            phase == MatchPhase.KO_SLOWMO -> CameraMode.KNOCKOUT
            phase == MatchPhase.MATCH_OVER || phase == MatchPhase.ROUND_END -> CameraMode.VICTORY
            specialCamTimer > 0f -> CameraMode.SPECIAL_CINEMATIC
            lockOnCamera -> CameraMode.LOCK_ON
            else -> CameraMode.NORMAL
        }

        when (phase) {
            MatchPhase.INTRO -> beginCountdown()
            MatchPhase.COUNTDOWN -> {
                phaseTimer -= dt
                val tick = phaseTimer.toInt() + 1
                if (tick in 1..3 && tick != lastCountdownInt) {
                    lastCountdownInt = tick
                    announcement = tick.toString()
                    onSound?.invoke(GameSoundEvent.COUNTDOWN_TICK)
                }
                if (phaseTimer <= 0f) {
                    phase = MatchPhase.FIGHTING
                    announcement = "FIGHT!"
                    phaseTimer = 0.85f
                    onSound?.invoke(GameSoundEvent.FIGHT_BELL)
                }
            }
            MatchPhase.FIGHTING -> {
                if (phaseTimer > 0f) {
                    phaseTimer -= dt
                    if (phaseTimer <= 0f) announcement = ""
                }
                if (mode != GameMode.PRACTICE) {
                    matchStartElapsed += dt
                    roundTimerSec -= dt
                    if (roundTimerSec <= 0f) {
                        roundTimerSec = 0f
                        val p1Won = (p1.health / p1.def.maxHealth) >= (p2.health / p2.def.maxHealth)
                        triggerRoundFinish(p1Won, "TIME OVER!")
                    }
                } else if (practiceUnlimitedHp) {
                    p1.health = p1.def.maxHealth
                    p2.health = p2.def.maxHealth
                    p1.special = 100f
                }

                // Compute inputs
                val in1 = p1Input
                val in2 = if (mode == GameMode.LOCAL_2P) {
                    p2Input
                } else {
                    ai.computeInput(
                        dt = simDt,
                        selfPos = p2.pos,
                        selfStamina = p2.stamina,
                        selfSpecial = p2.special,
                        selfHealthRatio = p2.health / p2.def.maxHealth,
                        oppPos = p1.pos,
                        oppAttacking = p1.isAttacking(),
                        oppBlocking = p1.isBlocking,
                        oppInRecovery = p1.isInRecovery(),
                        practiceMode = if (mode == GameMode.PRACTICE) practiceDummyMode else null,
                    )
                }

                // Clear one-shot triggers after consuming so presses never double-fire
                consumeOneShots()

                updateFighter(p1, p2, in1, simDt)
                updateFighter(p2, p1, in2, simDt)
                resolveFighterOverlap()
                checkHit(p1, p2)
                checkHit(p2, p1)

                if (p1.health <= 0f) {
                    triggerRoundFinish(false, "K.O.!")
                } else if (p2.health <= 0f) {
                    triggerRoundFinish(true, "K.O.!")
                }
            }
            MatchPhase.KO_SLOWMO -> {
                phaseTimer -= dt
                if (phaseTimer <= 0f) {
                    if (mode == GameMode.SURVIVAL) {
                        if (p2.health <= 0f) {
                            advanceSurvivalWave()
                        } else {
                            finishMatch(false)
                        }
                    } else if (p1.roundsWon >= 2 || p2.roundsWon >= 2) {
                        finishMatch(p1.roundsWon >= 2)
                    } else {
                        roundNumber += 1
                        p1.resetForRound(-2.9f)
                        p2.resetForRound(2.9f)
                        ai.reset()
                        beginCountdown()
                    }
                }
            }
            MatchPhase.ROUND_END, MatchPhase.MATCH_OVER -> Unit
        }

        // Update animated skeletal poses for both fighters
        blendPose(p1, simDt)
        blendPose(p2, simDt)
        camera.updateCombat(dt, p1.pos, p2.pos, cameraMode, winnerPos())
    }

    private fun consumeOneShots() {
        p1Input = p1Input.copy(
            lightPunch = false, heavyPunch = false, lightKick = false,
            heavyKick = false, special = false, grab = false, jump = false, dodge = false,
        )
        if (mode == GameMode.LOCAL_2P) {
            p2Input = p2Input.copy(
                lightPunch = false, heavyPunch = false, lightKick = false,
                heavyKick = false, special = false, grab = false, jump = false, dodge = false,
            )
        }
    }

    private fun updateFighter(f: ActiveFighter, opp: ActiveFighter, input: FighterInput, dt: Float) {
        f.combo.update(dt)
        if (f.flashTimer > 0f) f.flashTimer = (f.flashTimer - dt * 4f).coerceAtLeast(0f)
        if (f.dodgeCooldown > 0f) f.dodgeCooldown -= dt
        if (f.dodgeTimer > 0f) f.dodgeTimer -= dt

        // Passive stamina & special regen
        val regenRate = if (f.isBlocking) 6f else 18f
        f.stamina = (f.stamina + regenRate * dt).coerceIn(0f, 100f)
        if (!f.isAttacking()) {
            f.special = (f.special + 2.2f * dt).coerceIn(0f, 100f)
        }

        // Gravity & vertical movement
        if (!f.isOnGround() || f.vel.y > 0f) {
            f.vel = Vec3(f.vel.x, f.vel.y - 24f * dt, f.vel.z)
        }

        // Hitstun / knockback lock
        if (f.hitStunTimer > 0f || f.knockbackTimer > 0f) {
            f.hitStunTimer = (f.hitStunTimer - dt).coerceAtLeast(0f)
            f.knockbackTimer = (f.knockbackTimer - dt).coerceAtLeast(0f)
            f.isBlocking = false
            f.animState = if (f.knockbackTimer > 0f) AnimState.KNOCKBACK else AnimState.HIT_STUN
            f.vel = Vec3(f.vel.x * 0.88f, f.vel.y, f.vel.z * 0.88f)
            integratePos(f, dt)
            return
        }

        // Face opponent smoothly
        val toOpp = opp.pos - f.pos
        val desiredFacing = radToDeg(atan2(toOpp.x.toDouble(), toOpp.z.toDouble()).toFloat())
        if (!f.isAttacking() && !f.isDodging()) {
            f.facingDeg = dampAngleDeg(f.facingDeg, desiredFacing, 12f, dt)
        }

        // Handle active attack progression
        val atk = f.currentAttack
        if (atk != null) {
            f.attackElapsed += dt
            f.animState = atk.anim
            val totalDur = atk.startupSec + atk.activeSec + atk.recoverySec
            f.lastHitboxActive = f.attackElapsed >= atk.startupSec && f.attackElapsed <= atk.startupSec + atk.activeSec
            val fwdX = sin(Math.toRadians(f.facingDeg.toDouble())).toFloat()
            val fwdZ = cos(Math.toRadians(f.facingDeg.toDouble())).toFloat()
            f.lastHitboxPos = Vec3(f.pos.x + fwdX * (atk.range * 0.55f), f.pos.y + 1.2f, f.pos.z + fwdZ * (atk.range * 0.55f))
            f.lastHitboxRadius = atk.range * 0.45f

            if (atk == AttackType.SPECIAL_ENERGY || atk == AttackType.SPECIAL_ULTIMATE) {
                particles.spawnEnergyTrail(f.pos.x, f.pos.y + 1.2f, f.pos.z, f.def.specialEffectColor)
            }
            // Slight forward lunge during startup/active
            if (f.attackElapsed < atk.startupSec + atk.activeSec * 0.6f) {
                val lunge = if (atk.isHeavy) 2.2f else 1.1f
                f.vel = Vec3(fwdX * lunge, f.vel.y, fwdZ * lunge)
            } else {
                f.vel = Vec3(f.vel.x * 0.80f, f.vel.y, f.vel.z * 0.80f)
            }

            if (f.attackElapsed >= totalDur) {
                f.currentAttack = null
                f.attackElapsed = 0f
                f.lastHitboxActive = false
            }
            integratePos(f, dt)
            return
        }

        // Blocking
        f.isBlocking = input.block && f.isOnGround() && !f.isDodging() && f.stamina >= 4f

        // Dodge roll / sidestep with invulnerability frames
        if (input.dodge && f.dodgeCooldown <= 0f && f.stamina >= 16f) {
            f.stamina -= 16f
            f.dodgeTimer = 0.34f
            f.dodgeCooldown = 0.72f
            f.animState = AnimState.DODGE
            f.animTime = 0f
            val dir = Vec3(input.moveX, 0f, input.moveZ)
            val dNorm = if (dir.lengthXZ() > 0.1f) dir.normalized() else {
                Vec3(-sin(Math.toRadians(f.facingDeg.toDouble())).toFloat(), 0f, -cos(Math.toRadians(f.facingDeg.toDouble())).toFloat())
            }
            f.vel = Vec3(dNorm.x * 9.5f, f.vel.y, dNorm.z * 9.5f)
            particles.spawnDustPuff(f.pos.x, f.pos.z, 7)
            onSound?.invoke(GameSoundEvent.DODGE)
        }

        // Jump
        if (input.jump && f.isOnGround() && f.stamina >= 10f && !f.isBlocking) {
            f.stamina -= 10f
            f.vel = Vec3(f.vel.x, 9.8f, f.vel.z)
            f.animState = AnimState.JUMP
            f.animTime = 0f
            particles.spawnDustPuff(f.pos.x, f.pos.z, 6)
            onSound?.invoke(GameSoundEvent.JUMP)
        }

        // Attack triggers
        val requestedAttack: AttackType? = when {
            input.special && f.special >= 100f -> AttackType.SPECIAL_ULTIMATE
            input.special && f.special >= 50f -> AttackType.SPECIAL_ENERGY
            input.grab -> AttackType.GRAB_PUSH
            !f.isOnGround() && (input.lightPunch || input.heavyPunch || input.lightKick || input.heavyKick) -> AttackType.JUMP_ATTACK
            input.heavyKick -> AttackType.HEAVY_KICK
            input.heavyPunch -> AttackType.HEAVY_PUNCH
            input.lightKick -> AttackType.LIGHT_KICK
            input.lightPunch -> AttackType.LIGHT_PUNCH
            else -> null
        }

        if (requestedAttack != null && !f.isDodging() && f.stamina >= requestedAttack.staminaCost && f.special >= requestedAttack.specialCost) {
            startAttack(f, requestedAttack)
            integratePos(f, dt)
            return
        }

        // Ground movement (camera-relative on screen X/Z)
        if (!f.isDodging()) {
            val moveMag = Vec3(input.moveX, 0f, input.moveZ).lengthXZ()
            if (f.isBlocking) {
                f.vel = Vec3(f.vel.x * 0.72f, f.vel.y, f.vel.z * 0.72f)
                f.animState = AnimState.BLOCK
            } else if (moveMag > 0.08f) {
                val speed = f.def.moveSpeed * (if (moveMag > 0.75f) 1.0f else 0.72f)
                val n = Vec3(input.moveX, 0f, input.moveZ).normalized()
                f.vel = Vec3(n.x * speed, f.vel.y, n.z * speed)
                if (f.isOnGround()) {
                    f.animState = if (moveMag > 0.78f) AnimState.RUN else AnimState.WALK
                }
            } else {
                f.vel = Vec3(f.vel.x * 0.76f, f.vel.y, f.vel.z * 0.76f)
                if (f.isOnGround()) {
                    f.animState = AnimState.IDLE
                }
            }
        }
        if (!f.isOnGround()) f.animState = AnimState.JUMP

        integratePos(f, dt)
    }

    private fun startAttack(f: ActiveFighter, atk: AttackType) {
        f.currentAttack = atk
        f.attackElapsed = 0f
        f.attackHitApplied = false
        f.animState = atk.anim
        f.animTime = 0f
        f.isBlocking = false
        f.stamina = (f.stamina - atk.staminaCost).coerceAtLeast(0f)
        f.special = (f.special - atk.specialCost).coerceAtLeast(0f)
        f.totalAttacks += 1

        if (atk == AttackType.SPECIAL_ENERGY || atk == AttackType.SPECIAL_ULTIMATE) {
            specialCamTimer = 0.82f
            screenFlash = 0.65f
            arenaLedColor = Triple(
                ((f.def.specialEffectColor shr 16) and 0xFF) / 255f,
                ((f.def.specialEffectColor shr 8) and 0xFF) / 255f,
                (f.def.specialEffectColor and 0xFF) / 255f,
            )
            particles.spawnShockwave(f.pos.x, 0.08f, f.pos.z, f.def.specialEffectColor, 4.4f, 0.55f)
            onSound?.invoke(GameSoundEvent.SPECIAL)
            camera.triggerShake(0.28f)
        }
    }

    private fun integratePos(f: ActiveFighter, dt: Float) {
        var nx = f.pos.x + f.vel.x * dt
        var ny = f.pos.y + f.vel.y * dt
        var nz = f.pos.z + f.vel.z * dt

        if (ny <= 0f) {
            if (f.vel.y < -4f) particles.spawnDustPuff(nx, nz, 5)
            ny = 0f
            f.vel = Vec3(f.vel.x, 0f, f.vel.z)
        }

        // Clamp strictly inside the octagonal platform boundary
        val r = kotlin.math.sqrt(nx * nx + nz * nz)
        val maxR = StadiumBuilder.ARENA_RADIUS - 0.85f
        if (r > maxR) {
            val s = maxR / r
            nx *= s
            nz *= s
        }
        f.pos = Vec3(nx, ny, nz)
    }

    private fun resolveFighterOverlap() {
        val dx = p2.pos.x - p1.pos.x
        val dz = p2.pos.z - p1.pos.z
        val dist = kotlin.math.sqrt(dx * dx + dz * dz)
        val minDist = 1.05f
        if (dist < minDist && abs(p1.pos.y - p2.pos.y) < 1.2f) {
            val nx = if (dist > 0.001f) dx / dist else 1f
            val nz = if (dist > 0.001f) dz / dist else 0f
            val push = (minDist - dist) * 0.5f
            p1.pos = Vec3(p1.pos.x - nx * push, p1.pos.y, p1.pos.z - nz * push)
            p2.pos = Vec3(p2.pos.x + nx * push, p2.pos.y, p2.pos.z + nz * push)
        }
    }

    private fun checkHit(attacker: ActiveFighter, defender: ActiveFighter) {
        val atk = attacker.currentAttack ?: return
        if (!attacker.lastHitboxActive || attacker.attackHitApplied) return
        if (defender.isDodging()) return

        val toDef = defender.pos - attacker.pos
        val dist = toDef.lengthXZ()
        if (dist > atk.range) return

        // Facing cone check prevents hitting opponents behind you
        val fwdX = sin(Math.toRadians(attacker.facingDeg.toDouble())).toFloat()
        val fwdZ = cos(Math.toRadians(attacker.facingDeg.toDouble())).toFloat()
        val nDef = if (dist > 0.01f) toDef * (1f / dist) else Vec3(fwdX, 0f, fwdZ)
        val dot = fwdX * nDef.x + fwdZ * nDef.z
        if (dot < 0.25f) return

        attacker.attackHitApplied = true
        attacker.landedHits += 1

        // Grab breaks block!
        val blocked = defender.isBlocking && atk != AttackType.GRAB_PUSH
        val comboRes = if (!blocked) attacker.combo.registerHit(atk) else null
        val isCounter = !blocked && defender.isAttacking() && !defender.lastHitboxActive

        val defenseMult = 1f - (defender.def.defense * 0.022f)
        var rawDmg = atk.damage * attacker.def.damageMult * defenseMult
        if (comboRes != null) rawDmg *= comboRes.damageMultiplier
        if (isCounter) rawDmg *= 1.25f

        val finalDmg = if (blocked) (rawDmg * 0.22f).coerceAtLeast(1f) else rawDmg
        defender.health = (defender.health - finalDmg).coerceAtLeast(0f)
        attacker.totalDamageDealt += finalDmg
        attacker.special = (attacker.special + atk.specialGain + (comboRes?.bonusSpecial ?: 0f)).coerceIn(0f, 100f)
        defender.special = (defender.special + finalDmg * 0.55f).coerceIn(0f, 100f)

        val pushDir = Vec3(nDef.x, 0f, nDef.z)
        val hitX = (attacker.pos.x + defender.pos.x) * 0.5f
        val hitY = defender.pos.y + 1.28f
        val hitZ = (attacker.pos.z + defender.pos.z) * 0.5f

        if (blocked) {
            defender.blocksLanded += 1
            defender.stamina = (defender.stamina - 10f).coerceAtLeast(0f)
            defender.vel = Vec3(pushDir.x * atk.knockback * 0.5f, defender.vel.y, pushDir.z * atk.knockback * 0.5f)
            particles.spawnHitSparks(hitX, hitY, hitZ, 0xFF00D4FF, 7, false)
            spawnPopup("BLOCKED", defender.isPlayer2, false, 0xFF00D4FF)
            onSound?.invoke(GameSoundEvent.BLOCK)
            camera.triggerShake(0.08f)
        } else {
            defender.flashTimer = 1.0f
            defender.combo.interrupt()
            defender.currentAttack = null
            defender.lastHitboxActive = false
            defender.hitStunTimer = atk.hitStunSec
            if (atk.isHeavy || isCounter) defender.knockbackTimer = 0.28f
            defender.vel = Vec3(pushDir.x * atk.knockback * 2.1f, if (atk == AttackType.SPECIAL_ULTIMATE) 4.2f else defender.vel.y, pushDir.z * atk.knockback * 2.1f)

            val sparkColor = if (atk == AttackType.SPECIAL_ENERGY || atk == AttackType.SPECIAL_ULTIMATE) {
                attacker.def.specialEffectColor
            } else if (atk.isHeavy) 0xFFFFB700 else 0xFFFFE599
            particles.spawnHitSparks(hitX, hitY, hitZ, sparkColor, if (atk.isHeavy) 18 else 10, atk.isHeavy)

            val dmgInt = finalDmg.toInt().coerceAtLeast(1)
            val label = when {
                atk == AttackType.SPECIAL_ULTIMATE -> "ULTIMATE -$dmgInt"
                isCounter -> "COUNTER -$dmgInt"
                else -> "-$dmgInt"
            }
            spawnPopup(label, defender.isPlayer2, atk.isHeavy || isCounter, sparkColor)

            if (comboRes != null && comboRes.namedCombo.isNotEmpty()) {
                announcement = comboRes.namedCombo
                phaseTimer = 1.0f
            }

            if (atk.isHeavy || isCounter) {
                hitstopTimer = 0.055f
                screenFlash = if (atk == AttackType.SPECIAL_ULTIMATE) 0.80f else 0.28f
                camera.triggerShake(if (atk == AttackType.SPECIAL_ULTIMATE) 0.42f else 0.20f)
                onSound?.invoke(GameSoundEvent.HEAVY_IMPACT)
                onHaptic?.invoke(true)
            } else {
                hitstopTimer = 0.025f
                camera.triggerShake(0.08f)
                val isKick = atk == AttackType.LIGHT_KICK
                onSound?.invoke(if (isKick) GameSoundEvent.KICK else GameSoundEvent.PUNCH)
                onHaptic?.invoke(false)
            }
        }
    }

    private fun triggerRoundFinish(p1Won: Boolean, label: String) {
        announcement = label
        phase = MatchPhase.KO_SLOWMO
        phaseTimer = 2.0f
        slowMoTimer = 1.45f
        screenFlash = 0.90f
        camera.triggerShake(0.55f)
        arenaLedColor = if (p1Won) Triple(0.0f, 0.84f, 1.0f) else Triple(1.0f, 0.23f, 0.36f)
        if (p1Won) {
            p1.roundsWon += 1
            p1.animState = AnimState.VICTORY
            p2.animState = AnimState.KNOCKOUT
            particles.spawnShockwave(p2.pos.x, 0.08f, p2.pos.z, 0xFF00D4FF, 5.2f, 0.72f)
        } else {
            p2.roundsWon += 1
            p2.animState = AnimState.VICTORY
            p1.animState = AnimState.KNOCKOUT
            particles.spawnShockwave(p1.pos.x, 0.08f, p1.pos.z, 0xFFFF3B5C, 5.2f, 0.72f)
        }
        onSound?.invoke(GameSoundEvent.KO)
        onSound?.invoke(GameSoundEvent.CROWD_CHEER)
        onHaptic?.invoke(true)
    }

    private fun advanceSurvivalWave() {
        survivalWave += 1
        // Carry over health + modest recovery reward
        p1.health = (p1.health + p1.def.maxHealth * 0.26f).coerceAtMost(p1.def.maxHealth)
        p1.resetForRound(-2.9f, preserveHealth = true)

        val nextIdx = (survivalWave) % RosterConfig.characters.size
        val nextDef = RosterConfig.characters[nextIdx]
        val nextSkin = nextDef.skins[survivalWave % nextDef.skins.size]
        p2.def = nextDef
        p2.skin = nextSkin
        p2.roundsWon = 0
        p2.resetForRound(2.9f, preserveHealth = false)

        val nextDiff = when {
            survivalWave >= 6 -> Difficulty.EXPERT
            survivalWave >= 4 -> Difficulty.HARD
            survivalWave >= 2 -> Difficulty.MEDIUM
            else -> Difficulty.EASY
        }
        ai.setDifficulty(nextDiff)
        ai.reset()
        roundNumber = survivalWave
        beginCountdown()
        announcement = "WAVE $survivalWave"
    }

    private fun finishMatch(p1Won: Boolean) {
        phase = MatchPhase.MATCH_OVER
        announcement = if (p1Won) "VICTORY!" else "DEFEAT"
        onSound?.invoke(if (p1Won) GameSoundEvent.VICTORY else GameSoundEvent.DEFEAT)

        val diffBonus = when (difficulty) {
            Difficulty.EASY -> 1.0f
            Difficulty.MEDIUM -> 1.25f
            Difficulty.HARD -> 1.6f
            Difficulty.EXPERT -> 2.0f
        }
        val xp = ((if (p1Won) 140 else 45) * diffBonus + p1.combo.maxCombo * 12 + survivalWave * 30).toInt()
        val votes = ((if (p1Won) 90 else 25) * diffBonus + survivalWave * 25).toInt()

        val stats = MatchStats(
            won = p1Won,
            mode = mode,
            playerCharId = p1.def.id,
            opponentCharId = p2.def.id,
            difficulty = difficulty,
            playerDamageDealt = p1.totalDamageDealt.toInt(),
            opponentDamageDealt = p2.totalDamageDealt.toInt(),
            maxCombo = p1.combo.maxCombo,
            landedHits = p1.landedHits,
            totalAttacks = p1.totalAttacks,
            blocksLanded = p1.blocksLanded,
            survivalWave = if (mode == GameMode.SURVIVAL) survivalWave else 0,
            xpEarned = xp,
            votesEarned = votes,
            durationSec = matchStartElapsed.toInt(),
        )
        finishedStats = stats
        onMatchFinished?.invoke(stats)
    }

    private fun spawnPopup(text: String, isP2Side: Boolean, critical: Boolean, colorHex: Long) {
        if (popups.size >= 8) popups.removeAt(0)
        popups.add(DamagePopup(popupSeq++, text, isP2Side, critical, colorHex, 0f))
    }

    private fun blendPose(f: ActiveFighter, dt: Float) {
        f.animTime += dt
        PoseLibrary.sample(f.animState, f.animTime, f.targetPose)
        val blendSpeed = when (f.animState) {
            AnimState.LIGHT_PUNCH, AnimState.HEAVY_PUNCH, AnimState.LIGHT_KICK,
            AnimState.HEAVY_KICK, AnimState.HIT_STUN, AnimState.SPECIAL_ATTACK -> 18f
            AnimState.KNOCKOUT -> 7f
            else -> 11f
        }
        f.pose.lerpToward(f.targetPose, 1f - kotlin.math.exp(-blendSpeed * dt))
    }

    private fun winnerPos(): Vec3? = when {
        p1.roundsWon > p2.roundsWon -> p1.pos
        p2.roundsWon > p1.roundsWon -> p2.pos
        else -> null
    }

    fun snapshot(fps: Int): HudSnapshot = HudSnapshot(
        phase = phase,
        mode = mode,
        roundNumber = roundNumber,
        timerSec = roundTimerSec.toInt().coerceAtLeast(0),
        announcement = announcement,
        p1 = p1.toSnapshot(AIState.IDLE),
        p2 = p2.toSnapshot(ai.state),
        survivalWave = survivalWave,
        fps = fps,
        popups = popups.toList(),
        screenFlash = screenFlash,
        finishedStats = finishedStats,
    )
}
