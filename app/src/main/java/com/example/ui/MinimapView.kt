package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.IronDark
import com.example.ui.theme.MistOutline
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Silent dark-fantasy objective compass:
 * NO labels, NO text, NO map — only a sleek dial and needle pointing strictly toward the objective!
 */
@Composable
fun ObjectiveCompass(
    angleRad: Float,
    modifier: Modifier = Modifier,
    sizeDp: androidx.compose.ui.unit.Dp = LocalGameUiMetrics.current.compassSize,
) {
    val metrics = LocalGameUiMetrics.current
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(IronDark.copy(alpha = 0.78f))
            .border((1.5f * metrics.uiScale.coerceIn(0.65f, 1.1f)).dp, AmberGold.copy(alpha = 0.58f), CircleShape)
            .padding((5f * metrics.uiScale.coerceIn(0.55f, 1.0f)).dp)
            .semantics { contentDescription = "Bússola" },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.46f

            // Outer subtle engraved ring
            drawCircle(
                color = MistOutline.copy(alpha = 0.42f),
                radius = r,
                center = c,
                style = Stroke(width = 1.dp.toPx()),
            )
            // Inner hairline ring
            drawCircle(
                color = AmberGold.copy(alpha = 0.16f),
                radius = r * 0.62f,
                center = c,
                style = Stroke(width = 0.8.dp.toPx()),
            )

            // 8 minimal dial ticks (zero letters or labels!)
            for (i in 0 until 8) {
                val a = (i * PI / 4.0).toFloat()
                val major = (i % 2 == 0)
                val inner = r * if (major) 0.76f else 0.85f
                val outer = r * 0.96f
                drawLine(
                    color = if (major) AmberGold.copy(alpha = 0.55f) else MistOutline.copy(alpha = 0.36f),
                    start = Offset(c.x + sin(a) * inner, c.y - cos(a) * inner),
                    end = Offset(c.x + sin(a) * outer, c.y - cos(a) * outer),
                    strokeWidth = if (major) 1.6.dp.toPx() else 1.dp.toPx(),
                )
            }

            // Rotating glowing pointer needle ONLY
            val deg = Math.toDegrees(angleRad.toDouble()).toFloat()
            rotate(degrees = deg, pivot = c) {
                val tipLen = r * 0.78f
                val tailLen = r * 0.42f
                val halfW = r * 0.21f

                // Forward glowing amber half of the needle
                val forwardNeedle = Path().apply {
                    moveTo(c.x, c.y - tipLen)
                    lineTo(c.x - halfW, c.y)
                    lineTo(c.x + halfW, c.y)
                    close()
                }
                drawPath(forwardNeedle, color = AmberGlow)

                // Darkened counterweight tail
                val backNeedle = Path().apply {
                    moveTo(c.x, c.y + tailLen)
                    lineTo(c.x - halfW * 0.76f, c.y)
                    lineTo(c.x + halfW * 0.76f, c.y)
                    close()
                }
                drawPath(backNeedle, color = Color(0xFF4A4E59))
            }

            // Center brass pivot pin
            drawCircle(color = IronDark, radius = 3.8.dp.toPx(), center = c)
            drawCircle(color = AmberGold, radius = 2.1.dp.toPx(), center = c)
        }
    }
}
