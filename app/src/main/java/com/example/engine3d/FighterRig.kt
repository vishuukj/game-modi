package com.example.engine3d

import android.opengl.GLES20
import com.example.game.AnimState
import com.example.game.CharacterDef
import com.example.game.FacialHair
import com.example.game.FighterSkin
import com.example.game.HairStyle
import com.example.game.OutfitStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun colorRGB(hex: Long): Triple<Float, Float, Float> = Triple(
    ((hex shr 16) and 0xFF) / 255f,
    ((hex shr 8) and 0xFF) / 255f,
    (hex and 0xFF) / 255f,
)

/**
 * Full joint pose for smooth animation blending (AnimationMixer-style crossfade).
 */
data class FighterPose(
    var pelvisY: Float = 0.94f,
    var pelvisPitch: Float = 0f,
    var pelvisYaw: Float = 0f,
    var pelvisRoll: Float = 0f,

    var torsoPitch: Float = 0f,
    var torsoYaw: Float = 0f,
    var torsoRoll: Float = 0f,

    var headPitch: Float = 0f,
    var headYaw: Float = 0f,

    var lShoulderPitch: Float = -22f,
    var lShoulderRoll: Float = 16f,
    var lElbowPitch: Float = -68f,

    var rShoulderPitch: Float = -28f,
    var rShoulderRoll: Float = -16f,
    var rElbowPitch: Float = -78f,

    var lHipPitch: Float = 6f,
    var lKneePitch: Float = 10f,
    var rHipPitch: Float = -10f,
    var rKneePitch: Float = 14f,
) {
    fun lerpToward(target: FighterPose, t: Float) {
        pelvisY = lerp(pelvisY, target.pelvisY, t)
        pelvisPitch = lerp(pelvisPitch, target.pelvisPitch, t)
        pelvisYaw = lerp(pelvisYaw, target.pelvisYaw, t)
        pelvisRoll = lerp(pelvisRoll, target.pelvisRoll, t)
        torsoPitch = lerp(torsoPitch, target.torsoPitch, t)
        torsoYaw = lerp(torsoYaw, target.torsoYaw, t)
        torsoRoll = lerp(torsoRoll, target.torsoRoll, t)
        headPitch = lerp(headPitch, target.headPitch, t)
        headYaw = lerp(headYaw, target.headYaw, t)
        lShoulderPitch = lerp(lShoulderPitch, target.lShoulderPitch, t)
        lShoulderRoll = lerp(lShoulderRoll, target.lShoulderRoll, t)
        lElbowPitch = lerp(lElbowPitch, target.lElbowPitch, t)
        rShoulderPitch = lerp(rShoulderPitch, target.rShoulderPitch, t)
        rShoulderRoll = lerp(rShoulderRoll, target.rShoulderRoll, t)
        rElbowPitch = lerp(rElbowPitch, target.rElbowPitch, t)
        lHipPitch = lerp(lHipPitch, target.lHipPitch, t)
        lKneePitch = lerp(lKneePitch, target.lKneePitch, t)
        rHipPitch = lerp(rHipPitch, target.rHipPitch, t)
        rKneePitch = lerp(rKneePitch, target.rKneePitch, t)
    }
}

/**
 * Procedural high-segment articulated humanoid mesh set per character+skin.
 * Built once on GL thread when character/skin changes, then animated cleanly every frame.
 */
class FighterMeshSet(def: CharacterDef, skin: FighterSkin) {
    val heightScale: Float = def.heightScale
    val buildScale: Float = def.buildScale

    val pelvisMesh: Mesh3D
    val torsoMesh: Mesh3D
    val headMesh: Mesh3D
    val upperArmMesh: Mesh3D
    val forearmMesh: Mesh3D
    val handMesh: Mesh3D
    val thighMesh: Mesh3D
    val shinMesh: Mesh3D
    val shoeMesh: Mesh3D

    init {
        val (skR, skG, skB) = colorRGB(def.skinTone)
        val (stR, stG, stB) = colorRGB(skin.suitColor)
        val (shR, shG, shB) = colorRGB(skin.shirtColor)
        val (tiR, tiG, tiB) = colorRGB(skin.tieColor)
        val (glR, glG, glB) = colorRGB(skin.gloveColor)
        val (haR, haG, haB) = colorRGB(def.hairColor)

        val darkSuitR = stR * 0.72f
        val darkSuitG = stG * 0.72f
        val darkSuitB = stB * 0.72f

        // 1. Pelvis / tailored trousers waist + leather belt + gold buckle
        pelvisMesh = MeshBuilder().apply {
            addEllipsoid(0f, 0f, 0f, 0.21f * buildScale, 0.12f, 0.145f * buildScale, 8, 14, stR, stG, stB)
            // Belt
            addCylinder(0f, 0.045f, 0f, 0.206f * buildScale, 0.148f * buildScale, 0.206f * buildScale, 0.148f * buildScale, 0.055f, 16, 0.09f, 0.08f, 0.08f)
            // Gold buckle
            addBox(0f, 0.073f, 0.148f * buildScale, 0.075f, 0.048f, 0.025f, 0.95f, 0.76f, 0.18f)
        }.build()

        // 2. Sculpted Athletic Torso (ribcage, lapels, shirt V, tie/sash, collar, buttons)
        torsoMesh = MeshBuilder().apply {
            // Core jacket/vest
            addCylinder(
                0f, 0.04f, 0f,
                0.195f * buildScale, 0.135f * buildScale,
                0.265f * buildScale, 0.155f * buildScale,
                0.50f, 16, stR, stG, stB,
            )
            // Sculpted shoulder caps/delts
            addEllipsoid(-0.26f * buildScale, 0.49f, 0f, 0.105f * buildScale, 0.10f, 0.12f * buildScale, 8, 12, stR, stG, stB)
            addEllipsoid(0.26f * buildScale, 0.49f, 0f, 0.105f * buildScale, 0.10f, 0.12f * buildScale, 8, 12, stR, stG, stB)
            // Pectoral chest contour
            addEllipsoid(0f, 0.40f, 0.04f, 0.245f * buildScale, 0.14f, 0.135f * buildScale, 8, 14, stR, stG, stB)

            // Crisp shirt V-front
            if (def.outfitStyle == OutfitStyle.NEHRU_VEST) {
                // High mandarin collar + kurta sleeves
                addCylinder(0f, 0.52f, 0.01f, 0.105f, 0.095f, 0.098f, 0.090f, 0.068f, 14, shR, shG, shB)
                // Gold embroidered placket buttons
                for (k in 0..3) {
                    addEllipsoid(0f, 0.18f + k * 0.09f, 0.152f * buildScale, 0.015f, 0.015f, 0.012f, 5, 8, 0.94f, 0.78f, 0.25f)
                }
            } else {
                // Shirt chest triangle
                addCylinder(0f, 0.27f, 0.085f * buildScale, 0.045f, 0.045f, 0.115f, 0.075f, 0.27f, 12, shR, shG, shB)
                // Collar
                addCylinder(0f, 0.515f, 0.01f, 0.095f, 0.085f, 0.090f, 0.082f, 0.055f, 14, shR, shG, shB)
                // Sculpted lapels
                addBox(-0.095f * buildScale, 0.41f, 0.135f * buildScale, 0.068f, 0.26f, 0.03f, darkSuitR, darkSuitG, darkSuitB)
                addBox(0.095f * buildScale, 0.41f, 0.135f * buildScale, 0.068f, 0.26f, 0.03f, darkSuitR, darkSuitG, darkSuitB)
                // Power Tie
                addCylinder(0f, 0.12f, 0.152f * buildScale, 0.042f, 0.015f, 0.024f, 0.014f, 0.36f, 8, tiR, tiG, tiB)
                addEllipsoid(0f, 0.495f, 0.145f * buildScale, 0.034f, 0.030f, 0.026f, 6, 10, tiR, tiG, tiB)
                // Lapel gold pin & pocket square
                addEllipsoid(-0.115f * buildScale, 0.45f, 0.158f * buildScale, 0.018f, 0.018f, 0.012f, 5, 8, 0.96f, 0.80f, 0.20f)
                addBox(0.11f * buildScale, 0.39f, 0.152f * buildScale, 0.055f, 0.028f, 0.018f, tiR, tiG, tiB)
            }
            // Neck
            addCylinder(0f, 0.54f, 0.005f, 0.072f, 0.072f, 0.066f, 0.066f, 0.105f, 12, skR, skG, skB)
        }.build()

        // 3. Detailed Sculpted Head (cranium, jaw, ears, nose, sclera+iris eyes, brows, hair, beard, glasses)
        headMesh = MeshBuilder().apply {
            // Cranium & tapered jaw
            addEllipsoid(0f, 0.12f, 0.005f, 0.118f, 0.142f, 0.128f, 10, 16, skR, skG, skB, taperBottom = 0.78f)
            // Chin
            addEllipsoid(0f, 0.015f, 0.055f, 0.062f, 0.050f, 0.064f, 6, 10, skR, skG, skB)
            // Nose bridge
            addEllipsoid(0f, 0.105f, 0.128f, 0.022f, 0.036f, 0.028f, 6, 10, skR * 0.95f, skG * 0.92f, skB * 0.90f)
            // Ears
            addEllipsoid(-0.118f, 0.115f, 0f, 0.022f, 0.038f, 0.024f, 6, 8, skR * 0.95f, skG * 0.92f, skB * 0.90f)
            addEllipsoid(0.118f, 0.115f, 0f, 0.022f, 0.038f, 0.024f, 6, 8, skR * 0.95f, skG * 0.92f, skB * 0.90f)

            // Eyes (sclera + dark iris)
            addEllipsoid(-0.045f, 0.138f, 0.106f, 0.023f, 0.017f, 0.016f, 6, 8, 0.96f, 0.96f, 0.98f)
            addEllipsoid(0.045f, 0.138f, 0.106f, 0.023f, 0.017f, 0.016f, 6, 8, 0.96f, 0.96f, 0.98f)
            addEllipsoid(-0.045f, 0.138f, 0.119f, 0.012f, 0.012f, 0.008f, 5, 8, 0.12f, 0.16f, 0.24f)
            addEllipsoid(0.045f, 0.138f, 0.119f, 0.012f, 0.012f, 0.008f, 5, 8, 0.12f, 0.16f, 0.24f)

            // Expressive Eyebrows
            addBox(-0.046f, 0.168f, 0.112f, 0.048f, 0.014f, 0.018f, haR * 0.85f, haG * 0.85f, haB * 0.85f)
            addBox(0.046f, 0.168f, 0.112f, 0.048f, 0.014f, 0.018f, haR * 0.85f, haG * 0.85f, haB * 0.85f)

            // Determined mouth line
            addBox(0f, 0.055f, 0.114f, 0.056f, 0.011f, 0.014f, skR * 0.65f, skG * 0.50f, skB * 0.50f)

            // Optional Aviator Sunglasses
            if (def.hasAviators) {
                addEllipsoid(-0.048f, 0.136f, 0.128f, 0.038f, 0.029f, 0.010f, 6, 10, 0.05f, 0.07f, 0.12f)
                addEllipsoid(0.048f, 0.136f, 0.128f, 0.038f, 0.029f, 0.010f, 6, 10, 0.05f, 0.07f, 0.12f)
                // Gold bridge + frames
                addBox(0f, 0.146f, 0.130f, 0.028f, 0.008f, 0.010f, 0.90f, 0.72f, 0.22f)
                addBox(-0.048f, 0.166f, 0.128f, 0.072f, 0.007f, 0.010f, 0.90f, 0.72f, 0.22f)
                addBox(0.048f, 0.166f, 0.128f, 0.072f, 0.007f, 0.010f, 0.90f, 0.72f, 0.22f)
            }

            // Facial hair variants
            when (def.facialHair) {
                FacialHair.FULL_TRIMMED -> {
                    addEllipsoid(0f, 0.035f, 0.050f, 0.108f, 0.068f, 0.088f, 7, 12, haR, haG, haB, taperBottom = 0.75f)
                    addBox(0f, 0.072f, 0.112f, 0.074f, 0.018f, 0.024f, haR, haG, haB)
                }
                FacialHair.STUBBLE -> {
                    addEllipsoid(0f, 0.038f, 0.048f, 0.104f, 0.060f, 0.084f, 6, 12, haR * 0.9f, haG * 0.9f, haB * 0.9f, taperBottom = 0.8f)
                }
                FacialHair.MOUSTACHE -> {
                    addBox(0f, 0.074f, 0.116f, 0.084f, 0.022f, 0.026f, haR, haG, haB)
                }
                FacialHair.NONE -> Unit
            }

            // Signature Hairstyle Sculpting
            // Hair back/top cap
            addEllipsoid(0f, 0.19f, -0.022f, 0.126f, 0.095f, 0.132f, 8, 14, haR, haG, haB)
            when (def.hairStyle) {
                HairStyle.POMPADOUR -> {
                    addEllipsoid(0.01f, 0.25f, 0.055f, 0.118f, 0.068f, 0.118f, 8, 14, haR * 1.06f, haG * 1.04f, haB * 0.95f)
                    addEllipsoid(-0.025f, 0.275f, 0.085f, 0.095f, 0.045f, 0.085f, 6, 12, haR * 1.12f, haG * 1.08f, haB)
                }
                HairStyle.SWEPT_SILVER -> {
                    addEllipsoid(0f, 0.242f, 0.022f, 0.126f, 0.064f, 0.122f, 7, 14, haR, haG, haB)
                    addEllipsoid(-0.095f, 0.165f, -0.01f, 0.042f, 0.068f, 0.092f, 6, 10, haR, haG, haB)
                    addEllipsoid(0.095f, 0.165f, -0.01f, 0.042f, 0.068f, 0.092f, 6, 10, haR, haG, haB)
                }
                HairStyle.EXECUTIVE_PART -> {
                    addEllipsoid(0.025f, 0.242f, 0.032f, 0.122f, 0.058f, 0.118f, 7, 14, haR, haG, haB)
                }
                HairStyle.SHARP_BOB -> {
                    addEllipsoid(0f, 0.23f, -0.01f, 0.132f, 0.072f, 0.138f, 8, 14, haR, haG, haB)
                    addEllipsoid(-0.115f, 0.11f, -0.01f, 0.038f, 0.12f, 0.088f, 6, 10, haR, haG, haB)
                    addEllipsoid(0.115f, 0.11f, -0.01f, 0.038f, 0.12f, 0.088f, 6, 10, haR, haG, haB)
                }
                HairStyle.TACTICAL_BUZZ -> {
                    addEllipsoid(0f, 0.21f, -0.005f, 0.120f, 0.072f, 0.122f, 6, 12, haR, haG, haB)
                }
                HairStyle.SPIKY_CREST -> {
                    addEllipsoid(0f, 0.24f, 0.02f, 0.115f, 0.062f, 0.12f, 6, 12, haR, haG, haB)
                    for (k in -1..1) {
                        addEllipsoid(k * 0.048f, 0.285f, 0.035f, 0.034f, 0.052f, 0.048f, 5, 8, haR, haG, haB)
                    }
                }
            }
        }.build()

        // 4. Upper Arm (tailored sleeve hanging downward from shoulder joint y=0 to y=-0.30)
        upperArmMesh = MeshBuilder().apply {
            val sr = if (def.outfitStyle == OutfitStyle.NEHRU_VEST) shR else stR
            val sg = if (def.outfitStyle == OutfitStyle.NEHRU_VEST) shG else stG
            val sb = if (def.outfitStyle == OutfitStyle.NEHRU_VEST) shB else stB
            addCylinder(0f, -0.30f, 0f, 0.062f * buildScale, 0.062f * buildScale, 0.078f * buildScale, 0.078f * buildScale, 0.30f, 12, sr, sg, sb)
        }.build()

        // 5. Forearm + shirt cuff (from elbow y=0 to wrist y=-0.27)
        forearmMesh = MeshBuilder().apply {
            val sr = if (def.outfitStyle == OutfitStyle.NEHRU_VEST) shR else stR
            val sg = if (def.outfitStyle == OutfitStyle.NEHRU_VEST) shG else stG
            val sb = if (def.outfitStyle == OutfitStyle.NEHRU_VEST) shB else stB
            addCylinder(0f, -0.25f, 0f, 0.052f * buildScale, 0.052f * buildScale, 0.062f * buildScale, 0.062f * buildScale, 0.25f, 12, sr, sg, sb)
            addCylinder(0f, -0.285f, 0f, 0.050f * buildScale, 0.050f * buildScale, 0.051f * buildScale, 0.051f * buildScale, 0.04f, 10, shR, shG, shB)
        }.build()

        // 6. Sculpted Boxing/Fighting Glove or Fist
        handMesh = MeshBuilder().apply {
            addEllipsoid(0f, -0.05f, 0.015f, 0.068f * buildScale, 0.076f * buildScale, 0.088f * buildScale, 8, 12, glR, glG, glB)
            // Cuff band
            addCylinder(0f, -0.015f, 0f, 0.058f * buildScale, 0.058f * buildScale, 0.058f * buildScale, 0.058f * buildScale, 0.045f, 10, 0.94f, 0.76f, 0.22f)
        }.build()

        // 7. Tailored Thigh (y=0 to y=-0.43)
        thighMesh = MeshBuilder().apply {
            addCylinder(0f, -0.43f, 0f, 0.082f * buildScale, 0.082f * buildScale, 0.106f * buildScale, 0.106f * buildScale, 0.43f, 12, darkSuitR, darkSuitG, darkSuitB)
        }.build()

        // 8. Shin / Calf (y=0 to y=-0.41)
        shinMesh = MeshBuilder().apply {
            addCylinder(0f, -0.41f, 0f, 0.062f * buildScale, 0.062f * buildScale, 0.082f * buildScale, 0.082f * buildScale, 0.41f, 12, darkSuitR, darkSuitG, darkSuitB)
        }.build()

        // 9. Polished Dress Shoe / Boot
        shoeMesh = MeshBuilder().apply {
            // Main shoe body
            addEllipsoid(0f, -0.045f, 0.065f, 0.068f * buildScale, 0.052f, 0.135f * buildScale, 7, 12, 0.09f, 0.09f, 0.11f)
            // Sole trim
            addBox(0f, -0.088f, 0.060f, 0.118f * buildScale, 0.022f, 0.23f * buildScale, 0.22f, 0.22f, 0.26f)
        }.build()
    }
}

/**
 * Generates target joint poses for all 18 AnimState clips with continuous procedural motion.
 */
object PoseLibrary {
    fun sample(state: AnimState, t: Float, out: FighterPose) {
        val breathe = sin(t * 3.1f) * 2.5f
        val sway = cos(t * 1.55f) * 2.0f

        when (state) {
            AnimState.IDLE -> {
                out.pelvisY = 0.93f + sin(t * 3.1f) * 0.015f
                out.pelvisPitch = 2f; out.pelvisYaw = -16f; out.pelvisRoll = 0f
                out.torsoPitch = 7f + breathe * 0.4f; out.torsoYaw = 14f + sway; out.torsoRoll = 0f
                out.headPitch = -5f; out.headYaw = 2f
                out.lShoulderPitch = -52f + breathe; out.lShoulderRoll = 18f; out.lElbowPitch = -92f
                out.rShoulderPitch = -46f - breathe; out.rShoulderRoll = -20f; out.rElbowPitch = -102f
                out.lHipPitch = 14f; out.lKneePitch = 22f
                out.rHipPitch = -18f; out.rKneePitch = 20f
            }
            AnimState.WALK -> {
                val c = sin(t * 7.8f)
                out.pelvisY = 0.92f + kotlin.math.abs(c) * 0.03f
                out.pelvisPitch = 4f; out.pelvisYaw = c * 10f; out.pelvisRoll = 0f
                out.torsoPitch = 10f; out.torsoYaw = -c * 12f; out.torsoRoll = c * 2f
                out.headPitch = -6f; out.headYaw = c * 4f
                out.lShoulderPitch = -44f - c * 20f; out.lShoulderRoll = 14f; out.lElbowPitch = -82f
                out.rShoulderPitch = -44f + c * 20f; out.rShoulderRoll = -14f; out.rElbowPitch = -82f
                out.lHipPitch = c * 32f; out.lKneePitch = (if (c < 0) -c * 38f else 12f)
                out.rHipPitch = -c * 32f; out.rKneePitch = (if (c > 0) c * 38f else 12f)
            }
            AnimState.RUN -> {
                val c = sin(t * 12.2f)
                out.pelvisY = 0.91f + kotlin.math.abs(c) * 0.055f
                out.pelvisPitch = 14f; out.pelvisYaw = c * 14f; out.pelvisRoll = 0f
                out.torsoPitch = 22f; out.torsoYaw = -c * 18f; out.torsoRoll = c * 4f
                out.headPitch = -14f; out.headYaw = 0f
                out.lShoulderPitch = -32f - c * 48f; out.lShoulderRoll = 12f; out.lElbowPitch = -95f
                out.rShoulderPitch = -32f + c * 48f; out.rShoulderRoll = -12f; out.rElbowPitch = -95f
                out.lHipPitch = c * 48f; out.lKneePitch = if (c < 0) -c * 58f else 18f
                out.rHipPitch = -c * 48f; out.rKneePitch = if (c > 0) c * 58f else 18f
            }
            AnimState.TURN -> {
                out.pelvisY = 0.91f; out.pelvisYaw = sin(t * 9f) * 32f
                out.pelvisPitch = 0f; out.pelvisRoll = 0f
                out.torsoPitch = 8f; out.torsoYaw = -sin(t * 9f) * 26f; out.torsoRoll = 0f
                out.headPitch = -4f; out.headYaw = 10f
                out.lShoulderPitch = -48f; out.lShoulderRoll = 22f; out.lElbowPitch = -88f
                out.rShoulderPitch = -48f; out.rShoulderRoll = -22f; out.rElbowPitch = -88f
                out.lHipPitch = 18f; out.lKneePitch = 28f
                out.rHipPitch = -14f; out.rKneePitch = 24f
            }
            AnimState.JUMP -> {
                out.pelvisY = 0.96f
                out.pelvisPitch = 6f; out.pelvisYaw = -10f; out.pelvisRoll = 0f
                out.torsoPitch = 14f; out.torsoYaw = 10f; out.torsoRoll = 0f
                out.headPitch = -8f; out.headYaw = 0f
                out.lShoulderPitch = -105f; out.lShoulderRoll = 24f; out.lElbowPitch = -42f
                out.rShoulderPitch = -95f; out.rShoulderRoll = -24f; out.rElbowPitch = -48f
                out.lHipPitch = -42f; out.lKneePitch = 68f
                out.rHipPitch = -22f; out.rKneePitch = 52f
            }
            AnimState.LIGHT_PUNCH -> {
                val p = sin((t * 8.5f).coerceIn(0f, PI.toFloat()))
                out.pelvisY = 0.92f; out.pelvisPitch = 4f; out.pelvisYaw = -22f - p * 18f; out.pelvisRoll = 0f
                out.torsoPitch = 14f; out.torsoYaw = 18f + p * 34f; out.torsoRoll = -4f * p
                out.headPitch = -6f; out.headYaw = -p * 26f
                out.lShoulderPitch = lerp(-56f, -92f, p); out.lShoulderRoll = 10f; out.lElbowPitch = lerp(-92f, -10f, p)
                out.rShoulderPitch = -46f; out.rShoulderRoll = -22f; out.rElbowPitch = -108f
                out.lHipPitch = 20f; out.lKneePitch = 24f
                out.rHipPitch = -22f; out.rKneePitch = 22f
            }
            AnimState.HEAVY_PUNCH -> {
                val p = sin((t * 5.8f).coerceIn(0f, PI.toFloat()))
                out.pelvisY = 0.89f; out.pelvisPitch = 8f; out.pelvisYaw = 28f - p * 68f; out.pelvisRoll = 0f
                out.torsoPitch = 22f; out.torsoYaw = -22f - p * 48f; out.torsoRoll = 8f * p
                out.headPitch = -10f; out.headYaw = p * 38f
                out.lShoulderPitch = -40f; out.lShoulderRoll = 26f; out.lElbowPitch = -108f
                out.rShoulderPitch = lerp(-24f, -98f, p); out.rShoulderRoll = lerp(-28f, -4f, p); out.rElbowPitch = lerp(-86f, -8f, p)
                out.lHipPitch = 28f; out.lKneePitch = 30f
                out.rHipPitch = -28f; out.rKneePitch = 26f
            }
            AnimState.LIGHT_KICK -> {
                val p = sin((t * 7.2f).coerceIn(0f, PI.toFloat()))
                out.pelvisY = 0.94f; out.pelvisPitch = -12f * p; out.pelvisYaw = -20f * p; out.pelvisRoll = 8f * p
                out.torsoPitch = -8f * p; out.torsoYaw = 18f * p; out.torsoRoll = -10f * p
                out.headPitch = 4f; out.headYaw = 0f
                out.lShoulderPitch = -64f; out.lShoulderRoll = 26f; out.lElbowPitch = -82f
                out.rShoulderPitch = -32f; out.rShoulderRoll = -24f; out.rElbowPitch = -92f
                out.lHipPitch = 10f; out.lKneePitch = 14f
                out.rHipPitch = lerp(-10f, -94f, p); out.rKneePitch = lerp(24f, 6f, p)
            }
            AnimState.HEAVY_KICK -> {
                val p = sin((t * 5.2f).coerceIn(0f, PI.toFloat()))
                out.pelvisY = 0.93f; out.pelvisPitch = -18f * p; out.pelvisYaw = p * 145f; out.pelvisRoll = 18f * p
                out.torsoPitch = -14f * p; out.torsoYaw = -26f * p; out.torsoRoll = -18f * p
                out.headPitch = 6f; out.headYaw = -16f * p
                out.lShoulderPitch = -34f; out.lShoulderRoll = 42f; out.lElbowPitch = -62f
                out.rShoulderPitch = -38f; out.rShoulderRoll = -44f; out.rElbowPitch = -66f
                out.lHipPitch = 6f; out.lKneePitch = 10f
                out.rHipPitch = lerp(-10f, -104f, p); out.rKneePitch = lerp(28f, 4f, p)
            }
            AnimState.JUMP_ATTACK -> {
                val p = sin((t * 6.0f).coerceIn(0f, PI.toFloat()))
                out.pelvisY = 0.98f; out.pelvisPitch = -14f * p; out.pelvisYaw = -22f; out.pelvisRoll = 10f
                out.torsoPitch = 18f; out.torsoYaw = 24f; out.torsoRoll = -8f
                out.headPitch = -10f; out.headYaw = 0f
                out.lShoulderPitch = -88f; out.lShoulderRoll = 28f; out.lElbowPitch = -56f
                out.rShoulderPitch = -50f; out.rShoulderRoll = -34f; out.rElbowPitch = -80f
                out.lHipPitch = -54f; out.lKneePitch = 78f
                out.rHipPitch = lerp(-20f, -96f, p); out.rKneePitch = lerp(42f, 8f, p)
            }
            AnimState.GRAB_PUSH -> {
                val p = sin((t * 6.2f).coerceIn(0f, PI.toFloat()))
                out.pelvisY = 0.89f; out.pelvisPitch = 14f * p; out.pelvisYaw = 0f; out.pelvisRoll = 0f
                out.torsoPitch = 24f * p; out.torsoYaw = 0f; out.torsoRoll = 0f
                out.headPitch = -10f; out.headYaw = 0f
                out.lShoulderPitch = lerp(-40f, -95f, p); out.lShoulderRoll = 12f; out.lElbowPitch = lerp(-90f, -14f, p)
                out.rShoulderPitch = lerp(-40f, -95f, p); out.rShoulderRoll = -12f; out.rElbowPitch = lerp(-90f, -14f, p)
                out.lHipPitch = 26f; out.lKneePitch = 30f
                out.rHipPitch = -24f; out.rKneePitch = 22f
            }
            AnimState.SPECIAL_ATTACK -> {
                val p = sin((t * 4.2f).coerceIn(0f, PI.toFloat()))
                out.pelvisY = 0.86f + p * 0.24f
                out.pelvisPitch = 18f * p; out.pelvisYaw = t * 220f * (1f - p * 0.4f); out.pelvisRoll = 0f
                out.torsoPitch = 28f * p; out.torsoYaw = 0f; out.torsoRoll = 0f
                out.headPitch = -16f; out.headYaw = 0f
                out.lShoulderPitch = lerp(-135f, -96f, p); out.lShoulderRoll = lerp(52f, 10f, p); out.lElbowPitch = lerp(-55f, -10f, p)
                out.rShoulderPitch = lerp(-135f, -96f, p); out.rShoulderRoll = lerp(-52f, -10f, p); out.rElbowPitch = lerp(-55f, -10f, p)
                out.lHipPitch = -32f * p; out.lKneePitch = 44f * p
                out.rHipPitch = 22f * p; out.rKneePitch = 32f * p
            }
            AnimState.BLOCK -> {
                out.pelvisY = 0.87f; out.pelvisPitch = 6f; out.pelvisYaw = -12f; out.pelvisRoll = 0f
                out.torsoPitch = 18f; out.torsoYaw = 8f; out.torsoRoll = 0f
                out.headPitch = 8f; out.headYaw = 0f
                out.lShoulderPitch = -92f; out.lShoulderRoll = -14f; out.lElbowPitch = -122f
                out.rShoulderPitch = -92f; out.rShoulderRoll = 14f; out.rElbowPitch = -122f
                out.lHipPitch = 22f; out.lKneePitch = 34f
                out.rHipPitch = -22f; out.rKneePitch = 32f
            }
            AnimState.DODGE -> {
                val p = sin((t * 8.0f).coerceIn(0f, PI.toFloat()))
                out.pelvisY = 0.82f; out.pelvisPitch = 16f; out.pelvisYaw = -28f * p; out.pelvisRoll = -24f * p
                out.torsoPitch = 28f; out.torsoYaw = 20f; out.torsoRoll = -16f * p
                out.headPitch = -14f; out.headYaw = 12f
                out.lShoulderPitch = -62f; out.lShoulderRoll = 36f; out.lElbowPitch = -78f
                out.rShoulderPitch = -42f; out.rShoulderRoll = -36f; out.rElbowPitch = -92f
                out.lHipPitch = 32f; out.lKneePitch = 48f
                out.rHipPitch = -26f; out.rKneePitch = 42f
            }
            AnimState.HIT_STUN -> {
                out.pelvisY = 0.90f; out.pelvisPitch = -14f; out.pelvisYaw = 16f; out.pelvisRoll = -6f
                out.torsoPitch = -24f; out.torsoYaw = 18f; out.torsoRoll = -8f
                out.headPitch = -26f; out.headYaw = 22f
                out.lShoulderPitch = -22f; out.lShoulderRoll = 46f; out.lElbowPitch = -44f
                out.rShoulderPitch = -18f; out.rShoulderRoll = -42f; out.rElbowPitch = -36f
                out.lHipPitch = 18f; out.lKneePitch = 26f
                out.rHipPitch = -16f; out.rKneePitch = 20f
            }
            AnimState.KNOCKBACK -> {
                out.pelvisY = 0.86f; out.pelvisPitch = -34f; out.pelvisYaw = 8f; out.pelvisRoll = -12f
                out.torsoPitch = -32f; out.torsoYaw = 12f; out.torsoRoll = -10f
                out.headPitch = -28f; out.headYaw = 14f
                out.lShoulderPitch = -55f; out.lShoulderRoll = 62f; out.lElbowPitch = -25f
                out.rShoulderPitch = -48f; out.rShoulderRoll = -62f; out.rElbowPitch = -25f
                out.lHipPitch = -18f; out.lKneePitch = 38f
                out.rHipPitch = -26f; out.rKneePitch = 28f
            }
            AnimState.KNOCKOUT -> {
                out.pelvisY = 0.16f; out.pelvisPitch = -88f; out.pelvisYaw = 14f; out.pelvisRoll = 12f
                out.torsoPitch = -4f; out.torsoYaw = 0f; out.torsoRoll = 0f
                out.headPitch = -12f; out.headYaw = 24f
                out.lShoulderPitch = -14f; out.lShoulderRoll = 64f; out.lElbowPitch = -18f
                out.rShoulderPitch = -10f; out.rShoulderRoll = -58f; out.rElbowPitch = -22f
                out.lHipPitch = 12f; out.lKneePitch = 18f
                out.rHipPitch = -6f; out.rKneePitch = 14f
            }
            AnimState.VICTORY -> {
                val pump = sin(t * 5.2f) * 8f
                out.pelvisY = 0.96f + kotlin.math.abs(sin(t * 2.6f)) * 0.03f
                out.pelvisPitch = 0f; out.pelvisYaw = 0f; out.pelvisRoll = 0f
                out.torsoPitch = -6f; out.torsoYaw = sin(t * 2.0f) * 10f; out.torsoRoll = 0f
                out.headPitch = -10f; out.headYaw = 0f
                out.lShoulderPitch = -152f + pump; out.lShoulderRoll = 26f; out.lElbowPitch = -22f
                out.rShoulderPitch = -152f - pump; out.rShoulderRoll = -26f; out.rElbowPitch = -22f
                out.lHipPitch = 8f; out.lKneePitch = 10f
                out.rHipPitch = -8f; out.rKneePitch = 10f
            }
        }
    }
}

/**
 * Draws the articulated hierarchical humanoid rig using shared reusable matrices (zero GC churn).
 */
class FighterRigRenderer {
    private val mRoot = Mat4.identity()
    private val mPelvis = Mat4.identity()
    private val mTorso = Mat4.identity()
    private val mHead = Mat4.identity()
    private val mLArm = Mat4.identity()
    private val mLFore = Mat4.identity()
    private val mLHand = Mat4.identity()
    private val mRArm = Mat4.identity()
    private val mRFore = Mat4.identity()
    private val mRHand = Mat4.identity()
    private val mLThigh = Mat4.identity()
    private val mLShin = Mat4.identity()
    private val mLShoe = Mat4.identity()
    private val mRThigh = Mat4.identity()
    private val mRShin = Mat4.identity()
    private val mRShoe = Mat4.identity()
    private val mTmp = Mat4.identity()
    private val mMvp = Mat4.identity()

    fun draw(
        mesh: FighterMeshSet,
        pose: FighterPose,
        worldPos: Vec3,
        facingDeg: Float,
        flashAmount: Float,
        tintR: Float, tintG: Float, tintB: Float, tintA: Float,
        vpMatrix: FloatArray,
        uMvp: Int, uModel: Int, uTint: Int,
        uMetallic: Int, uShininess: Int, uEmissive: Int, uRimStrength: Int, uFlash: Int,
        aPos: Int, aNormal: Int, aColor: Int,
    ) {
        val h = mesh.heightScale
        val b = mesh.buildScale

        GLES20.glUniform4f(uTint, tintR, tintG, tintB, tintA)
        GLES20.glUniform1f(uFlash, flashAmount)
        GLES20.glUniform1f(uRimStrength, 0.72f)
        GLES20.glUniform1f(uEmissive, 0.0f)

        fun emit(part: Mesh3D, model: FloatArray, metallic: Float, shininess: Float) {
            GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
            Mat4.mul(mMvp, vpMatrix, model)
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mMvp, 0)
            GLES20.glUniform1f(uMetallic, metallic)
            GLES20.glUniform1f(uShininess, shininess)
            part.drawLit(aPos, aNormal, aColor)
        }

        // Root transform
        System.arraycopy(Mat4.identity(), 0, mRoot, 0, 16)
        Mat4.translate(mRoot, worldPos.x, worldPos.y, worldPos.z)
        Mat4.rotate(mRoot, facingDeg, 0f, 1f, 0f)
        Mat4.scale(mRoot, h, h, h)

        // Pelvis
        Mat4.copy(mRoot, mPelvis)
        Mat4.translate(mPelvis, 0f, pose.pelvisY, 0f)
        Mat4.rotate(mPelvis, pose.pelvisYaw, 0f, 1f, 0f)
        Mat4.rotate(mPelvis, pose.pelvisPitch, 1f, 0f, 0f)
        Mat4.rotate(mPelvis, pose.pelvisRoll, 0f, 0f, 1f)
        emit(mesh.pelvisMesh, mPelvis, 0.25f, 24f)

        // Torso
        Mat4.copy(mPelvis, mTorso)
        Mat4.translate(mTorso, 0f, 0.06f, 0f)
        Mat4.rotate(mTorso, pose.torsoYaw, 0f, 1f, 0f)
        Mat4.rotate(mTorso, pose.torsoPitch, 1f, 0f, 0f)
        Mat4.rotate(mTorso, pose.torsoRoll, 0f, 0f, 1f)
        emit(mesh.torsoMesh, mTorso, 0.28f, 32f)

        // Head
        Mat4.copy(mTorso, mHead)
        Mat4.translate(mHead, 0f, 0.61f, 0.01f)
        Mat4.rotate(mHead, pose.headYaw, 0f, 1f, 0f)
        Mat4.rotate(mHead, pose.headPitch, 1f, 0f, 0f)
        emit(mesh.headMesh, mHead, 0.14f, 22f)

        // Left Arm
        Mat4.copy(mTorso, mLArm)
        Mat4.translate(mLArm, -0.27f * b, 0.50f, 0f)
        Mat4.rotate(mLArm, pose.lShoulderRoll, 0f, 0f, -1f)
        Mat4.rotate(mLArm, pose.lShoulderPitch, 1f, 0f, 0f)
        emit(mesh.upperArmMesh, mLArm, 0.20f, 22f)

        Mat4.copy(mLArm, mLFore)
        Mat4.translate(mLFore, 0f, -0.29f, 0f)
        Mat4.rotate(mLFore, pose.lElbowPitch, 1f, 0f, 0f)
        emit(mesh.forearmMesh, mLFore, 0.20f, 22f)

        Mat4.copy(mLFore, mLHand)
        Mat4.translate(mLHand, 0f, -0.28f, 0f)
        emit(mesh.handMesh, mLHand, 0.45f, 44f)

        // Right Arm
        Mat4.copy(mTorso, mRArm)
        Mat4.translate(mRArm, 0.27f * b, 0.50f, 0f)
        Mat4.rotate(mRArm, pose.rShoulderRoll, 0f, 0f, -1f)
        Mat4.rotate(mRArm, pose.rShoulderPitch, 1f, 0f, 0f)
        emit(mesh.upperArmMesh, mRArm, 0.20f, 22f)

        Mat4.copy(mRArm, mRFore)
        Mat4.translate(mRFore, 0f, -0.29f, 0f)
        Mat4.rotate(mRFore, pose.rElbowPitch, 1f, 0f, 0f)
        emit(mesh.forearmMesh, mRFore, 0.20f, 22f)

        Mat4.copy(mRFore, mRHand)
        Mat4.translate(mRHand, 0f, -0.28f, 0f)
        emit(mesh.handMesh, mRHand, 0.45f, 44f)

        // Left Leg
        Mat4.copy(mPelvis, mLThigh)
        Mat4.translate(mLThigh, -0.115f * b, -0.02f, 0f)
        Mat4.rotate(mLThigh, pose.lHipPitch, 1f, 0f, 0f)
        emit(mesh.thighMesh, mLThigh, 0.16f, 20f)

        Mat4.copy(mLThigh, mLShin)
        Mat4.translate(mLShin, 0f, -0.42f, 0f)
        Mat4.rotate(mLShin, pose.lKneePitch, 1f, 0f, 0f)
        emit(mesh.shinMesh, mLShin, 0.16f, 20f)

        Mat4.copy(mLShin, mLShoe)
        Mat4.translate(mLShoe, 0f, -0.41f, 0f)
        emit(mesh.shoeMesh, mLShoe, 0.62f, 64f)

        // Right Leg
        Mat4.copy(mPelvis, mRThigh)
        Mat4.translate(mRThigh, 0.115f * b, -0.02f, 0f)
        Mat4.rotate(mRThigh, pose.rHipPitch, 1f, 0f, 0f)
        emit(mesh.thighMesh, mRThigh, 0.16f, 20f)

        Mat4.copy(mRThigh, mRShin)
        Mat4.translate(mRShin, 0f, -0.42f, 0f)
        Mat4.rotate(mRShin, pose.rKneePitch, 1f, 0f, 0f)
        emit(mesh.shinMesh, mRShin, 0.16f, 20f)

        Mat4.copy(mRShin, mRShoe)
        Mat4.translate(mRShoe, 0f, -0.41f, 0f)
        emit(mesh.shoeMesh, mRShoe, 0.62f, 64f)
    }
}
