package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.input.GamepadNavEvent
import com.example.game.world.HudSnapshot
import com.example.game.world.InputDeviceMode
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AshMuted
import com.example.ui.theme.BarkSurface
import com.example.ui.theme.IronDark
import com.example.ui.theme.MistOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.StealthEmerald
import com.example.ui.theme.StoneSurfaceHigh
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class TitleFlowStep {
    LOADING,
    PRESS_TO_PLAY,
    MAIN_MENU,
}

private data class MenuEmber(
    val xSeed: Float,
    val yOffset: Float,
    val speed: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val radius: Float,
    val color: Color,
)

private val ProceduralEmbers: List<MenuEmber> = List(32) { i ->
    val h1 = ((i * 73 + 19) % 97) / 97f
    val h2 = ((i * 41 + 11) % 89) / 89f
    val h3 = ((i * 29 + 7) % 67) / 67f
    val color = when (i % 5) {
        0, 1 -> Color(0xFFFFC95C) // Kael amber ember
        2 -> Color(0xFF42F59E)    // Rafah emerald mote
        3 -> Color(0xFFFF6E8A)    // Lina crimson spark
        else -> Color(0xFF7BE8FF) // Moonlit astral mote
    }
    MenuEmber(
        xSeed = h1,
        yOffset = h2,
        speed = 0.035f + h3 * 0.055f,
        swayAmp = 0.012f + h2 * 0.024f,
        swayFreq = 0.7f + h1 * 1.4f,
        radius = 1.6f + h3 * 2.6f,
        color = color,
    )
}

@Composable
fun TitleMenuFlow(
    hud: HudSnapshot,
    menuReady: Boolean,
    rendererProgress: Float = 1f,
    rendererReady: Boolean = true,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    navEnabled: Boolean = true,
    onMenuReady: () -> Unit,
    onStartStory: () -> Unit,
    onOpenSaves: () -> Unit,
    onOpenOptions: () -> Unit,
    onPlaySelect: () -> Unit = {},
) {
    var enteredMainMenu by remember { mutableStateOf(false) }

    val step = when {
        !menuReady -> TitleFlowStep.LOADING
        !enteredMainMenu -> TitleFlowStep.PRESS_TO_PLAY
        else -> TitleFlowStep.MAIN_MENU
    }

    val infinite = rememberInfiniteTransition(label = "title_procedural_clock")
    val timeSec by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 120f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 120_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "procedural_time",
    )

    val metrics = LocalGameUiMetrics.current
    val emblemShiftX by animateFloatAsState(
        targetValue = when {
            metrics.isPortrait -> 0.50f
            step == TitleFlowStep.MAIN_MENU -> 0.72f
            else -> 0.50f
        },
        animationSpec = spring(stiffness = 140f, dampingRatio = 0.85f),
        label = "emblem_shift_x",
    )

    val emblemShiftY by animateFloatAsState(
        targetValue = when {
            metrics.isPortrait && step == TitleFlowStep.MAIN_MENU -> 0.24f
            metrics.isPortrait -> 0.30f
            else -> 0.48f
        },
        animationSpec = spring(stiffness = 140f, dampingRatio = 0.85f),
        label = "emblem_shift_y",
    )

    val emblemScale by animateFloatAsState(
        targetValue = when {
            step == TitleFlowStep.LOADING -> 0.78f
            metrics.isPortrait && step == TitleFlowStep.MAIN_MENU -> 0.68f
            metrics.isPortrait -> 0.86f
            step == TitleFlowStep.MAIN_MENU -> 0.92f
            else -> 1.00f
        },
        animationSpec = spring(stiffness = 140f, dampingRatio = 0.85f),
        label = "emblem_scale",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Pure procedural low-poly backdrop across ALL title states (zero 3D forest scene!)
        ProceduralMenuBackdrop(
            timeSec = timeSec,
            emblemCenterXFrac = emblemShiftX,
            emblemCenterYFrac = emblemShiftY,
            emblemScale = emblemScale,
            showEmblem = step != TitleFlowStep.LOADING,
        )

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn(tween(420)) + scaleIn(tween(420), initialScale = 0.97f)) togetherWith
                    fadeOut(tween(320))
            },
            label = "title_flow_step",
        ) { current ->
            when (current) {
                TitleFlowStep.LOADING -> MenuLoadingScreen(
                    rendererProgress = rendererProgress,
                    rendererReady = rendererReady,
                    onFinished = onMenuReady,
                )
                TitleFlowStep.PRESS_TO_PLAY -> PressToPlayScreen(
                    hud = hud,
                    timeSec = timeSec,
                    gamepadEvents = gamepadEvents,
                    navEnabled = navEnabled,
                    onPressStart = { enteredMainMenu = true },
                )
                TitleFlowStep.MAIN_MENU -> MainMenuOverlay(
                    hud = hud,
                    gamepadEvents = gamepadEvents,
                    navEnabled = navEnabled,
                    onStartStory = onStartStory,
                    onOpenSaves = onOpenSaves,
                    onOpenOptions = onOpenOptions,
                    onPlaySelect = onPlaySelect,
                    onBack = {
                        onPlaySelect()
                        enteredMainMenu = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ProceduralMenuBackdrop(
    timeSec: Float,
    emblemCenterXFrac: Float,
    emblemCenterYFrac: Float = 0.48f,
    emblemScale: Float,
    showEmblem: Boolean,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Deep nocturnal twilight gradient (Obsidian -> Abyssal Teal -> Subtle Forged Horizon)
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFF04070B),
                    0.38f to Color(0xFF08141A),
                    0.72f to Color(0xFF0D2024),
                    0.90f to Color(0xFF1A150E),
                    1.00f to Color(0xFF050709),
                ),
            ),
        )

        // 2. Subtle atmospheric horizon glow behind the blade crest
        val cx = w * emblemCenterXFrac
        val cy = h * emblemCenterYFrac
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF3EF09A).copy(alpha = 0.08f),
                    Color(0xFFFFB84D).copy(alpha = 0.05f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = minOf(w, h) * 0.62f,
            ),
            radius = minOf(w, h) * 0.62f,
            center = Offset(cx, cy),
        )

        // 3. Soft crescent celestial halo (upper left/center sky)
        val moonX = w * 0.22f + sin(timeSec * 0.08f) * w * 0.015f
        val moonY = h * 0.20f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF9DF2FF).copy(alpha = 0.14f),
                    Color(0xFF52B8D8).copy(alpha = 0.04f),
                    Color.Transparent,
                ),
                center = Offset(moonX, moonY),
                radius = h * 0.28f,
            ),
            radius = h * 0.28f,
            center = Offset(moonX, moonY),
        )

        // 4. Subtle starfield / geometric sky dust
        for (i in 0 until 44) {
            val sx = ((i * 197 + 31) % 311) / 311f * w
            val sy = ((i * 113 + 17) % 199) / 199f * h * 0.66f
            val twinkle = 0.22f + 0.55f * (0.5f + 0.5f * sin(timeSec * (1.2f + (i % 5) * 0.45f) + i * 1.3f))
            drawCircle(
                color = Color(0xFFD8F6FF).copy(alpha = twinkle * 0.55f),
                radius = if (i % 7 == 0) 2.2f else 1.2f,
                center = Offset(sx, sy),
            )
        }

        // 5. Three parallax low-poly faceted obsidian mountain/crystal ridges (NO forest trees!)
        val driftFar = sin(timeSec * 0.09f) * w * 0.014f
        val driftMid = cos(timeSec * 0.13f) * w * 0.022f
        val driftNear = sin(timeSec * 0.17f + 0.9f) * w * 0.030f

        drawFacetedRidge(
            w = w, h = h, shiftX = driftFar,
            peaks = listOf(-0.08f to 0.72f, 0.12f to 0.48f, 0.28f to 0.61f, 0.47f to 0.40f, 0.64f to 0.58f, 0.84f to 0.44f, 1.08f to 0.68f),
            leftFacet = Color(0xFF10242B),
            rightFacet = Color(0xFF071116),
            crestColor = Color(0xFF4CA5B8).copy(alpha = 0.24f),
        )
        drawFacetedRidge(
            w = w, h = h, shiftX = driftMid,
            peaks = listOf(-0.06f to 0.80f, 0.16f to 0.60f, 0.34f to 0.74f, 0.54f to 0.55f, 0.75f to 0.70f, 0.94f to 0.56f, 1.08f to 0.80f),
            leftFacet = Color(0xFF0B1C20),
            rightFacet = Color(0xFF050B0E),
            crestColor = Color(0xFF3EF09A).copy(alpha = 0.16f),
        )
        drawFacetedRidge(
            w = w, h = h, shiftX = driftNear,
            peaks = listOf(-0.08f to 0.92f, 0.08f to 0.74f, 0.24f to 0.86f, 0.42f to 0.78f, 0.62f to 0.88f, 0.82f to 0.71f, 1.08f to 0.90f),
            leftFacet = Color(0xFF091316),
            rightFacet = Color(0xFF030507),
            crestColor = Color(0xFFFFC14D).copy(alpha = 0.18f),
        )

        // 6. Subtle drifting horizon mist band
        val mistY = h * (0.76f + sin(timeSec * 0.28f) * 0.02f)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0xFF1B3A3D).copy(alpha = 0.22f), Color.Transparent),
                startY = mistY - h * 0.14f,
                endY = mistY + h * 0.14f,
            ),
            topLeft = Offset(0f, mistY - h * 0.14f),
            size = Size(w, h * 0.28f),
        )

        // 7. Rotating Arcane Astrolabe & Faceted Dark Blade Crest ("Lâmina Negra")
        if (showEmblem) {
            drawProceduralBladeCrest(
                center = Offset(cx, cy),
                radius = minOf(w, h) * 0.34f * emblemScale,
                timeSec = timeSec,
            )
        }

        // 8. Rising tri-element embers (Amber / Emerald / Crimson / Astral)
        for (ember in ProceduralEmbers) {
            val yNorm = 1.06f - ((ember.yOffset + timeSec * ember.speed) % 1.16f)
            val xNorm = ember.xSeed + sin(timeSec * ember.swayFreq + ember.yOffset * 10f) * ember.swayAmp
            val lifeFade = sin(((1.06f - yNorm) / 1.16f).coerceIn(0f, 1f) * PI.toFloat())
            drawCircle(
                color = ember.color.copy(alpha = lifeFade * 0.72f),
                radius = ember.radius,
                center = Offset(xNorm * w, yNorm * h),
            )
            drawCircle(
                color = ember.color.copy(alpha = lifeFade * 0.20f),
                radius = ember.radius * 3.0f,
                center = Offset(xNorm * w, yNorm * h),
            )
        }

        // 9. Crisp edge vignette for readability
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color(0xFF020406).copy(alpha = 0.62f)),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = maxOf(w, h) * 0.74f,
            ),
        )
    }
}

private fun DrawScope.drawFacetedRidge(
    w: Float,
    h: Float,
    shiftX: Float,
    peaks: List<Pair<Float, Float>>,
    leftFacet: Color,
    rightFacet: Color,
    crestColor: Color,
) {
    val baseY = h + 16f
    for (i in 0 until peaks.size - 1) {
        val (x1f, y1f) = peaks[i]
        val (x2f, y2f) = peaks[i + 1]
        val x1 = x1f * w + shiftX
        val y1 = y1f * h
        val x2 = x2f * w + shiftX
        val y2 = y2f * h
        val midX = (x1 + x2) * 0.5f + (if (i % 2 == 0) -0.02f else 0.02f) * w
        val ridgeY = minOf(y1, y2)

        val leftPath = Path().apply {
            moveTo(x1, baseY)
            lineTo(x1, y1)
            lineTo(midX, ridgeY)
            lineTo(midX, baseY)
            close()
        }
        val rightPath = Path().apply {
            moveTo(midX, baseY)
            lineTo(midX, ridgeY)
            lineTo(x2, y2)
            lineTo(x2, baseY)
            close()
        }
        drawPath(leftPath, color = leftFacet)
        drawPath(rightPath, color = rightFacet)
        drawLine(crestColor, Offset(x1, y1), Offset(midX, ridgeY), strokeWidth = 1.6f)
        drawLine(crestColor.copy(alpha = crestColor.alpha * 0.45f), Offset(midX, ridgeY), Offset(x2, y2), strokeWidth = 1.1f)
    }
}

private fun DrawScope.drawProceduralBladeCrest(
    center: Offset,
    radius: Float,
    timeSec: Float,
) {
    val pulse = 0.5f + 0.5f * sin(timeSec * 2.2f)

    // Outer dashed rune ring
    rotate(degrees = timeSec * 7.5f, pivot = center) {
        drawCircle(
            color = Color(0xFFFFC14D).copy(alpha = 0.22f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.8f),
        )
        for (i in 0 until 24) {
            val ang = (i * 15.0) * (PI / 180.0)
            val innerR = if (i % 3 == 0) radius * 0.87f else radius * 0.93f
            drawLine(
                color = if (i % 6 == 0) AmberGlow.copy(alpha = 0.65f) else Color(0xFF7BE8FF).copy(alpha = 0.28f),
                start = Offset(center.x + cos(ang).toFloat() * innerR, center.y + sin(ang).toFloat() * innerR),
                end = Offset(center.x + cos(ang).toFloat() * radius, center.y + sin(ang).toFloat() * radius),
                strokeWidth = if (i % 6 == 0) 2.5f else 1.2f,
            )
        }
    }

    // Counter-rotating tri-element spirit arcs (Kael amber, Lina crimson, Rafah emerald)
    rotate(degrees = -timeSec * 12f, pivot = center) {
        val arcSize = Size(radius * 1.64f, radius * 1.64f)
        val arcTopLeft = Offset(center.x - arcSize.width / 2f, center.y - arcSize.height / 2f)
        drawArc(
            color = AmberGold.copy(alpha = 0.45f + pulse * 0.20f),
            startAngle = 20f, sweepAngle = 82f, useCenter = false,
            topLeft = arcTopLeft, size = arcSize,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round),
        )
        drawArc(
            color = Color(0xFFFF6E8A).copy(alpha = 0.40f + pulse * 0.20f),
            startAngle = 140f, sweepAngle = 82f, useCenter = false,
            topLeft = arcTopLeft, size = arcSize,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round),
        )
        drawArc(
            color = Color(0xFF3EF09A).copy(alpha = 0.42f + pulse * 0.20f),
            startAngle = 260f, sweepAngle = 82f, useCenter = false,
            topLeft = arcTopLeft, size = arcSize,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round),
        )
    }

    // Inner faceted diamond frame
    rotate(degrees = timeSec * 4.5f, pivot = center) {
        val d = radius * 0.62f
        val diamond = Path().apply {
            moveTo(center.x, center.y - d)
            lineTo(center.x + d, center.y)
            lineTo(center.x, center.y + d)
            lineTo(center.x - d, center.y)
            close()
        }
        drawPath(diamond, color = Color(0xFF0A1418).copy(alpha = 0.56f))
        drawPath(diamond, color = Color(0xFFFFC14D).copy(alpha = 0.36f), style = Stroke(width = 1.6f))
    }

    // Central faceted Dark Blade silhouette ("Lâmina Negra") angled slightly upward-right
    rotate(degrees = 26f + sin(timeSec * 0.8f) * 2.2f, pivot = center) {
        val bladeTop = center.y - radius * 0.88f
        val bladeBottom = center.y + radius * 0.30f
        val halfW = radius * 0.105f

        val leftBevel = Path().apply {
            moveTo(center.x, bladeTop)
            lineTo(center.x - halfW, bladeTop + radius * 0.22f)
            lineTo(center.x - halfW * 0.78f, bladeBottom)
            lineTo(center.x, bladeBottom)
            close()
        }
        val rightBevel = Path().apply {
            moveTo(center.x, bladeTop)
            lineTo(center.x + halfW, bladeTop + radius * 0.22f)
            lineTo(center.x + halfW * 0.78f, bladeBottom)
            lineTo(center.x, bladeBottom)
            close()
        }
        drawPath(leftBevel, color = Color(0xFF1F2A33))
        drawPath(rightBevel, color = Color(0xFF0A0F14))
        drawLine(
            color = Color(0xFFFFD87D).copy(alpha = 0.68f + pulse * 0.24f),
            start = Offset(center.x, bladeTop),
            end = Offset(center.x, bladeBottom),
            strokeWidth = 2.0f,
        )

        // Forged crossguard diamond
        val guardY = bladeBottom + radius * 0.02f
        val guardW = radius * 0.34f
        val guardPath = Path().apply {
            moveTo(center.x - guardW, guardY)
            lineTo(center.x, guardY - radius * 0.08f)
            lineTo(center.x + guardW, guardY)
            lineTo(center.x, guardY + radius * 0.08f)
            close()
        }
        drawPath(guardPath, color = AmberGold.copy(alpha = 0.88f))
        drawPath(guardPath, color = IronDark, style = Stroke(width = 1.8f))

        // Handle & emerald pommel jewel
        drawLine(
            color = Color(0xFF2E3842),
            start = Offset(center.x, guardY + radius * 0.06f),
            end = Offset(center.x, guardY + radius * 0.34f),
            strokeWidth = radius * 0.07f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = Color(0xFF3EF09A).copy(alpha = 0.85f),
            radius = radius * 0.055f,
            center = Offset(center.x, guardY + radius * 0.38f),
        )
    }
}

@Composable
private fun MenuLoadingScreen(
    rendererProgress: Float,
    rendererReady: Boolean,
    onFinished: () -> Unit,
) {
    var timedProgress by remember { mutableFloatStateOf(0f) }
    val progress = if (rendererReady) timedProgress else minOf(timedProgress, maxOf(rendererProgress, 0.08f))
    val smoothProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(220),
        label = "loading_progress",
    )
    val phaseText = when {
        !rendererReady && rendererProgress < 0.28f -> "Inicializando shaders e heróis 3D..."
        !rendererReady && rendererProgress < 0.60f -> "Construindo floresta, cavernas e monstros..."
        !rendererReady -> "Preparando praia, penhasco e fauna noturna..."
        progress < 0.84f -> "Sincronizando trilhas e efeitos sonoros..."
        else -> "Pronto para iniciar a jornada."
    }

    val spin = rememberInfiniteTransition(label = "crest_spin")
    val angle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "crest_angle",
    )

    LaunchedEffect(Unit) {
        val steps = listOf(0.18f to 160L, 0.42f to 180L, 0.68f to 180L, 0.90f to 160L)
        for ((p, waitMs) in steps) {
            timedProgress = p
            delay(waitMs)
        }
        timedProgress = 1.0f
    }

    LaunchedEffect(timedProgress, rendererReady) {
        if (timedProgress >= 1.0f && rendererReady) {
            delay(200L)
            onFinished()
        }
    }

    val metrics = LocalGameUiMetrics.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(metrics.s(16.dp, min = 8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(metrics.s(14.dp, min = 6.dp)),
        ) {
            val crestSize = metrics.s(56.dp, min = 30.dp)
            Box(
                modifier = Modifier
                    .size(crestSize)
                    .rotate(angle)
                    .background(AmberGold.copy(alpha = 0.14f), RoundedCornerShape(metrics.corner(14.dp))),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(crestSize * 0.5f)
                        .rotate(45f)
                        .background(AmberGold.copy(alpha = 0.88f), RoundedCornerShape(metrics.corner(4.dp))),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(metrics.s(4.dp, min = 2.dp)),
            ) {
                Text(
                    text = "LÂMINA NEGRA",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (4f * metrics.uiScale).coerceIn(1.2f, 4.2f).sp,
                    ),
                    color = AmberGold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                Text(
                    text = "ECOS DA FLORESTA",
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = (2.6f * metrics.uiScale).coerceIn(0.8f, 2.8f).sp,
                    ),
                    color = AshMuted,
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(metrics.s(8.dp, min = 4.dp)),
            ) {
                LinearProgressIndicator(
                    progress = { smoothProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.s(8.dp, min = 5.dp))
                        .clip(RoundedCornerShape(metrics.corner(6.dp))),
                    color = AmberGold,
                    trackColor = StoneSurfaceHigh,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = phaseText,
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentWhite.copy(alpha = 0.78f),
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${(smoothProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = AmberGlow,
                    )
                }
            }
        }
        AppVersionBadge(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .testTag("loading_version_footer"),
        )
    }
}

@Composable
private fun AppVersionBadge(modifier: Modifier = Modifier) {
    val metrics = LocalGameUiMetrics.current
    val rawName = com.example.BuildConfig.VERSION_NAME
    val code = com.example.BuildConfig.VERSION_CODE
    val label = if (rawName.contains("build", ignoreCase = true)) {
        "v$rawName"
    } else {
        "v$rawName (b$code)"
    }
    Surface(
        color = ObsidianVoid.copy(alpha = 0.66f),
        shape = RoundedCornerShape(metrics.corner(8.dp)),
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.28f)),
        modifier = modifier.padding(bottom = metrics.s(4.dp, min = 2.dp)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = ParchmentWhite.copy(alpha = 0.88f),
            modifier = Modifier.padding(
                horizontal = metrics.s(8.dp, min = 6.dp),
                vertical = metrics.s(3.dp, min = 2.dp),
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun PressToPlayScreen(
    hud: HudSnapshot,
    timeSec: Float,
    gamepadEvents: SharedFlow<GamepadNavEvent>?,
    navEnabled: Boolean,
    onPressStart: () -> Unit,
) {
    val showGamepad = hud.joystickConnected || hud.inputMode == InputDeviceMode.GAMEPAD || hud.inputMode == InputDeviceMode.KEYBOARD
    val pulseAlpha = 0.56f + 0.44f * (0.5f + 0.5f * sin(timeSec * 3.1f))

    LaunchedEffect(gamepadEvents, navEnabled) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            when (ev) {
                GamepadNavEvent.CONFIRM,
                GamepadNavEvent.START,
                GamepadNavEvent.OPEN_BAG,
                GamepadNavEvent.OPEN_EQUIP,
                -> onPressStart()
                else -> Unit
            }
        }
    }

    val metrics = LocalGameUiMetrics.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onPressStart,
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = metrics.padH, vertical = metrics.padV)
            .testTag("press_to_play_screen"),
    ) {
        // Centerpiece Title + Press Start prompt over the procedural astrolabe blade crest
        Column(
            modifier = Modifier
                .align(if (metrics.isPortrait) Alignment.BottomCenter else Alignment.Center)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = if (metrics.isPortrait) metrics.s(42.dp, min = 24.dp) else metrics.s(22.dp, min = 10.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(metrics.s(8.dp, min = 4.dp)),
        ) {
            Text(
                text = "RPG 3D • LOW-POLY",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = (3.2f * metrics.uiScale).coerceIn(1.0f, 3.4f).sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = StealthEmerald.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
            )
            Text(
                text = "LÂMINA NEGRA",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (3.6f * metrics.uiScale).coerceIn(1.0f, 3.8f).sp,
                ),
                color = ParchmentWhite,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.s(12.dp, min = 6.dp)),
                modifier = Modifier.padding(vertical = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(metrics.s(52.dp, min = 24.dp))
                        .height(1.dp)
                        .background(AmberGold.copy(alpha = 0.55f)),
                )
                Box(
                    modifier = Modifier
                        .size(metrics.s(8.dp, min = 5.dp))
                        .rotate(45f)
                        .background(AmberGold),
                )
                Box(
                    modifier = Modifier
                        .width(metrics.s(52.dp, min = 24.dp))
                        .height(1.dp)
                        .background(AmberGold.copy(alpha = 0.55f)),
                )
            }
            Text(
                text = "ECOS DA FLORESTA",
                style = MaterialTheme.typography.titleSmall.copy(
                    letterSpacing = (3.0f * metrics.uiScale).coerceIn(0.8f, 3.2f).sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = AmberGold,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(metrics.s(18.dp, min = 8.dp)))

            Surface(
                onClick = onPressStart,
                color = ObsidianVoid.copy(alpha = 0.68f),
                shape = RoundedCornerShape(metrics.corner(28.dp)),
                border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.35f + pulseAlpha * 0.60f)),
                modifier = Modifier
                    .heightIn(min = metrics.buttonHeight)
                    .alpha(0.76f + pulseAlpha * 0.24f)
                    .testTag("press_to_play_button"),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = metrics.s(22.dp, min = 12.dp),
                        vertical = metrics.s(12.dp, min = 7.dp),
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(8.dp, min = 4.dp)),
                ) {
                    Icon(
                        imageVector = if (showGamepad) Icons.Default.SportsEsports else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = AmberGlow,
                        modifier = Modifier.size(metrics.s(20.dp, min = 14.dp)),
                    )
                    Text(
                        text = if (showGamepad) "PRESSIONE A OU START PARA JOGAR" else "PRESSIONE PARA JOGAR",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (1.6f * metrics.uiScale).coerceIn(0.4f, 1.8f).sp,
                        ),
                        color = ParchmentWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }
        }

        // Version badge (initial title screen)
        AppVersionBadge(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .testTag("title_version_footer"),
        )

        // Minimal device indicator at bottom-right
        Row(
            modifier = Modifier.align(Alignment.BottomEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
        ) {
            Icon(
                imageVector = if (showGamepad) Icons.Default.SportsEsports else Icons.Default.TouchApp,
                contentDescription = null,
                tint = if (showGamepad) Color(0xFF52F2FF) else ParchmentWhite.copy(alpha = 0.56f),
                modifier = Modifier.size(metrics.s(14.dp, min = 10.dp)),
            )
            Text(
                text = if (showGamepad) "Controle Ativo" else "Toque • Controle USB",
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentWhite.copy(alpha = 0.56f),
            )
        }
    }
}

@Composable
private fun MainMenuOverlay(
    hud: HudSnapshot,
    gamepadEvents: SharedFlow<GamepadNavEvent>?,
    navEnabled: Boolean,
    onStartStory: () -> Unit,
    onOpenSaves: () -> Unit,
    onOpenOptions: () -> Unit,
    onPlaySelect: () -> Unit = {},
    onBack: () -> Unit,
) {
    var focusedIndex by remember { mutableIntStateOf(0) }
    val showGamepadFocus = hud.joystickConnected || hud.inputMode == InputDeviceMode.GAMEPAD || hud.inputMode == InputDeviceMode.KEYBOARD
    val itemCount = 4

    LaunchedEffect(gamepadEvents, navEnabled) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            when (ev) {
                GamepadNavEvent.UP -> {
                    focusedIndex = (focusedIndex + itemCount - 1) % itemCount
                    onPlaySelect()
                }
                GamepadNavEvent.DOWN -> {
                    focusedIndex = (focusedIndex + 1) % itemCount
                    onPlaySelect()
                }
                GamepadNavEvent.CONFIRM -> when (focusedIndex) {
                    0 -> onStartStory()
                    1 -> onOpenSaves()
                    2 -> onOpenOptions()
                    else -> onBack()
                }
                GamepadNavEvent.START -> onStartStory()
                GamepadNavEvent.BACK -> onBack()
                else -> Unit
            }
        }
    }

    val metrics = LocalGameUiMetrics.current
    val backdropBrush = if (metrics.isPortrait) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.34f to ObsidianVoid.copy(alpha = 0.35f),
                0.70f to ObsidianVoid.copy(alpha = 0.84f),
                1.0f to ObsidianVoid.copy(alpha = 0.92f),
            ),
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                ObsidianVoid.copy(alpha = 0.80f),
                ObsidianVoid.copy(alpha = 0.36f),
                Color.Transparent,
            ),
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val isCompactW = maxWidth < 520.dp
        val isShortH = maxHeight < 420.dp
        val menuAlign = when {
            metrics.isPortrait -> Alignment.BottomCenter
            isCompactW -> Alignment.Center
            else -> Alignment.CenterStart
        }
        Column(
            modifier = Modifier
                .align(menuAlign)
                .padding(
                    start = if (isCompactW || metrics.isPortrait) metrics.padH else metrics.s(32.dp, min = 14.dp),
                    end = if (isCompactW || metrics.isPortrait) metrics.padH else metrics.s(20.dp, min = 10.dp),
                    top = metrics.padV,
                    bottom = if (metrics.isPortrait) metrics.s(28.dp, min = 14.dp) else metrics.padV,
                )
                .widthIn(max = if (metrics.isPortrait) 440.dp else 368.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (isShortH) metrics.s(6.dp, min = 4.dp) else metrics.s(11.dp, min = 6.dp)),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(metrics.s(4.dp, min = 2.dp))) {
                Text(
                    text = "MENU PRINCIPAL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = (2.8f * metrics.uiScale).coerceIn(0.8f, 3.0f).sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = StealthEmerald,
                )
                Text(
                    text = "LÂMINA NEGRA",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (3.2f * metrics.uiScale).coerceIn(0.8f, 3.4f).sp,
                    ),
                    color = AmberGold,
                    maxLines = 2,
                )
                if (!metrics.isUltraShortH) {
                    Text(
                        text = "Desperte na praia sem memórias e desvende os segredos da Floresta Labirinto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentWhite.copy(alpha = 0.78f),
                        maxLines = 2,
                    )
                }
            }

            Spacer(modifier = Modifier.height(metrics.s(4.dp, min = 2.dp)))

            // 1. História (inicia com a abertura cinematográfica na praia + flashback!)
            MenuOptionCard(
                title = "HISTÓRIA",
                subtitle = "Nova jornada desde o despertar na praia",
                icon = Icons.Default.PlayArrow,
                accent = AmberGold,
                isPrimary = true,
                focused = showGamepadFocus && focusedIndex == 0,
                tag = "start_story_button",
                onClick = onStartStory,
            )

            // 2. Carregar / Gerenciar Saves
            MenuOptionCard(
                title = "CARREGAR / SAVES",
                subtitle = if (hud.hasSavedGame) "3 slots disponíveis • Gerenciar progresso" else "Nenhum save ainda • Gerenciar slots",
                icon = Icons.Default.Save,
                accent = Color(0xFF52F2FF),
                isPrimary = false,
                focused = showGamepadFocus && focusedIndex == 1,
                tag = "manage_saves_button",
                onClick = onOpenSaves,
            )

            // 3. Opções dedicadas
            MenuOptionCard(
                title = "OPÇÕES",
                subtitle = "Gráficos, Som e Controle",
                icon = Icons.Default.Settings,
                accent = AmberGlow,
                isPrimary = false,
                focused = showGamepadFocus && focusedIndex == 2,
                tag = "main_menu_options_button",
                onClick = onOpenOptions,
            )

            // 4. Voltar para tela inicial ("Pressione para Jogar")
            MenuOptionCard(
                title = "VOLTAR",
                subtitle = "Retornar à tela inicial",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                accent = ParchmentWhite.copy(alpha = 0.85f),
                isPrimary = false,
                focused = showGamepadFocus && focusedIndex == 3,
                tag = "main_menu_back_button",
                onClick = onBack,
            )
        }

        // Version badge (main menu)
        AppVersionBadge(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = metrics.padH)
                .testTag("title_version_footer"),
        )

        if (showGamepadFocus) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = metrics.padH, vertical = metrics.s(4.dp, min = 2.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = Color(0xFF52F2FF),
                    modifier = Modifier.size(metrics.s(14.dp, min = 10.dp)),
                )
                Text(
                    text = "Controle Ativo",
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentWhite.copy(alpha = 0.62f),
                )
            }
        }
    }
}

@Composable
private fun MenuOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    isPrimary: Boolean,
    focused: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val metrics = LocalGameUiMetrics.current
    val shape = RoundedCornerShape(metrics.corner(14.dp))
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.03f else 1.0f,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "menu_item_scale",
    )
    Surface(
        onClick = onClick,
        color = when {
            isPrimary -> AmberGold
            focused -> BarkSurface.copy(alpha = 0.96f)
            else -> ObsidianVoid.copy(alpha = 0.72f)
        },
        shape = shape,
        border = if (isPrimary) {
            if (focused) BorderStroke(2.dp, Color.White) else null
        } else {
            BorderStroke(
                width = if (focused) 1.8.dp else 1.dp,
                color = if (focused) accent else accent.copy(alpha = 0.42f),
            )
        },
        shadowElevation = if (isPrimary || focused) 8.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = metrics.buttonHeight)
            .scale(scale)
            .gamepadFocusHighlight(focused, shape, if (isPrimary) Color.White else GamepadFocusCyan)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = metrics.s(16.dp, min = 9.dp),
                    vertical = metrics.s(10.dp, min = 5.dp),
                ),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isPrimary) IronDark else accent,
                modifier = Modifier.size(metrics.s(22.dp, min = 15.dp)),
            )
            Spacer(modifier = Modifier.width(metrics.s(12.dp, min = 6.dp)))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (1.4f * metrics.uiScale).coerceIn(0.4f, 1.5f).sp,
                    ),
                    color = if (isPrimary) IronDark else accent,
                    maxLines = 1,
                )
                if (!metrics.isUltraShortH) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPrimary) IronDark.copy(alpha = 0.78f) else AshMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
