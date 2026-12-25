package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.input.GamepadNavEvent
import com.example.game.world.SaveSlotSummary
import com.example.game.world.WorldZone
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AshMuted
import com.example.ui.theme.BarkSurface
import com.example.ui.theme.BloodBright
import com.example.ui.theme.IronDark
import com.example.ui.theme.MistOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.StealthEmerald
import com.example.ui.theme.StoneSurfaceHigh
import kotlinx.coroutines.flow.SharedFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SavePickerMode {
    SAVE,
    LOAD,
}

@Composable
fun SaveSlotsDialog(
    mode: SavePickerMode,
    slots: List<SaveSlotSummary>,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    showGamepadHints: Boolean = false,
    onSelectSlot: (Int) -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = if (mode == SavePickerMode.SAVE) Color(0xFF52F2FF) else AmberGold
    val title = if (mode == SavePickerMode.SAVE) "SALVAR PROGRESSO" else "CARREGAR PROGRESSO"
    val subtitle = if (mode == SavePickerMode.SAVE) {
        "Escolha em qual slot gravar sua jornada (sobrescreve o slot ocupado)"
    } else {
        "Escolha qual slot deseja carregar"
    }
    var focusedIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(gamepadEvents, slots, mode) {
        if (gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            when (ev) {
                GamepadNavEvent.UP -> focusedIndex = (focusedIndex + 2) % 3
                GamepadNavEvent.DOWN -> focusedIndex = (focusedIndex + 1) % 3
                GamepadNavEvent.CONFIRM -> {
                    val slotNum = focusedIndex + 1
                    val occupied = slots.firstOrNull { it.slot == slotNum }?.occupied == true
                    if (mode == SavePickerMode.SAVE || occupied) onSelectSlot(slotNum)
                }
                GamepadNavEvent.ALT_X -> {
                    val slotNum = focusedIndex + 1
                    val occupied = slots.firstOrNull { it.slot == slotNum }?.occupied == true
                    if (occupied) onDeleteSlot(slotNum)
                }
                GamepadNavEvent.BACK, GamepadNavEvent.START -> onDismiss()
                else -> Unit
            }
        }
    }

    val metrics = LocalGameUiMetrics.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.78f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = metrics.padH, vertical = metrics.padV),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = BarkSurface.copy(alpha = 0.97f),
            shape = RoundedCornerShape(metrics.corner(16.dp)),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(metrics.s(14.dp, min = 8.dp)),
                verticalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 6.dp)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 5.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(metrics.s(22.dp, min = 16.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (1.2f * metrics.uiScale).coerceIn(0.4f, 1.3f).sp,
                                ),
                                color = accent,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            if (!metrics.isUltraShortH) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AshMuted,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Surface(
                        color = StoneSurfaceHigh,
                        shape = RoundedCornerShape(metrics.corner(10.dp)),
                        border = BorderStroke(1.dp, MistOutline),
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(metrics.iconButtonSize).testTag("save_slots_close_button"),
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Fechar",
                                tint = ParchmentWhite,
                                modifier = Modifier.size(metrics.s(20.dp, min = 14.dp)),
                            )
                        }
                    }
                }

                // 3 crisp slot cards
                Column(verticalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 6.dp))) {
                    for (slotIndex in 1..3) {
                        val summary = slots.firstOrNull { it.slot == slotIndex }
                            ?: SaveSlotSummary(slot = slotIndex, occupied = false)
                        SaveSlotCard(
                            summary = summary,
                            mode = mode,
                            accent = accent,
                            focused = showGamepadHints && focusedIndex == (slotIndex - 1),
                            onClick = { onSelectSlot(slotIndex) },
                            onDelete = { onDeleteSlot(slotIndex) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveSlotCard(
    summary: SaveSlotSummary,
    mode: SavePickerMode,
    accent: Color,
    focused: Boolean = false,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val canClick = mode == SavePickerMode.SAVE || summary.occupied
    val zoneLabel = when (summary.zone) {
        WorldZone.BEACH -> "Praia do Penhasco"
        WorldZone.LABYRINTH -> "Floresta Labirinto"
        WorldZone.GROTTO -> "Gruta das Raízes"
        WorldZone.WORLD_MAP -> "Mapa Mundial (Costa)"
        WorldZone.HIGHLAND_WORLD_MAP -> "Planalto das Montanhas Altas"
        WorldZone.CAVERN -> "Caverna Úmida"
        WorldZone.VILLAGE -> "Vila de Cinzabruna"
        WorldZone.MOUNTAIN_CITY -> "Cidadela de Alta Pedra"
        WorldZone.INTERIOR -> "Interior"
        WorldZone.TEST_ROOM -> "Sala de Testes"
    }
    val dateText = if (summary.occupied && summary.savedAtMillis > 0L) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(summary.savedAtMillis))
    } else {
        ""
    }

    val metrics = LocalGameUiMetrics.current
    val stacked = metrics.isPortrait || metrics.width < 520.dp
    val actionLabel = if (mode == SavePickerMode.SAVE) {
        if (summary.occupied) "SOBRESCREVER" else "SALVAR"
    } else {
        if (summary.occupied) "CARREGAR" else ""
    }
    val shape = RoundedCornerShape(metrics.corner(12.dp))

    Surface(
        onClick = onClick,
        enabled = canClick,
        color = if (summary.occupied) IronDark.copy(alpha = 0.92f) else IronDark.copy(alpha = 0.52f),
        shape = shape,
        border = BorderStroke(
            width = if (focused) 2.2.dp else if (canClick) 1.2.dp else 1.dp,
            color = if (focused) Color.White else if (canClick) accent.copy(alpha = 0.7f) else MistOutline.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = metrics.s(64.dp, min = 44.dp))
            .gamepadFocusHighlight(focused, shape, accent)
            .testTag("save_slot_${summary.slot}_card"),
    ) {
        val slotBadge = @Composable {
            Surface(
                color = accent.copy(alpha = if (summary.occupied) 0.2f else 0.08f),
                shape = RoundedCornerShape(metrics.corner(8.dp)),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
            ) {
                Text(
                    text = "SLOT ${summary.slot}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (0.8f * metrics.uiScale).coerceIn(0.3f, 0.9f).sp,
                    ),
                    color = accent,
                    modifier = Modifier.padding(
                        horizontal = metrics.s(10.dp, min = 6.dp),
                        vertical = metrics.s(6.dp, min = 3.dp),
                    ),
                )
            }
        }
        val detailsBlock = @Composable { mod: Modifier ->
            if (summary.occupied) {
                Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Nível ${summary.level} • $zoneLabel",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ParchmentWhite,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    if (summary.dryadDefeated) {
                        Text(
                            text = "★ Dríade Derrotada",
                            style = MaterialTheme.typography.labelSmall,
                            color = StealthEmerald,
                        )
                    }
                    Text(
                        text = "PV ${summary.hp}/${summary.maxHp} • ${summary.coins} moedas" +
                            if (dateText.isNotEmpty()) " • $dateText" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGlow.copy(alpha = 0.9f),
                        maxLines = 2,
                    )
                }
            } else {
                Text(
                    text = if (mode == SavePickerMode.SAVE) "Slot vazio — toque para salvar aqui" else "Slot vazio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshMuted.copy(alpha = 0.72f),
                    modifier = mod,
                )
            }
        }
        val actionsBlock = @Composable {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(metrics.s(4.dp, min = 2.dp))) {
                if (summary.occupied) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(metrics.iconButtonSize).testTag("delete_slot_${summary.slot}_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Apagar slot ${summary.slot}",
                            tint = BloodBright.copy(alpha = 0.85f),
                            modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)),
                        )
                    }
                }
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (canClick) accent else Color.Transparent,
                    maxLines = 1,
                )
            }
        }

        if (stacked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.s(12.dp, min = 8.dp), vertical = metrics.s(8.dp, min = 5.dp)),
                verticalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    slotBadge()
                    actionsBlock()
                }
                detailsBlock(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.s(14.dp, min = 8.dp), vertical = metrics.s(10.dp, min = 6.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(12.dp, min = 6.dp)),
                    modifier = Modifier.weight(1f),
                ) {
                    slotBadge()
                    detailsBlock(Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.width(metrics.s(6.dp, min = 4.dp)))
                actionsBlock()
            }
        }
    }
}
