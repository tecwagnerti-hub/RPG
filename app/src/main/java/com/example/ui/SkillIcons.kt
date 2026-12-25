package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.world.ElementType
import com.example.game.world.WeaponKind
import com.example.ui.theme.AmberGold

/**
 * Custom low-poly-inspired vector icons for weapons and the 4 core elements
 * so SP weapon requirements and MP elemental affinities read instantly at a glance.
 */
@Composable
fun WeaponRequirementIcon(
    weapon: WeaponKind,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = AmberGold,
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = weapon.displayName },
    ) {
        val w = this.size.width
        val h = this.size.height
        // Diagonal Berserker greatsword blade
        val blade = Path().apply {
            moveTo(w * 0.88f, h * 0.08f)
            lineTo(w * 0.90f, h * 0.24f)
            lineTo(w * 0.36f, h * 0.72f)
            lineTo(w * 0.26f, h * 0.62f)
            lineTo(w * 0.74f, h * 0.10f)
            close()
        }
        drawPath(blade, color = tint)
        // Bright fuller edge line
        drawLine(
            color = Color.White.copy(alpha = 0.7f),
            start = Offset(w * 0.36f, h * 0.62f),
            end = Offset(w * 0.82f, h * 0.16f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round,
        )
        // Crossguard
        drawLine(
            color = tint,
            start = Offset(w * 0.16f, h * 0.48f),
            end = Offset(w * 0.50f, h * 0.82f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round,
        )
        // Hilt & pommel
        drawLine(
            color = tint.copy(alpha = 0.9f),
            start = Offset(w * 0.32f, h * 0.68f),
            end = Offset(w * 0.14f, h * 0.86f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = tint, radius = w * 0.07f, center = Offset(w * 0.12f, h * 0.88f))
    }
}

@Composable
fun ElementSymbolIcon(
    element: ElementType,
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
    tint: Color = Color(element.colorHex),
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = element.displayName },
    ) {
        val w = this.size.width
        val h = this.size.height
        when (element) {
            ElementType.WATER -> {
                val drop = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    cubicTo(w * 0.82f, h * 0.48f, w * 0.88f, h * 0.76f, w * 0.50f, h * 0.92f)
                    cubicTo(w * 0.12f, h * 0.76f, w * 0.18f, h * 0.48f, w * 0.50f, h * 0.08f)
                    close()
                }
                drawPath(drop, color = tint)
                drawLine(
                    color = Color.White.copy(alpha = 0.75f),
                    start = Offset(w * 0.38f, h * 0.62f),
                    end = Offset(w * 0.44f, h * 0.76f),
                    strokeWidth = w * 0.08f,
                    cap = StrokeCap.Round,
                )
            }
            ElementType.FIRE -> {
                val outer = Path().apply {
                    moveTo(w * 0.50f, h * 0.06f)
                    cubicTo(w * 0.78f, h * 0.32f, w * 0.92f, h * 0.58f, w * 0.74f, h * 0.82f)
                    cubicTo(w * 0.62f, h * 0.94f, w * 0.38f, h * 0.94f, w * 0.24f, h * 0.80f)
                    cubicTo(w * 0.08f, h * 0.58f, w * 0.22f, h * 0.36f, w * 0.36f, h * 0.26f)
                    cubicTo(w * 0.36f, h * 0.40f, w * 0.44f, h * 0.40f, w * 0.50f, h * 0.06f)
                    close()
                }
                drawPath(outer, color = tint)
                val core = Path().apply {
                    moveTo(w * 0.52f, h * 0.44f)
                    cubicTo(w * 0.66f, h * 0.60f, w * 0.66f, h * 0.80f, w * 0.50f, h * 0.86f)
                    cubicTo(w * 0.36f, h * 0.80f, w * 0.36f, h * 0.60f, w * 0.52f, h * 0.44f)
                    close()
                }
                drawPath(core, color = Color(0xFFFFE599))
            }
            ElementType.EARTH -> {
                val peak = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.88f, h * 0.72f)
                    lineTo(w * 0.64f, h * 0.90f)
                    lineTo(w * 0.32f, h * 0.90f)
                    lineTo(w * 0.12f, h * 0.72f)
                    close()
                }
                drawPath(peak, color = tint)
                val ridge = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.62f, h * 0.58f)
                    lineTo(w * 0.44f, h * 0.90f)
                    lineTo(w * 0.32f, h * 0.90f)
                    lineTo(w * 0.12f, h * 0.72f)
                    close()
                }
                drawPath(ridge, color = Color.Black.copy(alpha = 0.24f))
                drawPath(peak, color = Color(0xFFE5C8A8).copy(alpha = 0.65f), style = Stroke(width = w * 0.06f, join = StrokeJoin.Round))
            }
            ElementType.WIND -> {
                val gust1 = Path().apply {
                    moveTo(w * 0.10f, h * 0.38f)
                    lineTo(w * 0.66f, h * 0.38f)
                    cubicTo(w * 0.88f, h * 0.38f, w * 0.88f, h * 0.14f, w * 0.66f, h * 0.14f)
                }
                val gust2 = Path().apply {
                    moveTo(w * 0.16f, h * 0.62f)
                    lineTo(w * 0.76f, h * 0.62f)
                    cubicTo(w * 0.92f, h * 0.62f, w * 0.92f, h * 0.86f, w * 0.70f, h * 0.86f)
                }
                val gust3 = Path().apply {
                    moveTo(w * 0.08f, h * 0.50f)
                    lineTo(w * 0.52f, h * 0.50f)
                }
                val st = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(gust1, color = tint, style = st)
                drawPath(gust2, color = tint.copy(alpha = 0.85f), style = st)
                drawPath(gust3, color = Color.White.copy(alpha = 0.75f), style = st)
            }
        }
    }
}
