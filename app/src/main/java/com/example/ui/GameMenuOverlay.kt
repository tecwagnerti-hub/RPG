package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.input.GamepadNavEvent
import com.example.game.world.EquipSlot
import com.example.game.world.HudSnapshot
import com.example.game.world.InputDeviceMode
import com.example.game.world.PlayerStats
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AshMuted
import com.example.ui.theme.BarkSurface
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.IronDark
import com.example.ui.theme.ManaSlateBlue
import com.example.ui.theme.MistOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.StoneSurfaceHigh
import kotlinx.coroutines.flow.SharedFlow

private enum class MenuTab(val title: String, val icon: ImageVector) {
    SKILLS("Habilidades", Icons.Default.AutoAwesome),
    BAG("Mochila", Icons.Default.Backpack),
    EQUIP("Equip", Icons.Default.Checkroom),
}

@Composable
fun GameMenuOverlay(
    hud: HudSnapshot,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    navEnabled: Boolean = true,
    initialTab: MenuTabRequest? = null,
    onInitialTabConsumed: () -> Unit = {},
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onUseConsumable: (String) -> Unit,
    onUseSkill: (String) -> Unit,
    onEquipGear: (EquipSlot, String?) -> Unit,
    onOpenSaveSlots: () -> Unit = {},
    onOpenOptions: () -> Unit = {},
    onPlaySelect: () -> Unit = {},
) {
    var activeTab by remember { mutableStateOf(MenuTab.SKILLS) }
    var railFocused by remember { mutableStateOf(true) }
    var railFocusIndex by remember { mutableIntStateOf(0) } // 0..2 tabs, 3 save, 4 options, 5 restart, 6 resume
    val showGamepadFocus = hud.joystickConnected || hud.inputMode == InputDeviceMode.GAMEPAD || hud.inputMode == InputDeviceMode.KEYBOARD

    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            val target = when (initialTab) {
                MenuTabRequest.SKILLS -> MenuTab.SKILLS
                MenuTabRequest.BAG -> MenuTab.BAG
                MenuTabRequest.EQUIP -> MenuTab.EQUIP
            }
            activeTab = target
            railFocusIndex = target.ordinal
            railFocused = false
            onInitialTabConsumed()
        }
    }

    LaunchedEffect(gamepadEvents, navEnabled, railFocused, railFocusIndex) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            when (ev) {
                GamepadNavEvent.TAB_PREV -> {
                    val next = (activeTab.ordinal + MenuTab.entries.size - 1) % MenuTab.entries.size
                    activeTab = MenuTab.entries[next]
                    if (railFocused) railFocusIndex = next
                    onPlaySelect()
                }
                GamepadNavEvent.TAB_NEXT -> {
                    val next = (activeTab.ordinal + 1) % MenuTab.entries.size
                    activeTab = MenuTab.entries[next]
                    if (railFocused) railFocusIndex = next
                    onPlaySelect()
                }
                GamepadNavEvent.OPEN_BAG -> {
                    activeTab = MenuTab.BAG
                    railFocusIndex = MenuTab.BAG.ordinal
                    railFocused = false
                    onPlaySelect()
                }
                GamepadNavEvent.OPEN_EQUIP -> {
                    activeTab = MenuTab.EQUIP
                    railFocusIndex = MenuTab.EQUIP.ordinal
                    railFocused = false
                    onPlaySelect()
                }
                GamepadNavEvent.START -> onResume()
                GamepadNavEvent.BACK -> {
                    onPlaySelect()
                    if (!railFocused) railFocused = true else onResume()
                }
                GamepadNavEvent.UP -> if (railFocused) {
                    railFocusIndex = (railFocusIndex + 6) % 7
                    if (railFocusIndex in 0..2) activeTab = MenuTab.entries[railFocusIndex]
                    onPlaySelect()
                }
                GamepadNavEvent.DOWN -> if (railFocused) {
                    railFocusIndex = (railFocusIndex + 1) % 7
                    if (railFocusIndex in 0..2) activeTab = MenuTab.entries[railFocusIndex]
                    onPlaySelect()
                }
                GamepadNavEvent.RIGHT -> if (railFocused) {
                    if (railFocusIndex == 5) railFocusIndex = 6
                    else railFocused = false
                    onPlaySelect()
                }
                GamepadNavEvent.LEFT -> if (railFocused && railFocusIndex == 6) {
                    railFocusIndex = 5
                    onPlaySelect()
                }
                GamepadNavEvent.CONFIRM -> if (railFocused) {
                    when (railFocusIndex) {
                        0, 1, 2 -> {
                            activeTab = MenuTab.entries[railFocusIndex]
                            railFocused = false
                            onPlaySelect()
                        }
                        3 -> onOpenSaveSlots()
                        4 -> onOpenOptions()
                        5 -> onRestart()
                        6 -> onResume()
                    }
                }
                else -> Unit
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xD815201B), ObsidianVoid.copy(alpha = 0.94f)),
                    radius = 1200f,
                ),
            ),
    ) {
        // Decorative subtle gold arcane hairlines behind the menu
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawLine(AmberGold.copy(alpha = 0.08f), Offset(w * 0.22f, 0f), Offset(w * 0.14f, h), strokeWidth = 1.5.dp.toPx())
            drawLine(AmberGold.copy(alpha = 0.05f), Offset(w * 0.88f, 0f), Offset(w * 0.72f, h), strokeWidth = 1.dp.toPx())
            drawCircle(
                color = AmberGold.copy(alpha = 0.06f),
                radius = h * 0.62f,
                center = Offset(w * 0.84f, h * 0.18f),
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = ManaSlateBlue.copy(alpha = 0.05f),
                radius = h * 0.44f,
                center = Offset(w * 0.84f, h * 0.18f),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        val metrics = LocalGameUiMetrics.current
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val isNarrow = maxWidth < 620.dp || metrics.isPortrait
            val isShort = maxHeight < 420.dp
            val padH = if (isNarrow) metrics.padH else metrics.s(14.dp, min = 8.dp)
            val padV = if (isShort) metrics.s(6.dp, min = 4.dp) else metrics.padV

            val contentStage: @Composable (Modifier) -> Unit = { stageMod ->
                Surface(
                    color = Color(0xCC111615),
                    shape = RoundedCornerShape(metrics.corner(16.dp)),
                    border = BorderStroke(
                        width = if (showGamepadFocus && !railFocused) 1.6.dp else 1.dp,
                        color = if (showGamepadFocus && !railFocused) GamepadFocusCyan.copy(alpha = 0.72f) else AmberGold.copy(alpha = 0.34f),
                    ),
                    modifier = stageMod,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isNarrow || isShort) metrics.s(10.dp, min = 6.dp) else metrics.s(14.dp, min = 8.dp)),
                    ) {
                        val contentNav = navEnabled && !railFocused
                        when (activeTab) {
                            MenuTab.SKILLS -> SkillsStageContent(
                                stats = hud.stats,
                                gamepadEvents = gamepadEvents,
                                contentFocused = showGamepadFocus && !railFocused,
                                navEnabled = contentNav,
                                onExitToRail = { railFocused = true },
                                onUseSkill = onUseSkill,
                            )
                            MenuTab.BAG -> BagStageContent(
                                stats = hud.stats,
                                gamepadEvents = gamepadEvents,
                                contentFocused = showGamepadFocus && !railFocused,
                                navEnabled = contentNav,
                                onExitToRail = { railFocused = true },
                                onUseConsumable = onUseConsumable,
                            )
                            MenuTab.EQUIP -> EquipStageContent(
                                stats = hud.stats,
                                gamepadEvents = gamepadEvents,
                                contentFocused = showGamepadFocus && !railFocused,
                                navEnabled = contentNav,
                                onExitToRail = { railFocused = true },
                                onEquipGear = onEquipGear,
                            )
                        }
                    }
                }
            }

            if (isNarrow) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = padH, vertical = padV),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactMenuTopBar(
                        stats = hud.stats,
                        activeTab = activeTab,
                        onSelectTab = {
                            if (activeTab != it) onPlaySelect()
                            activeTab = it
                            railFocusIndex = it.ordinal
                        },
                        onOpenSaveSlots = onOpenSaveSlots,
                        onOpenOptions = onOpenOptions,
                        onRestart = onRestart,
                        onResume = onResume,
                    )
                    contentStage(Modifier.weight(1f).fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = padH, vertical = padV),
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(12.dp, min = 8.dp)),
                ) {
                    // Left Vertical JRPG Navigation Rail + Hero Status Crest
                    MenuSideRail(
                        stats = hud.stats,
                        activeTab = activeTab,
                        focusedIndex = if (showGamepadFocus && railFocused) railFocusIndex else -1,
                        onSelectTab = {
                            if (activeTab != it) onPlaySelect()
                            activeTab = it
                            railFocusIndex = it.ordinal
                        },
                        onRestart = onRestart,
                        onResume = onResume,
                        onOpenSaveSlots = onOpenSaveSlots,
                        onOpenOptions = onOpenOptions,
                        modifier = Modifier
                            .width(metrics.s(184.dp, min = 136.dp))
                            .fillMaxHeight(),
                    )
                    contentStage(Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun CompactMenuTopBar(
    stats: PlayerStats,
    activeTab: MenuTab,
    onSelectTab: (MenuTab) -> Unit,
    onOpenSaveSlots: () -> Unit,
    onOpenOptions: () -> Unit,
    onRestart: () -> Unit,
    onResume: () -> Unit,
) {
    val metrics = LocalGameUiMetrics.current
    val btnSz = metrics.iconButtonSize
    val icSz = metrics.s(18.dp, min = 13.dp)
    val twoRowHeader = metrics.width < 420.dp

    val heroInfoBlock: @Composable (Modifier) -> Unit = { mod ->
        Row(
            modifier = mod,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp)),
        ) {
            BerserkerCrest(modifier = Modifier.size(metrics.s(28.dp, min = 20.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "KAEL · Nv.${stats.level}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = AmberGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "PV ${stats.hp}/${stats.maxHp} · MP ${stats.mp}/${stats.maxMp}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentWhite.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    val actionButtonsBlock: @Composable () -> Unit = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onOpenSaveSlots,
                shape = RoundedCornerShape(metrics.corner(8.dp)),
                color = Color(0xFF16343A).copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Color(0xFF52F2FF).copy(alpha = 0.7f)),
                modifier = Modifier.size(btnSz).testTag("menu_save_slots_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Save, contentDescription = "Salvar / Slots", tint = Color(0xFF52F2FF), modifier = Modifier.size(icSz))
                }
            }
            Surface(
                onClick = onOpenOptions,
                shape = RoundedCornerShape(metrics.corner(8.dp)),
                color = StoneSurfaceHigh.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.55f)),
                modifier = Modifier.size(btnSz).testTag("menu_options_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Settings, contentDescription = "Opções", tint = AmberGlow, modifier = Modifier.size(icSz))
                }
            }
            Surface(
                onClick = onRestart,
                shape = RoundedCornerShape(metrics.corner(8.dp)),
                color = BarkSurface.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.5f)),
                modifier = Modifier.size(btnSz).testTag("pause_restart_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reiniciar", tint = AshMuted, modifier = Modifier.size(icSz))
                }
            }
            Surface(
                onClick = onResume,
                shape = RoundedCornerShape(metrics.corner(8.dp)),
                color = AmberGold,
                modifier = Modifier.size(btnSz).testTag("pause_resume_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = IronDark, modifier = Modifier.size(icSz))
                }
            }
        }
    }

    Surface(
        color = Color(0xD80E1211),
        shape = RoundedCornerShape(metrics.corner(14.dp)),
        border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = metrics.s(8.dp, min = 5.dp), vertical = metrics.s(6.dp, min = 4.dp)),
            verticalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp)),
        ) {
            if (twoRowHeader) {
                heroInfoBlock(Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    actionButtonsBlock()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp)),
                ) {
                    heroInfoBlock(Modifier.weight(1f))
                    actionButtonsBlock()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
            ) {
                MenuTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Surface(
                        onClick = { onSelectTab(tab) },
                        shape = RoundedCornerShape(metrics.corner(9.dp)),
                        color = if (selected) AmberGold.copy(alpha = 0.22f) else Color.Transparent,
                        border = BorderStroke(
                            width = if (selected) 1.2.dp else 1.dp,
                            color = if (selected) AmberGold else MistOutline.copy(alpha = 0.28f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = metrics.buttonHeight)
                            .testTag("menu_tab_${tab.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = metrics.s(6.dp, min = 3.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = if (selected) AmberGlow else AshMuted,
                                modifier = Modifier.size(metrics.s(15.dp, min = 11.dp)),
                            )
                            Spacer(modifier = Modifier.width(metrics.s(4.dp, min = 2.dp)))
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) AmberGlow else ParchmentWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuSideRail(
    stats: PlayerStats,
    activeTab: MenuTab,
    focusedIndex: Int,
    onSelectTab: (MenuTab) -> Unit,
    onRestart: () -> Unit,
    onResume: () -> Unit,
    onOpenSaveSlots: () -> Unit,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalGameUiMetrics.current
    Surface(
        color = Color(0xD80E1211),
        shape = RoundedCornerShape(metrics.corner(16.dp)),
        border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.55f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.s(12.dp, min = 7.dp), vertical = metrics.s(12.dp, min = 7.dp)),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(metrics.s(8.dp, min = 5.dp))) {
                // Hero Crest + Level
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 5.dp)),
                ) {
                    BerserkerCrest(modifier = Modifier.size(metrics.s(40.dp, min = 26.dp)))
                    Column {
                        Text(
                            text = "KAEL",
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = (1.2f * metrics.uiScale).sp),
                            color = AmberGlow,
                        )
                        Text(
                            text = "Nível ${stats.level}",
                            style = MaterialTheme.typography.titleSmall,
                            color = ParchmentWhite,
                        )
                    }
                }

                // Hero Status Bars (shown only in Battle and Menu!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(metrics.corner(10.dp)))
                        .background(BarkSurface.copy(alpha = 0.55f))
                        .padding(horizontal = metrics.s(10.dp, min = 6.dp), vertical = metrics.s(8.dp, min = 5.dp)),
                    verticalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
                ) {
                    RailStatBar("PV", stats.hp, stats.maxHp, EmberCrimson)
                    RailStatBar("SP", stats.fury, stats.maxFury, AmberGold)
                    RailStatBar("MP", stats.mp, stats.maxMp, ManaSlateBlue)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("ATQ ${stats.atk}", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                        Text("DEF ${stats.def}", style = MaterialTheme.typography.labelSmall, color = ParchmentWhite)
                    }
                    if (!metrics.isShortH) {
                        Text(
                            text = "Sem memória do passado nem do que o lançou do penhasco. Uma energia obscura dorme em seu interior.",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = metrics.sp(8.8f, min = 7.0f),
                                lineHeight = metrics.sp(11.5f, min = 9.0f),
                            ),
                            color = ParchmentWhite.copy(alpha = 0.62f),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                // Navigation Tabs
                Column(verticalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp))) {
                    MenuTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val shape = RoundedCornerShape(metrics.corner(10.dp))
                        Surface(
                            onClick = { onSelectTab(tab) },
                            shape = shape,
                            color = if (selected) AmberGold.copy(alpha = 0.22f) else Color.Transparent,
                            border = BorderStroke(
                                width = if (selected) 1.2.dp else 1.dp,
                                color = if (selected) AmberGold else MistOutline.copy(alpha = 0.28f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(metrics.buttonHeight)
                                .gamepadFocusHighlight(focusedIndex == tab.ordinal, shape, GamepadFocusCyan, scaleWhenFocused = 1.02f)
                                .testTag("menu_tab_${tab.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = metrics.s(12.dp, min = 6.dp)),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 5.dp)),
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (selected) AmberGlow else AshMuted,
                                    modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)),
                                )
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) AmberGlow else ParchmentWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Footer Actions
            Column(verticalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp))) {
                val actionShape = RoundedCornerShape(metrics.corner(10.dp))
                Surface(
                    onClick = onOpenSaveSlots,
                    shape = actionShape,
                    color = Color(0xFF16343A).copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, Color(0xFF52F2FF).copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.buttonHeight)
                        .gamepadFocusHighlight(focusedIndex == 3, actionShape, GamepadFocusCyan, scaleWhenFocused = 1.02f)
                        .testTag("menu_save_slots_button"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = Color(0xFF52F2FF), modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)))
                        Spacer(modifier = Modifier.width(metrics.s(6.dp, min = 3.dp)))
                        Text("Salvar / Slots", style = MaterialTheme.typography.labelLarge, color = Color(0xFF52F2FF), fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Surface(
                    onClick = onOpenOptions,
                    shape = actionShape,
                    color = StoneSurfaceHigh.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.buttonHeight)
                        .gamepadFocusHighlight(focusedIndex == 4, actionShape, GamepadFocusCyan, scaleWhenFocused = 1.02f)
                        .testTag("menu_options_button"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)))
                        Spacer(modifier = Modifier.width(metrics.s(6.dp, min = 3.dp)))
                        Text("Opções", style = MaterialTheme.typography.labelLarge, color = ParchmentWhite, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp)),
                ) {
                    Surface(
                        onClick = onRestart,
                        shape = actionShape,
                        color = BarkSurface.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(metrics.iconButtonSize)
                            .gamepadFocusHighlight(focusedIndex == 5, actionShape, GamepadFocusCyan, scaleWhenFocused = 1.04f)
                            .testTag("pause_restart_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reiniciar", tint = AshMuted, modifier = Modifier.size(metrics.s(20.dp, min = 14.dp)))
                        }
                    }
                    Surface(
                        onClick = onResume,
                        shape = actionShape,
                        color = AmberGold,
                        modifier = Modifier
                            .weight(1f)
                            .height(metrics.buttonHeight)
                            .gamepadFocusHighlight(focusedIndex == 6, actionShape, Color.White, scaleWhenFocused = 1.03f)
                            .testTag("pause_resume_button"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = IronDark, modifier = Modifier.size(metrics.s(16.dp, min = 12.dp)))
                            Spacer(modifier = Modifier.width(metrics.s(4.dp, min = 2.dp)))
                            Text("Voltar", style = MaterialTheme.typography.labelLarge, color = IronDark, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RailStatBar(label: String, value: Int, maxValue: Int, fill: Color) {
    val frac = (value.toFloat() / maxValue.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = fill, fontWeight = FontWeight.Bold)
            Text("$value/$maxValue", style = MaterialTheme.typography.labelSmall, color = ParchmentWhite)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(StoneSurfaceHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(fill),
            )
        }
    }
}

@Composable
private fun BerserkerCrest(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.46f
        drawCircle(color = AmberGold.copy(alpha = 0.16f), radius = r, center = c)
        drawCircle(color = AmberGold, radius = r, center = c, style = Stroke(width = 1.6.dp.toPx()))
        // Stylized greatsword silhouette
        val blade = Path().apply {
            moveTo(c.x, c.y - r * 0.72f)
            lineTo(c.x + r * 0.16f, c.y - r * 0.25f)
            lineTo(c.x + r * 0.12f, c.y + r * 0.22f)
            lineTo(c.x + r * 0.36f, c.y + r * 0.22f)
            lineTo(c.x + r * 0.36f, c.y + r * 0.34f)
            lineTo(c.x + r * 0.08f, c.y + r * 0.34f)
            lineTo(c.x + r * 0.08f, c.y + r * 0.66f)
            lineTo(c.x - r * 0.08f, c.y + r * 0.66f)
            lineTo(c.x - r * 0.08f, c.y + r * 0.34f)
            lineTo(c.x - r * 0.36f, c.y + r * 0.34f)
            lineTo(c.x - r * 0.36f, c.y + r * 0.22f)
            lineTo(c.x - r * 0.12f, c.y + r * 0.22f)
            lineTo(c.x - r * 0.16f, c.y - r * 0.25f)
            close()
        }
        drawPath(blade, color = ParchmentWhite)
    }
}
