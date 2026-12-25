package com.example.game.engine

import android.opengl.GLES30
import android.util.Log

/**
 * OpenGL ES 3.0 (#version 300 es) flat-shaded atmospheric shader program.
 * Features directional moonlight, hemisphere ambient bounce, silhouette rim light,
 * warm hero-lantern point light, shrine glow, exponential forest fog, and hit-flash tint.
 */
class LitShaderProgram {
    val programId: Int
    val uMvp: Int
    val uModel: Int
    val uCamPos: Int
    val uLightPos: Int
    val uLightColor: Int
    val uShrinePos: Int
    val uTint: Int
    val uFlash: Int
    val uEmissive: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uSceneDim: Int
    val uAlpha: Int
    val uAmbientScale: Int
    val uHeroLightBoost: Int
    val uTorchCount: Int
    val uTorchPos: Int
    val uTorchColor: Int

    init {
        programId = compileAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvp = GLES30.glGetUniformLocation(programId, "uMvp")
        uModel = GLES30.glGetUniformLocation(programId, "uModel")
        uCamPos = GLES30.glGetUniformLocation(programId, "uCamPos")
        uLightPos = GLES30.glGetUniformLocation(programId, "uLightPos")
        uLightColor = GLES30.glGetUniformLocation(programId, "uLightColor")
        uShrinePos = GLES30.glGetUniformLocation(programId, "uShrinePos")
        uTint = GLES30.glGetUniformLocation(programId, "uTint")
        uFlash = GLES30.glGetUniformLocation(programId, "uFlash")
        uEmissive = GLES30.glGetUniformLocation(programId, "uEmissive")
        uFogColor = GLES30.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES30.glGetUniformLocation(programId, "uFogDensity")
        uSceneDim = GLES30.glGetUniformLocation(programId, "uSceneDim")
        uAlpha = GLES30.glGetUniformLocation(programId, "uAlpha")
        uAmbientScale = GLES30.glGetUniformLocation(programId, "uAmbientScale")
        uHeroLightBoost = GLES30.glGetUniformLocation(programId, "uHeroLightBoost")
        uTorchCount = GLES30.glGetUniformLocation(programId, "uTorchCount")
        uTorchPos = GLES30.glGetUniformLocation(programId, "uTorchPos")
        uTorchColor = GLES30.glGetUniformLocation(programId, "uTorchColor")
    }

    fun use() = GLES30.glUseProgram(programId)

    fun release() = GLES30.glDeleteProgram(programId)

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            precision highp float;

            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec4 aColor;

            uniform mat4 uMvp;
            uniform mat4 uModel;

            out vec3 vWorldPos;
            out vec3 vNormal;
            out vec4 vColor;

            void main() {
                vec4 world = uModel * vec4(aPos, 1.0);
                vWorldPos = world.xyz;
                vNormal = normalize(mat3(uModel) * aNormal);
                vColor = aColor;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision highp float;

            in vec3 vWorldPos;
            in vec3 vNormal;
            in vec4 vColor;

            uniform vec3 uCamPos;
            uniform vec3 uLightPos;
            uniform vec3 uLightColor;
            uniform vec3 uShrinePos;
            uniform vec3 uTint;
            uniform float uFlash;
            uniform float uEmissive;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uSceneDim;
            uniform float uAlpha;
            uniform float uAmbientScale;
            uniform float uHeroLightBoost;
            uniform int uTorchCount;
            uniform vec3 uTorchPos[8];
            uniform vec3 uTorchColor[8];

            out vec4 fragColor;

            void main() {
                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCamPos - vWorldPos);

                float envScale = clamp(uAmbientScale, 0.04, 1.25);
                float heroBoost = max(uHeroLightBoost, 0.5);

                // Cold misty moonlight directional key light
                vec3 L = normalize(vec3(0.45, 0.82, 0.35));
                float ndl = max(dot(N, L), 0.0);
                vec3 keyLight = vec3(0.76, 0.86, 0.96) * ndl * 0.92 * envScale;

                // Secondary subtle opposite fill bounce so silhouettes remain readable
                vec3 L2 = normalize(vec3(-0.6, 0.25, -0.5));
                vec3 fillLight = vec3(0.24, 0.36, 0.32) * max(dot(N, L2), 0.0) * 0.55 * envScale;

                // Hemisphere ambient: misty teal sky above, damp mossy floor bounce below
                float hemi = N.y * 0.5 + 0.5;
                vec3 ambient = mix(vec3(0.11, 0.16, 0.12), vec3(0.24, 0.34, 0.35), hemi) * envScale;

                // Crisp warm point light (hero lantern glow + slash sparks)
                vec3 toHeroLight = uLightPos - vWorldPos;
                float dHero = length(toHeroLight);
                // In deep dark caverns (envScale < 0.5), extend torch reach smoothly for dramatic falloff
                float linAtt = mix(0.055, 0.09, clamp(envScale, 0.0, 1.0));
                float quadAtt = mix(0.016, 0.045, clamp(envScale, 0.0, 1.0));
                float attHero = 1.0 / (1.0 + linAtt * dHero + quadAtt * dHero * dHero);
                float ndh = max(dot(N, normalize(toHeroLight)), 0.0);
                vec3 heroGlow = uLightColor * (0.38 + 0.62 * ndh) * attHero * 1.45 * heroBoost;

                // Ancient amber / crystal shrine beacon glow
                vec3 toShrine = uShrinePos - vWorldPos;
                float dShrine = length(toShrine);
                float attShrine = 1.0 / (1.0 + 0.08 * dShrine + 0.03 * dShrine * dShrine);
                vec3 shrineGlow = vec3(1.0, 0.68, 0.26) * attShrine * mix(0.75, 1.05, envScale);

                // Dynamic cavern brazier / torch point lights illuminating tunnel walls and floors
                vec3 torchGlow = vec3(0.0);
                for (int i = 0; i < 8; i++) {
                    if (i >= uTorchCount) break;
                    vec3 toTorch = uTorchPos[i] - vWorldPos;
                    float dTorch = length(toTorch);
                    float attTorch = 1.0 / (1.0 + 0.14 * dTorch + 0.042 * dTorch * dTorch);
                    float ndt = max(dot(N, normalize(toTorch)), 0.0);
                    torchGlow += uTorchColor[i] * (0.42 + 0.58 * ndt) * attTorch * 1.65;
                }

                // Dramatic Fresnel rim light for dark low-poly readability (fades far outside hero/torch light)
                float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0);
                float rimReach = mix(clamp((attHero + length(torchGlow) * 0.45) * 2.2, 0.08, 1.0), 1.0, envScale);
                vec3 rimLight = vec3(0.42, 0.62, 0.58) * rim * 0.48 * rimReach * mix(0.45, 1.0, envScale);

                vec3 baseCol = vColor.rgb * uTint;
                vec3 lit = baseCol * (ambient + keyLight + fillLight + heroGlow + shrineGlow + torchGlow) + rimLight;

                // Slight self-illumination for glowing eyes, rune crystals, and amber blade cores
                float lum = dot(vColor.rgb, vec3(0.299, 0.587, 0.114));
                if (lum > 0.68 && vColor.r > vColor.b * 1.25) {
                    lit += vColor.rgb * 0.65;
                }
                lit = mix(lit, baseCol * 1.65, uEmissive);

                // Impact hit-flash
                lit = mix(lit, vec3(1.0, 0.90, 0.75), uFlash);

                // Atmospheric exponential mist fog
                float dist = length(uCamPos - vWorldPos);
                float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.45));
                fogFactor = clamp(fogFactor, 0.0, 1.0);
                vec3 finalRgb = mix(lit, uFogColor, fogFactor);
                // Smooth cinematic darkening during spell conjurations so unlit 3D magic glows vividly
                finalRgb *= mix(1.0, 0.34, clamp(uSceneDim, 0.0, 1.0));

                fragColor = vec4(finalRgb, vColor.a * uAlpha);
            }
        """
    }
}

/**
 * Translucent OpenGL ES 3.0 (#version 300 es) shader for vision cones, stealth backstab arcs,
 * sword slash ribbons, fireflies, and combat sparks.
 */
class UnlitEffectShader {
    val programId: Int
    val uMvp: Int
    val uColor: Int
    val uAlphaScale: Int

    init {
        programId = compileAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvp = GLES30.glGetUniformLocation(programId, "uMvp")
        uColor = GLES30.glGetUniformLocation(programId, "uColor")
        uAlphaScale = GLES30.glGetUniformLocation(programId, "uAlphaScale")
    }

    fun use() = GLES30.glUseProgram(programId)

    fun release() = GLES30.glDeleteProgram(programId)

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            precision highp float;

            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec4 aColor;

            uniform mat4 uMvp;
            out vec4 vColor;

            void main() {
                vColor = aColor;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision highp float;

            in vec4 vColor;
            uniform vec3 uColor;
            uniform float uAlphaScale;
            out vec4 fragColor;

            void main() {
                fragColor = vec4(vColor.rgb * uColor, vColor.a * uAlphaScale);
            }
        """
    }
}

private fun compileAndLink(vsSource: String, fsSource: String): Int {
    val vs = compileShader(GLES30.GL_VERTEX_SHADER, vsSource)
    val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fsSource)
    val prog = GLES30.glCreateProgram()
    GLES30.glAttachShader(prog, vs)
    GLES30.glAttachShader(prog, fs)
    GLES30.glLinkProgram(prog)
    val status = IntArray(1)
    GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, status, 0)
    if (status[0] == 0) {
        val log = GLES30.glGetProgramInfoLog(prog)
        Log.e("ShaderProgram", "Link error: $log")
        GLES30.glDeleteProgram(prog)
    }
    GLES30.glDeleteShader(vs)
    GLES30.glDeleteShader(fs)
    return prog
}

private fun compileShader(type: Int, source: String): Int {
    val shader = GLES30.glCreateShader(type)
    GLES30.glShaderSource(shader, source)
    GLES30.glCompileShader(shader)
    val status = IntArray(1)
    GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
    if (status[0] == 0) {
        val log = GLES30.glGetShaderInfoLog(shader)
        Log.e("ShaderProgram", "Compile error: $log")
    }
    return shader
}
