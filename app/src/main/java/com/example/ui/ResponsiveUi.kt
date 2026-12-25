package com.example.ui

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.world.StickSize
import com.example.ui.theme.Typography as BaseTypography

/**
 * Unified responsive viewport metrics derived from the ACTUAL container constraints
 * (never LocalConfiguration) so fullscreen phones, tablets, foldables, split-screen,
 * tiny freeform pop-up windows, and portrait mode all scale cleanly and proportionally.
 */
@Immutable
data class GameUiMetrics(
    val width: Dp = 800.dp,
    val height: Dp = 360.dp,
    val isPortrait: Boolean = false,
    val isSquareish: Boolean = false,
    val isCompactW: Boolean = false,
    val isUltraNarrowW: Boolean = false,
    val isShortH: Boolean = false,
    val isUltraShortH: Boolean = false,
    val isWindowed: Boolean = false,
    val isUltraCompact: Boolean = false,
    val isTablet: Boolean = false,
    /** Continuous proportional UI scale factor: ~0.46 on tiny pop-ups, ~1.0 on phones, up to 1.12 on tablets. */
    val uiScale: Float = 1f,
    /** Continuous proportional text scale factor: softer floor so labels remain crisp yet never huge in small windows. */
    val fontScale: Float = 1f,
    val padH: Dp = 14.dp,
    val padV: Dp = 10.dp,
    val gap: Dp = 8.dp,
    /** Visual button height scales smoothly in small windows while holding 48.dp on normal phones/tablets. */
    val buttonHeight: Dp = 48.dp,
    /** Visual icon button container size (48.dp fullscreen, proportionally smaller in tiny windows). */
    val iconButtonSize: Dp = 48.dp,
    val iconSize: Dp = 20.dp,
    val compassSize: Dp = 58.dp,
    val ipWheelScale: Float = 1f,
    val cmdRingScale: Float = 1f,
) {
    /** Computes a proportional virtual thumbstick outer radius that never overwhelms narrow/short windows. */
    fun stickOuterRadius(preference: StickSize): Dp {
        val prefRadiusDp = preference.dpValue / 2f
        val shortSide = minOf(width.value, height.value)
        // Base ratio: keep joystick comfortable on phones (~50-65dp radius) and compact in tiny windows (~15% of shortSide)
        val scaled = prefRadiusDp * uiScale.coerceIn(0.46f, 1.06f)
        val maxByShortSide = shortSide * if (isPortrait) 0.165f else 0.175f
        val maxByWidth = width.value * 0.21f
        val ceiling = minOf(maxByShortSide, maxByWidth, 68f).coerceAtLeast(24f)
        return scaled.coerceIn(24f, ceiling).dp
    }

    /** Scales a base Dp dimension cleanly with the current window's uiScale. */
    fun s(base: Dp, min: Dp = 1.dp, max: Dp = base * 1.12f): Dp {
        val safeMax = maxOf(min, max)
        return (base * uiScale).coerceIn(min, safeMax)
    }

    /** Scales a base Sp dimension cleanly with the current window's fontScale. */
    fun sp(base: Float, min: Float = 7f, max: Float = base * 1.08f): TextUnit {
        val safeMax = maxOf(min, max)
        return (base * fontScale).coerceIn(min, safeMax).sp
    }

    /** Scaled corner radius for cards and dialogs. */
    fun corner(base: Dp = 12.dp): Dp = (base * uiScale.coerceIn(0.62f, 1.08f)).coerceAtLeast(4.dp)

    companion object {
        fun fromConstraints(maxWidth: Dp, maxHeight: Dp): GameUiMetrics {
            val w = maxWidth.value.coerceAtLeast(180f)
            val h = maxHeight.value.coerceAtLeast(180f)
            val shortSide = minOf(w, h)
            val longSide = maxOf(w, h)
            val aspect = w / h

            val isPortrait = h > w * 1.04f
            val isSquareish = !isPortrait && aspect < 1.32f
            val isCompactW = w < 580f
            val isUltraNarrowW = w < 380f
            val isShortH = h < 420f
            val isUltraShortH = h < 310f
            val isTablet = shortSide >= 560f
            val isWindowed = shortSide < 340f || longSide < 520f
            val isUltraCompact = shortSide < 275f || longSide < 410f

            // Reference phone: 375dp short side, 700dp long side
            val shortRatio = shortSide / 375f
            val longRatio = longSide / 700f
            val rawScale = minOf(shortRatio, longRatio)
            val uiScale = rawScale.coerceIn(0.46f, 1.12f)
            // Text scales proportionally with a slightly gentler curve for legibility on medium windows,
            // while still shrinking decisively (~0.56-0.70x) in small floating windows so dialogs never balloon.
            val fontScale = (rawScale * 0.80f + 0.20f).coerceIn(0.56f, 1.08f)

            val padH = (14f * uiScale).coerceIn(6f, 20f).dp
            val padV = (10f * uiScale).coerceIn(4f, 16f).dp
            val gap = (8f * uiScale).coerceIn(4f, 12f).dp

            // Hold full 48dp minimum touch targets on normal phones/tablets; shrink proportionally in tiny windowed mode.
            val buttonHeight = if (uiScale >= 0.86f) 48.dp else (48f * uiScale.coerceAtLeast(0.62f)).coerceIn(30f, 48f).dp
            val iconButtonSize = if (uiScale >= 0.86f) 48.dp else (48f * uiScale.coerceAtLeast(0.62f)).coerceIn(30f, 48f).dp
            val iconSize = (20f * uiScale).coerceIn(13f, 24f).dp
            val compassSize = (58f * uiScale).coerceIn(32f, 68f).dp

            val ipWheelScale = when {
                isPortrait -> (w / 390f).coerceIn(0.54f, 0.94f)
                else -> minOf(w / 720f, h / 375f).coerceIn(0.48f, 1.02f)
            }
            val cmdRingScale = when {
                isPortrait -> (w / 410f).coerceIn(0.52f, 0.92f)
                else -> minOf(w / 740f, h / 380f).coerceIn(0.48f, 1.0f)
            }

            return GameUiMetrics(
                width = maxWidth,
                height = maxHeight,
                isPortrait = isPortrait,
                isSquareish = isSquareish,
                isCompactW = isCompactW,
                isUltraNarrowW = isUltraNarrowW,
                isShortH = isShortH,
                isUltraShortH = isUltraShortH,
                isWindowed = isWindowed,
                isUltraCompact = isUltraCompact,
                isTablet = isTablet,
                uiScale = uiScale,
                fontScale = fontScale,
                padH = padH,
                padV = padV,
                gap = gap,
                buttonHeight = buttonHeight,
                iconButtonSize = iconButtonSize,
                iconSize = iconSize,
                compassSize = compassSize,
                ipWheelScale = ipWheelScale,
                cmdRingScale = cmdRingScale,
            )
        }
    }
}

val LocalGameUiMetrics = staticCompositionLocalOf { GameUiMetrics() }

/**
 * Generates a Material 3 Typography scaled proportionally to the active window size.
 * Every MaterialTheme.typography.* reference inside the game inherits smooth resizing automatically!
 */
@Composable
fun rememberScaledTypography(metrics: GameUiMetrics): Typography {
    val fs = metrics.fontScale
    // Quantize slightly to avoid needless recomposition jitter during continuous window drags
    val q = (fs * 20f).toInt() / 20f
    return remember(q) {
        fun scaleStyle(
            style: androidx.compose.ui.text.TextStyle,
            minSp: Float,
            maxSp: Float,
            extraScale: Float = 1f,
        ) = style.copy(
            fontSize = (style.fontSize.value * q * extraScale).coerceIn(minSp, maxSp).sp,
            lineHeight = (style.lineHeight.value * q * extraScale).coerceIn(minSp * 1.15f, maxSp * 1.25f).sp,
            letterSpacing = (style.letterSpacing.value * q).sp,
        )

        BaseTypography.copy(
            displayLarge = scaleStyle(BaseTypography.displayLarge, 18f, 44f),
            displayMedium = scaleStyle(BaseTypography.displayMedium, 16f, 38f),
            displaySmall = scaleStyle(BaseTypography.displaySmall, 14f, 29f),
            headlineLarge = scaleStyle(BaseTypography.headlineLarge, 14f, 34f),
            headlineMedium = scaleStyle(BaseTypography.headlineMedium, 13f, 30f),
            headlineSmall = scaleStyle(BaseTypography.headlineSmall, 12f, 23f),
            titleLarge = scaleStyle(BaseTypography.titleLarge, 11.5f, 24f),
            titleMedium = scaleStyle(BaseTypography.titleMedium, 10f, 17f),
            titleSmall = scaleStyle(BaseTypography.titleSmall, 9.5f, 14.5f),
            bodyLarge = scaleStyle(BaseTypography.bodyLarge, 10f, 17f),
            bodyMedium = scaleStyle(BaseTypography.bodyMedium, 9.5f, 14.5f),
            bodySmall = scaleStyle(BaseTypography.bodySmall, 8.5f, 12.5f),
            labelLarge = scaleStyle(BaseTypography.labelLarge, 9f, 14.5f),
            labelMedium = scaleStyle(BaseTypography.labelMedium, 8f, 12.5f),
            labelSmall = scaleStyle(BaseTypography.labelSmall, 7f, 11f),
        )
    }
}
