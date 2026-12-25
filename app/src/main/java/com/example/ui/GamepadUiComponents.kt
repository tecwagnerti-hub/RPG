package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.IronDark
import com.example.ui.theme.ParchmentWhite

val GamepadFocusCyan = Color(0xFF52F2FF)

@Composable
fun Modifier.gamepadFocusHighlight(
    focused: Boolean,
    shape: Shape = RoundedCornerShape(12.dp),
    color: Color = GamepadFocusCyan,
    scaleWhenFocused: Float = 1.025f,
): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (focused) scaleWhenFocused else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "gamepad_focus_scale",
    )
    return if (focused) {
        this
            .scale(scale)
            .border(width = 2.4.dp, color = color, shape = shape)
    } else {
        this
    }
}

@Composable
fun GamepadGlyphChip(
    button: String,
    label: String,
    accent: Color = AmberGlow,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalGameUiMetrics.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
    ) {
        Box(
            modifier = Modifier
                .background(accent.copy(alpha = 0.22f), RoundedCornerShape(metrics.corner(5.dp)))
                .border(1.dp, accent.copy(alpha = 0.9f), RoundedCornerShape(metrics.corner(5.dp)))
                .padding(horizontal = metrics.s(6.dp, min = 3.dp), vertical = metrics.s(2.dp, min = 1.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = button,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = metrics.sp(9.5f, min = 6.5f),
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                ),
                color = accent,
            )
        }
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = metrics.sp(10f, min = 7f),
                    fontWeight = FontWeight.Medium,
                ),
                color = ParchmentWhite.copy(alpha = 0.88f),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun GamepadHintBar(
    hints: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    accent: Color = GamepadFocusCyan,
) {
    val metrics = LocalGameUiMetrics.current
    Surface(
        color = IronDark.copy(alpha = 0.84f),
        shape = RoundedCornerShape(metrics.corner(20.dp)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = metrics.s(10.dp, min = 5.dp),
                vertical = metrics.s(5.dp, min = 2.dp),
            ),
            horizontalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 5.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            hints.forEach { (btn, lbl) ->
                GamepadGlyphChip(button = btn, label = lbl, accent = accent)
            }
        }
    }
}
