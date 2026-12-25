package com.example.game.world

import android.content.Context

enum class GraphicsPreset(
    val label: String,
    val description: String,
    val renderScale: Float,
    val fogDensity: FogDensityLevel,
    val ambientLife: AmbientLifeLevel,
    val vfxQuality: VfxQuality,
    val farDrawDistance: Float,
    val maxParticlesScale: Float,
) {
    LOW(
        label = "Leve",
        description = "Máxima fluidez em aparelhos básicos",
        renderScale = 0.62f,
        fogDensity = FogDensityLevel.LOW,
        ambientLife = AmbientLifeLevel.OFF,
        vfxQuality = VfxQuality.SIMPLE,
        farDrawDistance = 42f,
        maxParticlesScale = 0.45f,
    ),
    BALANCED(
        label = "Equilibrado",
        description = "Ótimo balanço entre visual e FPS",
        renderScale = 0.78f,
        fogDensity = FogDensityLevel.MEDIUM,
        ambientLife = AmbientLifeLevel.LOW,
        vfxQuality = VfxQuality.FULL,
        farDrawDistance = 56f,
        maxParticlesScale = 0.75f,
    ),
    HIGH(
        label = "Alto",
        description = "Neblina densa, fauna e VFX completos",
        renderScale = 0.90f,
        fogDensity = FogDensityLevel.DENSE,
        ambientLife = AmbientLifeLevel.NORMAL,
        vfxQuality = VfxQuality.FULL,
        farDrawDistance = 72f,
        maxParticlesScale = 1.0f,
    ),
    ULTRA(
        label = "Ultra",
        description = "Resolução nativa, horizonte máximo e atmosfera rica",
        renderScale = 1.0f,
        fogDensity = FogDensityLevel.DENSE,
        ambientLife = AmbientLifeLevel.RICH,
        vfxQuality = VfxQuality.FULL,
        farDrawDistance = 92f,
        maxParticlesScale = 1.35f,
    ),
}

enum class FogDensityLevel(val label: String, val multiplier: Float) {
    LOW("Leve", 0.74f),
    MEDIUM("Média", 1.0f),
    DENSE("Densa", 1.36f),
}

enum class AmbientLifeLevel(val label: String, val densityMultiplier: Float) {
    OFF("Desl.", 0f),
    LOW("Baixa", 0.55f),
    NORMAL("Normal", 1.0f),
    RICH("Rica", 1.55f),
}

enum class VfxQuality(val label: String) {
    SIMPLE("Simples"),
    FULL("Completo"),
}

enum class StickSize(val label: String, val dpValue: Int) {
    SMALL("Pequeno", 112),
    MEDIUM("Médio", 132),
    LARGE("Grande", 156),
}

data class GameSettings(
    val graphicsPreset: GraphicsPreset = GraphicsPreset.HIGH,
    val renderScale: Float = graphicsPreset.renderScale,
    val fogDensity: FogDensityLevel = graphicsPreset.fogDensity,
    val ambientLife: AmbientLifeLevel = graphicsPreset.ambientLife,
    val vfxQuality: VfxQuality = graphicsPreset.vfxQuality,
    val farDrawDistance: Float = graphicsPreset.farDrawDistance,
    val showFps: Boolean = false,
    val dynamicLightBoost: Boolean = true,
    val masterMuted: Boolean = false,
    val musicVolume: Float = 0.80f,
    val sfxVolume: Float = 0.88f,
    val cameraSensitivity: Float = 1.0f,
    val invertCameraX: Boolean = false,
    val stickSize: StickSize = StickSize.MEDIUM,
    val hapticFeedback: Boolean = true,
) {
    fun withPreset(preset: GraphicsPreset): GameSettings = copy(
        graphicsPreset = preset,
        renderScale = preset.renderScale,
        fogDensity = preset.fogDensity,
        ambientLife = preset.ambientLife,
        vfxQuality = preset.vfxQuality,
        farDrawDistance = preset.farDrawDistance,
        dynamicLightBoost = preset != GraphicsPreset.LOW,
    )
}

class GameSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): GameSettings {
        val preset = parseEnum(prefs.getString(KEY_PRESET, null), GraphicsPreset.HIGH)
        return GameSettings(
            graphicsPreset = preset,
            renderScale = prefs.getFloat(KEY_RENDER_SCALE, preset.renderScale).coerceIn(0.55f, 1.0f),
            fogDensity = parseEnum(prefs.getString(KEY_FOG, null), preset.fogDensity),
            ambientLife = parseEnum(prefs.getString(KEY_AMBIENT, null), preset.ambientLife),
            vfxQuality = parseEnum(prefs.getString(KEY_VFX, null), preset.vfxQuality),
            farDrawDistance = prefs.getFloat(KEY_DRAW_DIST, preset.farDrawDistance).coerceIn(36f, 100f),
            showFps = prefs.getBoolean(KEY_SHOW_FPS, false),
            dynamicLightBoost = prefs.getBoolean(KEY_DYN_LIGHT, preset != GraphicsPreset.LOW),
            masterMuted = prefs.getBoolean(KEY_MUTED, false),
            musicVolume = prefs.getFloat(KEY_MUSIC_VOL, 0.80f).coerceIn(0f, 1f),
            sfxVolume = prefs.getFloat(KEY_SFX_VOL, 0.88f).coerceIn(0f, 1f),
            cameraSensitivity = prefs.getFloat(KEY_CAM_SENS, 1.0f).coerceIn(0.45f, 2.0f),
            invertCameraX = prefs.getBoolean(KEY_INVERT_X, false),
            stickSize = parseEnum(prefs.getString(KEY_STICK_SIZE, null), StickSize.MEDIUM),
            hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
        )
    }

    fun save(settings: GameSettings) {
        prefs.edit()
            .putString(KEY_PRESET, settings.graphicsPreset.name)
            .putFloat(KEY_RENDER_SCALE, settings.renderScale.coerceIn(0.55f, 1.0f))
            .putString(KEY_FOG, settings.fogDensity.name)
            .putString(KEY_AMBIENT, settings.ambientLife.name)
            .putString(KEY_VFX, settings.vfxQuality.name)
            .putFloat(KEY_DRAW_DIST, settings.farDrawDistance.coerceIn(36f, 100f))
            .putBoolean(KEY_SHOW_FPS, settings.showFps)
            .putBoolean(KEY_DYN_LIGHT, settings.dynamicLightBoost)
            .putBoolean(KEY_MUTED, settings.masterMuted)
            .putFloat(KEY_MUSIC_VOL, settings.musicVolume.coerceIn(0f, 1f))
            .putFloat(KEY_SFX_VOL, settings.sfxVolume.coerceIn(0f, 1f))
            .putFloat(KEY_CAM_SENS, settings.cameraSensitivity.coerceIn(0.45f, 2.0f))
            .putBoolean(KEY_INVERT_X, settings.invertCameraX)
            .putString(KEY_STICK_SIZE, settings.stickSize.name)
            .putBoolean(KEY_HAPTIC, settings.hapticFeedback)
            .apply()
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }

    companion object {
        private const val PREFS_NAME = "lamina_negra_settings"
        private const val KEY_PRESET = "graphics_preset"
        private const val KEY_RENDER_SCALE = "render_scale"
        private const val KEY_FOG = "fog_density"
        private const val KEY_AMBIENT = "ambient_life"
        private const val KEY_VFX = "vfx_quality"
        private const val KEY_DRAW_DIST = "far_draw_distance"
        private const val KEY_SHOW_FPS = "show_fps"
        private const val KEY_DYN_LIGHT = "dynamic_light_boost"
        private const val KEY_MUTED = "master_muted"
        private const val KEY_MUSIC_VOL = "music_volume"
        private const val KEY_SFX_VOL = "sfx_volume"
        private const val KEY_CAM_SENS = "camera_sensitivity"
        private const val KEY_INVERT_X = "invert_camera_x"
        private const val KEY_STICK_SIZE = "stick_size"
        private const val KEY_HAPTIC = "haptic_feedback"
    }
}
