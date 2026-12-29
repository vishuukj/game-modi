package com.example.engine3d

import android.opengl.GLES20
import android.util.Log

/**
 * Dual GLSL ES 2.0 shaders:
 * 1) litProgram: PBR-inspired Blinn-Phong + hemisphere ambient + warm key + cyan/crimson stadium rims + Fresnel + distance fog.
 * 2) fxProgram: Unlit additive/alpha shader for volumetric spotlight beams, particles, shockwaves, contact shadows, and hitboxes.
 */
class ShaderProgram(vertexSrc: String, fragmentSrc: String) {
    val programId: Int

    init {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vs)
        GLES20.glAttachShader(programId, fs)
        GLES20.glLinkProgram(programId)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val info = GLES20.glGetProgramInfoLog(programId)
            GLES20.glDeleteProgram(programId)
            throw RuntimeException("GL Program link error: $info")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val info = GLES20.glGetShaderInfoLog(shader)
            Log.e("ShaderProgram", "Shader compile error: $info")
            GLES20.glDeleteShader(shader)
            throw RuntimeException("GL Shader compile error: $info")
        }
        return shader
    }

    fun use() = GLES20.glUseProgram(programId)
    fun attr(name: String): Int = GLES20.glGetAttribLocation(programId, name)
    fun uniform(name: String): Int = GLES20.glGetUniformLocation(programId, name)
    fun release() = GLES20.glDeleteProgram(programId)

    companion object {
        const val LIT_VERT = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec4 aColor;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec4 vColor;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vWorldNormal = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);
                vColor = aColor;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        const val LIT_FRAG = """
            precision mediump float;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec4 vColor;
            uniform vec3 uCameraPos;
            uniform vec4 uTint;
            uniform float uMetallic;
            uniform float uShininess;
            uniform float uEmissive;
            uniform float uRimStrength;
            uniform float uFlash;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform vec3 uFogColor;
            uniform vec3 uKeyDir;
            uniform vec3 uKeyColor;
            uniform vec3 uRimAColor;
            uniform vec3 uRimBColor;

            void main() {
                vec3 base = vColor.rgb * uTint.rgb;
                vec3 N = normalize(vWorldNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);

                // Hemisphere ambient
                float hemi = N.y * 0.5 + 0.5;
                vec3 ambient = mix(vec3(0.08, 0.10, 0.17), vec3(0.26, 0.30, 0.42), hemi);

                // Key warm stadium spotlight
                vec3 L1 = normalize(uKeyDir);
                float ndl1 = max(dot(N, L1), 0.0);
                vec3 H1 = normalize(L1 + V);
                float spec1 = pow(max(dot(N, H1), 0.0), uShininess) * (0.28 + 0.62 * uMetallic);
                vec3 keyLight = uKeyColor * ndl1 * 1.15;

                // Electric cyan rim tower light (left back)
                vec3 L2 = normalize(vec3(-0.78, 0.48, -0.45));
                float ndl2 = max(dot(N, L2), 0.0);
                vec3 H2 = normalize(L2 + V);
                float spec2 = pow(max(dot(N, H2), 0.0), uShininess * 0.7) * 0.35;
                vec3 rimLightA = uRimAColor * ndl2 * 0.55;

                // Crimson rim tower light (right back)
                vec3 L3 = normalize(vec3(0.78, 0.48, -0.45));
                float ndl3 = max(dot(N, L3), 0.0);
                vec3 H3 = normalize(L3 + V);
                float spec3 = pow(max(dot(N, H3), 0.0), uShininess * 0.7) * 0.35;
                vec3 rimLightB = uRimBColor * ndl3 * 0.50;

                // Fresnel edge glow for dramatic character pop
                float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0) * uRimStrength;
                vec3 rimGlow = mix(uRimAColor, uRimBColor, clamp(vWorldPos.x * 0.15 + 0.5, 0.0, 1.0)) * fresnel;

                // Arena center bounce illumination
                float distXZ = length(vWorldPos.xz);
                float arenaGlow = clamp(1.0 - distXZ / 14.0, 0.0, 1.0) * 0.14;

                vec3 lit = base * (ambient + keyLight + rimLightA + rimLightB + vec3(arenaGlow));
                lit += uKeyColor * spec1 * mix(vec3(1.0), base, uMetallic * 0.5);
                lit += uRimAColor * spec2 * 0.55 + uRimBColor * spec3 * 0.50;
                lit += rimGlow;
                lit += base * uEmissive;
                lit += vec3(uFlash * 0.45, uFlash * 0.38, uFlash * 0.28);

                // Subtle distance fog
                float camDist = length(uCameraPos - vWorldPos);
                float fog = clamp((camDist - uFogStart) / (uFogEnd - uFogStart), 0.0, 1.0);
                lit = mix(lit, uFogColor, fog * 0.85);

                gl_FragColor = vec4(clamp(lit, 0.0, 1.0), vColor.a * uTint.a);
            }
        """

        const val FX_VERT = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec4 aColor;
            varying vec4 vColor;
            void main() {
                vColor = aColor;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        const val FX_FRAG = """
            precision mediump float;
            varying vec4 vColor;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = vColor * uColor;
            }
        """
    }
}
