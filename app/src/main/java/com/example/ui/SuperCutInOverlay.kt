package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.world.SuperCutInState
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Marvel vs Capcom-inspired freeze-frame Super Flash Cut-In overlay.
 * Slices diagonally across the screen while combat is frozen, showcasing the generated
 * anime Berserker artwork, animated speedlines, and the special technique banner!
 */
@Composable
fun SuperCutInOverlay(
    cutIn: SuperCutInState,
    modifier: Modifier = Modifier,
) {
    val p = cutIn.progress.coerceIn(0f, 1f)
    val accent = Color(cutIn.accentColorHex)
    val secondary = Color(cutIn.secondaryColorHex)

    // Snappy slide-in (0..0.16), razor-sharp hold (0.16..0.78), explosive slash-out (0.78..1.0)
    val enterT = (p / 0.16f).coerceIn(0f, 1f)
    val exitT = ((p - 0.78f) / 0.22f).coerceIn(0f, 1f)
    val easeOut = 1f - (1f - enterT) * (1f - enterT) * (1f - enterT)
    val easeIn = exitT * exitT
    val metrics = LocalGameUiMetrics.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val widthPx = with(density) { metrics.width.toPx() }.coerceAtLeast(240f)
    val bannerHeight = (metrics.height * if (cutIn.isUltimate) {
        if (metrics.isPortrait) 0.28f else 0.56f
    } else {
        if (metrics.isPortrait) 0.24f else 0.48f
    }).coerceIn(88.dp, if (cutIn.isUltimate) 280.dp else 230.dp)
    val bandSlidePx = ((1f - easeOut) * -widthPx * 1.15f) + (easeIn * widthPx * 1.25f)
    val bandAlpha = ((enterT * 1.4f).coerceAtMost(1f)) * (1f - easeIn)
    val flashAlpha = if (p < 0.14f) (1f - p / 0.14f) * 0.78f else 0f
    val artScale = 1.04f + p * 0.08f + (if (cutIn.isUltimate) sin(p * 18f) * 0.008f else 0f)
    val tiltDeg = if (metrics.isPortrait) -7.0f else -5.5f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (0.68f * bandAlpha).coerceIn(0f, 0.78f)))
            .testTag("super_cutin_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle radial glow behind the diagonal band
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.42f * bandAlpha),
                        secondary.copy(alpha = 0.16f * bandAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.48f, size.height * 0.50f),
                    radius = size.maxDimension * 0.58f,
                ),
            )
        }

        // Dramatic tilted MvC super banner cutting diagonally across the screen
        Box(
            modifier = Modifier
                .fillMaxWidth(if (metrics.isPortrait) 1.28f else 1.18f)
                .height(bannerHeight)
                .graphicsLayer {
                    translationX = bandSlidePx
                    rotationZ = tiltDeg
                    alpha = bandAlpha
                }
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A0D18),
                            accent.copy(alpha = 0.52f),
                            Color(0xFF0D1120),
                        ),
                    ),
                )
                .border(
                    width = if (cutIn.isUltimate) 4.dp else 3.dp,
                    brush = Brush.horizontalGradient(listOf(secondary, Color.White, accent, secondary)),
                    shape = RoundedCornerShape(0.dp),
                )
                .clip(RoundedCornerShape(0.dp)),
        ) {
            // Original dark-fantasy JRPG super illustrations (Rafah / Lina / Berserker blade / Arcane Magic)
            val artRes = when {
                cutIn.isRafah -> R.drawable.img_rafah_super_cutin_1798073288025
                cutIn.isLina -> R.drawable.img_lina_fantasy_cutin_1798073308319
                cutIn.isMagic -> R.drawable.img_hero_magic_cutin_1797975102353
                else -> R.drawable.img_hero_super_cutin_1797900978392
            }
            Image(
                painter = painterResource(id = artRes),
                contentDescription = cutIn.skillName,
                contentScale = ContentScale.Crop,
                alignment = when {
                    cutIn.isLina -> BiasAlignment(0.15f, -0.18f)
                    cutIn.isRafah -> BiasAlignment(0.20f, -0.10f)
                    else -> Alignment.Center
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = when {
                            cutIn.isLina -> artScale * 1.04f
                            cutIn.isRafah -> artScale * 1.04f
                            else -> artScale
                        }
                        scaleX = s
                        scaleY = s
                    }
                    .alpha(0.96f),
            )

            // High-energy anime speedlines & vignette inside the banner
            Canvas(modifier = Modifier.fillMaxSize()) {
                val speedOffset = p * size.width * 0.55f
                for (i in 0 until 18) {
                    val y = (i / 18f) * size.height
                    val startX = ((i * 173f + speedOffset * (1f + (i % 3) * 0.3f)) % (size.width + 260f)) - 130f
                    val len = 90f + (i % 4) * 58f
                    val col = if (i % 3 == 0) secondary else if (i % 2 == 0) Color.White else accent
                    drawLine(
                        color = col.copy(alpha = if (i % 3 == 0) 0.55f else 0.34f),
                        start = Offset(startX, y),
                        end = Offset(startX + len, y - 6f),
                        strokeWidth = if (i % 4 == 0) 4.5f else 2.2f,
                        cap = StrokeCap.Round,
                    )
                }
                // Extra arcane rune burst & crackling energy arcs for ultimate MP spells!
                if (cutIn.isMagic) {
                    val pulse = 0.55f + 0.45f * sin(p * 26f)
                    for (b in 0 until 6) {
                        val bx = size.width * (0.12f + b * 0.16f)
                        val by = size.height * (0.18f + (b % 3) * 0.28f)
                        val r = (14f + (b % 2) * 10f) * pulse
                        drawLine(
                            color = secondary.copy(alpha = 0.72f * bandAlpha),
                            start = Offset(bx - r, by),
                            end = Offset(bx + r, by),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.78f * bandAlpha),
                            start = Offset(bx, by - r * 1.15f),
                            end = Offset(bx, by + r * 1.15f),
                            strokeWidth = 2.6f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
                // Dark bottom-left readability gradient for typography
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.72f),
                        0.48f to Color.Black.copy(alpha = 0.14f),
                        1f to Color.Black.copy(alpha = 0.38f),
                    ),
                )
            }

            // Sharp fiery / cyan edge accent strips
            val stripH = (6f * metrics.uiScale).coerceIn(2.5f, 7f).dp
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(stripH)
                    .background(Brush.horizontalGradient(listOf(accent, Color.White, secondary))),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(stripH)
                    .background(Brush.horizontalGradient(listOf(secondary, Color.White, accent))),
            )

            // Dramatic tilted skill title & subtitle anchored cleanly on left
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(
                        start = metrics.s(52.dp, min = 18.dp, max = 64.dp),
                        end = metrics.s(24.dp, min = 10.dp, max = 32.dp),
                    )
                    .offset { IntOffset(((1f - easeOut) * -widthPx * 0.08f).roundToInt(), 0) },
                verticalArrangement = Arrangement.spacedBy(metrics.s(4.dp, min = 2.dp)),
            ) {
                if (cutIn.subtitle.isNotBlank()) {
                    Surface(
                        color = accent.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(metrics.corner(4.dp)),
                    ) {
                        Text(
                            text = cutIn.subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = (1.6f * metrics.fontScale).sp,
                            ),
                            color = Color.Black,
                            maxLines = 1,
                            modifier = Modifier.padding(
                                horizontal = metrics.s(8.dp, min = 4.dp),
                                vertical = metrics.s(2.dp, min = 1.dp),
                            ),
                        )
                    }
                }
                Text(
                    text = cutIn.skillName.uppercase(),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = metrics.sp(if (cutIn.isUltimate) 34f else 28f, min = 14f, max = 38f),
                        letterSpacing = (1.4f * metrics.fontScale).sp,
                        shadow = Shadow(
                            color = Color.Black,
                            offset = Offset(4f * metrics.uiScale, 5f * metrics.uiScale),
                            blurRadius = 10f * metrics.uiScale,
                        ),
                    ),
                    color = Color.White,
                    maxLines = 2,
                )
            }
        }

        // Crisp anime super-flash burst at moment of activation
        if (flashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = flashAlpha), accent.copy(alpha = flashAlpha * 0.5f)),
                        ),
                    ),
            )
        }
    }
}
