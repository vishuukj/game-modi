package com.example.engine3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import com.example.game.GameEngine
import com.example.game.GraphicsQuality
import com.example.game.HudSnapshot
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sin

/**
 * High-performance OpenGL ES 2.0 3D stadium renderer running smoothly on GL thread.
 * Never triggers Compose recompositions inside onDrawFrame except via throttled HUD snapshot callback.
 */
class StadiumRenderer(
    val engine: GameEngine,
    private val onHudSnapshot: (HudSnapshot) -> Unit,
) : GLSurfaceView.Renderer {

    private lateinit var litShader: ShaderProgram
    private lateinit var fxShader: ShaderProgram
    private lateinit var arenaMesh: Mesh3D
    private lateinit var ledRimMesh: Mesh3D
    private lateinit var crowdMesh: Mesh3D
    private lateinit var spotBeamsMesh: Mesh3D
    private lateinit var shadowMesh: Mesh3D
    private lateinit var shockwaveMesh: Mesh3D
    private lateinit var particleMesh: Mesh3D
    private lateinit var hurtboxWire: Mesh3D
    private lateinit var hitboxWire: Mesh3D

    private val rigRenderer = FighterRigRenderer()
    private val meshCache = HashMap<String, FighterMeshSet>()

    private val projMatrix = Mat4.identity()
    private val viewMatrix = Mat4.identity()
    private val vpMatrix = Mat4.identity()
    private val mModel = Mat4.identity()
    private val mMvp = Mat4.identity()

    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    private var builtCrowdQuality: GraphicsQuality = GraphicsQuality.HIGH

    private var lastFrameNs: Long = 0L
    private var totalTimeSec: Float = 0f
    private var hudAccum: Float = 0f
    private var fpsAccum: Float = 0f
    private var fpsFrames: Int = 0
    private var currentFps: Int = 60

    // Cached shader locations
    private var lPos = 0; private var lNor = 0; private var lCol = 0
    private var lMvp = 0; private var lModel = 0; private var lCam = 0
    private var lTint = 0; private var lMet = 0; private var lShi = 0
    private var lEmi = 0; private var lRim = 0; private var lFlash = 0
    private var lFogS = 0; private var lFogE = 0; private var lFogC = 0
    private var lKeyD = 0; private var lKeyC = 0; private var lRimA = 0; private var lRimB = 0

    private var fPos = 0; private var fCol = 0; private var fMvp = 0; private var fTint = 0

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.03f, 0.045f, 0.085f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        litShader = ShaderProgram(ShaderProgram.LIT_VERT, ShaderProgram.LIT_FRAG)
        fxShader = ShaderProgram(ShaderProgram.FX_VERT, ShaderProgram.FX_FRAG)

        lPos = litShader.attr("aPos")
        lNor = litShader.attr("aNormal")
        lCol = litShader.attr("aColor")
        lMvp = litShader.uniform("uMvp")
        lModel = litShader.uniform("uModel")
        lCam = litShader.uniform("uCameraPos")
        lTint = litShader.uniform("uTint")
        lMet = litShader.uniform("uMetallic")
        lShi = litShader.uniform("uShininess")
        lEmi = litShader.uniform("uEmissive")
        lRim = litShader.uniform("uRimStrength")
        lFlash = litShader.uniform("uFlash")
        lFogS = litShader.uniform("uFogStart")
        lFogE = litShader.uniform("uFogEnd")
        lFogC = litShader.uniform("uFogColor")
        lKeyD = litShader.uniform("uKeyDir")
        lKeyC = litShader.uniform("uKeyColor")
        lRimA = litShader.uniform("uRimAColor")
        lRimB = litShader.uniform("uRimBColor")

        fPos = fxShader.attr("aPos")
        fCol = fxShader.attr("aColor")
        fMvp = fxShader.uniform("uMvp")
        fTint = fxShader.uniform("uColor")

        arenaMesh = StadiumBuilder.buildArenaBase()
        ledRimMesh = StadiumBuilder.buildLedRimMesh()
        crowdMesh = StadiumBuilder.buildCrowdMesh(graphicsQuality.crowdCount)
        builtCrowdQuality = graphicsQuality
        spotBeamsMesh = StadiumBuilder.buildSpotBeamsMesh()
        shadowMesh = StadiumBuilder.buildContactShadow()
        shockwaveMesh = StadiumBuilder.buildShockwaveUnit()
        particleMesh = StadiumBuilder.buildParticleUnit()
        hurtboxWire = StadiumBuilder.buildHitboxWire(0.0f, 0.85f, 1.0f)
        hitboxWire = StadiumBuilder.buildHitboxWire(1.0f, 0.22f, 0.34f)
        meshCache.clear()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        val fov = if (aspect < 0.85f) 58f else 48f
        Mat4.perspective(projMatrix, fov, aspect, 0.3f, 80f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        totalTimeSec += dt

        fpsAccum += dt
        fpsFrames += 1
        if (fpsAccum >= 0.5f) {
            currentFps = (fpsFrames / fpsAccum).toInt()
            fpsAccum = 0f
            fpsFrames = 0
        }

        if (builtCrowdQuality != graphicsQuality) {
            crowdMesh = StadiumBuilder.buildCrowdMesh(graphicsQuality.crowdCount)
            builtCrowdQuality = graphicsQuality
        }

        engine.update(dt, totalTimeSec)

        // Update camera matrices
        val eye = engine.camera.shakenEye()
        Mat4.lookAt(viewMatrix, eye, engine.camera.target)
        Mat4.mul(vpMatrix, projMatrix, viewMatrix)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Render Lit Stadium + Animated Crowd + Articulated Fighters
        litShader.use()
        GLES20.glUniform3f(lCam, eye.x, eye.y, eye.z)
        GLES20.glUniform1f(lFogS, 18f)
        GLES20.glUniform1f(lFogE, 46f)
        GLES20.glUniform3f(lFogC, 0.035f, 0.052f, 0.105f)
        GLES20.glUniform3f(lKeyD, 0.25f, 0.92f, 0.35f)
        GLES20.glUniform3f(lKeyC, 1.0f, 0.94f, 0.82f)
        GLES20.glUniform3f(lRimA, 0.05f, 0.82f, 1.0f)
        GLES20.glUniform3f(lRimB, 1.0f, 0.26f, 0.42f)

        // Arena floor & structure
        System.arraycopy(Mat4.identity(), 0, mModel, 0, 16)
        GLES20.glUniformMatrix4fv(lModel, 1, false, mModel, 0)
        GLES20.glUniformMatrix4fv(lMvp, 1, false, vpMatrix, 0)
        GLES20.glUniform4f(lTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(lMet, 0.38f)
        GLES20.glUniform1f(lShi, 36f)
        GLES20.glUniform1f(lEmi, 0.0f)
        GLES20.glUniform1f(lRim, 0.22f)
        GLES20.glUniform1f(lFlash, engine.screenFlash * 0.25f)
        arenaMesh.drawLit(lPos, lNor, lCol)

        // Pulsing dynamic LED octagon rim
        val ledPulse = 0.55f + 0.35f * sin(totalTimeSec * 4.0f)
        GLES20.glUniform4f(lTint, engine.arenaLedColor.first, engine.arenaLedColor.second, engine.arenaLedColor.third, 1f)
        GLES20.glUniform1f(lEmi, ledPulse)
        ledRimMesh.drawLit(lPos, lNor, lCol)

        // Animated cheering crowd bowl
        System.arraycopy(Mat4.identity(), 0, mModel, 0, 16)
        val crowdBounce = sin(totalTimeSec * 5.2f) * (if (engine.screenFlash > 0.1f) 0.18f else 0.05f)
        Mat4.translate(mModel, 0f, crowdBounce, 0f)
        GLES20.glUniformMatrix4fv(lModel, 1, false, mModel, 0)
        Mat4.mul(mMvp, vpMatrix, mModel)
        GLES20.glUniformMatrix4fv(lMvp, 1, false, mMvp, 0)
        GLES20.glUniform4f(lTint, 0.92f, 0.94f, 1f, 1f)
        GLES20.glUniform1f(lEmi, 0.04f)
        GLES20.glUniform1f(lRim, 0.12f)
        crowdMesh.drawLit(lPos, lNor, lCol)

        // Render Fighter 1
        val mesh1 = getOrBuildMesh(engine.p1.def.id, engine.p1.skin.id, engine.p1.def, engine.p1.skin)
        rigRenderer.draw(
            mesh = mesh1,
            pose = engine.p1.pose,
            worldPos = engine.p1.pos,
            facingDeg = engine.p1.facingDeg,
            flashAmount = engine.p1.flashTimer,
            tintR = 1f, tintG = 1f, tintB = 1f, tintA = 1f,
            vpMatrix = vpMatrix,
            uMvp = lMvp, uModel = lModel, uTint = lTint,
            uMetallic = lMet, uShininess = lShi, uEmissive = lEmi, uRimStrength = lRim, uFlash = lFlash,
            aPos = lPos, aNormal = lNor, aColor = lCol,
        )

        // Render Fighter 2 (hidden during menu showcase)
        if (!engine.showcaseMode) {
            val mesh2 = getOrBuildMesh(engine.p2.def.id, engine.p2.skin.id, engine.p2.def, engine.p2.skin)
            rigRenderer.draw(
                mesh = mesh2,
                pose = engine.p2.pose,
                worldPos = engine.p2.pos,
                facingDeg = engine.p2.facingDeg,
                flashAmount = engine.p2.flashTimer,
                tintR = 1f, tintG = 1f, tintB = 1f, tintA = 1f,
                vpMatrix = vpMatrix,
                uMvp = lMvp, uModel = lModel, uTint = lTint,
                uMetallic = lMet, uShininess = lShi, uEmissive = lEmi, uRimStrength = lRim, uFlash = lFlash,
                aPos = lPos, aNormal = lNor, aColor = lCol,
            )
        }

        // 2. Transparent & Additive FX Pass (contact shadows, shockwaves, spotlights, particles, hitboxes)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        fxShader.use()

        // Contact shadows
        if (graphicsQuality.showContactShadows) {
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            drawShadow(engine.p1.pos.x, engine.p1.pos.y, engine.p1.pos.z)
            if (!engine.showcaseMode) {
                drawShadow(engine.p2.pos.x, engine.p2.pos.y, engine.p2.pos.z)
            }
        }

        // Additive glow effects
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)

        // Volumetric sweeping spotlight beams
        if (graphicsQuality.showSpotBeams) {
            System.arraycopy(Mat4.identity(), 0, mModel, 0, 16)
            Mat4.rotate(mModel, totalTimeSec * 8f, 0f, 1f, 0f)
            Mat4.mul(mMvp, vpMatrix, mModel)
            GLES20.glUniformMatrix4fv(fMvp, 1, false, mMvp, 0)
            GLES20.glUniform4f(fTint, 1f, 1f, 1f, 0.72f)
            spotBeamsMesh.drawFx(fPos, fCol)
        }

        // Expanding ground shockwaves
        for (sw in engine.particles.shockwaves) {
            val alpha = (sw.life / sw.maxLife).coerceIn(0f, 1f)
            System.arraycopy(Mat4.identity(), 0, mModel, 0, 16)
            Mat4.translate(mModel, sw.x, sw.y, sw.z)
            Mat4.scale(mModel, sw.radius, 1f, sw.radius)
            Mat4.mul(mMvp, vpMatrix, mModel)
            GLES20.glUniformMatrix4fv(fMvp, 1, false, mMvp, 0)
            GLES20.glUniform4f(fTint, sw.r, sw.g, sw.b, alpha * 0.9f)
            shockwaveMesh.drawFx(fPos, fCol)
        }

        // Spark, dust, and energy particles
        for (p in engine.particles.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            System.arraycopy(Mat4.identity(), 0, mModel, 0, 16)
            Mat4.translate(mModel, p.x, p.y, p.z)
            val s = p.size * (0.5f + alpha * 0.8f)
            Mat4.scale(mModel, s, s, s)
            Mat4.mul(mMvp, vpMatrix, mModel)
            GLES20.glUniformMatrix4fv(fMvp, 1, false, mMvp, 0)
            GLES20.glUniform4f(fTint, p.r, p.g, p.b, alpha)
            particleMesh.drawFx(fPos, fCol)
        }

        // Optional Practice Mode hitbox & hurtbox wireframe visualizer
        if (engine.showHitboxes && !engine.showcaseMode) {
            drawWire(hurtboxWire, engine.p1.pos.x, engine.p1.pos.y + 0.95f, engine.p1.pos.z, 0.82f, 1.85f, 0.82f)
            drawWire(hurtboxWire, engine.p2.pos.x, engine.p2.pos.y + 0.95f, engine.p2.pos.z, 0.82f, 1.85f, 0.82f)
            if (engine.p1.lastHitboxActive) {
                val r = engine.p1.lastHitboxRadius * 1.4f
                drawWire(hitboxWire, engine.p1.lastHitboxPos.x, engine.p1.lastHitboxPos.y, engine.p1.lastHitboxPos.z, r, r, r)
            }
            if (engine.p2.lastHitboxActive) {
                val r = engine.p2.lastHitboxRadius * 1.4f
                drawWire(hitboxWire, engine.p2.lastHitboxPos.x, engine.p2.lastHitboxPos.y, engine.p2.lastHitboxPos.z, r, r, r)
            }
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)

        // Throttle HUD updates to Compose (~30 Hz) to keep 60 FPS smooth
        hudAccum += dt
        if (!engine.showcaseMode && hudAccum >= 0.032f) {
            hudAccum = 0f
            onHudSnapshot(engine.snapshot(currentFps))
        }
    }

    private fun drawShadow(x: Float, y: Float, z: Float) {
        val scale = (1.15f - y * 0.14f).coerceIn(0.45f, 1.15f)
        val alpha = (0.75f - y * 0.12f).coerceIn(0.15f, 0.75f)
        System.arraycopy(Mat4.identity(), 0, mModel, 0, 16)
        Mat4.translate(mModel, x, 0.02f, z)
        Mat4.scale(mModel, scale, 1f, scale)
        Mat4.mul(mMvp, vpMatrix, mModel)
        GLES20.glUniformMatrix4fv(fMvp, 1, false, mMvp, 0)
        GLES20.glUniform4f(fTint, 0f, 0f, 0f, alpha)
        shadowMesh.drawFx(fPos, fCol)
    }

    private fun drawWire(mesh: Mesh3D, x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float) {
        System.arraycopy(Mat4.identity(), 0, mModel, 0, 16)
        Mat4.translate(mModel, x, y, z)
        Mat4.scale(mModel, sx, sy, sz)
        Mat4.mul(mMvp, vpMatrix, mModel)
        GLES20.glUniformMatrix4fv(fMvp, 1, false, mMvp, 0)
        GLES20.glUniform4f(fTint, 1f, 1f, 1f, 0.9f)
        mesh.drawFx(fPos, fCol)
    }

    private fun getOrBuildMesh(
        charId: String,
        skinId: String,
        def: com.example.game.CharacterDef,
        skin: com.example.game.FighterSkin,
    ): FighterMeshSet {
        val key = "$charId:$skinId"
        return meshCache.getOrPut(key) { FighterMeshSet(def, skin) }
    }
}
