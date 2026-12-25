package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.input.GamepadNavEvent
import com.example.game.world.AmbientLifeLevel
import com.example.game.world.FogDensityLevel
import com.example.game.world.GameSettings
import com.example.game.world.GraphicsPreset
import com.example.game.world.StickSize
import com.example.game.world.VfxQuality
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AshMuted
import com.example.ui.theme.BarkSurface
import com.example.ui.theme.IronDark
import com.example.ui.theme.ManaSlateBlue
import com.example.ui.theme.MistOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.StealthEmerald
import com.example.ui.theme.StoneSurfaceHigh
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.roundToInt

private enum class OptionsTab(val label: String, val icon: ImageVector) {
    GRAPHICS("Gráficos", Icons.Default.Tune),
    AUDIO("Som", Icons.Default.GraphicEq),
    CONTROLS("Controle", Icons.Default.Gamepad),
}

@Composable
fun OptionsScreen(
    settings: GameSettings,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    showGamepadHints: Boolean = false,
    onUpdateSettings: (GameSettings) -> Unit,
    onSelectPreset: (GraphicsPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    var activeTab by remember { mutableStateOf(OptionsTab.GRAPHICS) }
    var focusedRow by remember { mutableIntStateOf(0) }
    val rowCount = when (activeTab) {
        OptionsTab.GRAPHICS -> 8
        OptionsTab.AUDIO -> 3
        OptionsTab.CONTROLS -> 4
    }

    LaunchedEffect(gamepadEvents, activeTab, settings) {
        if (gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            when (ev) {
                GamepadNavEvent.TAB_PREV -> {
                    val idx = (activeTab.ordinal + OptionsTab.entries.size - 1) % OptionsTab.entries.size
                    activeTab = OptionsTab.entries[idx]
                    focusedRow = 0
                }
                GamepadNavEvent.TAB_NEXT -> {
                    val idx = (activeTab.ordinal + 1) % OptionsTab.entries.size
                    activeTab = OptionsTab.entries[idx]
                    focusedRow = 0
                }
                GamepadNavEvent.UP -> focusedRow = (focusedRow + rowCount - 1) % rowCount
                GamepadNavEvent.DOWN -> focusedRow = (focusedRow + 1) % rowCount
                GamepadNavEvent.ALT_X -> onUpdateSettings(GameSettings())
                GamepadNavEvent.BACK, GamepadNavEvent.START -> onDismiss()
                GamepadNavEvent.LEFT, GamepadNavEvent.RIGHT -> {
                    val dir = if (ev == GamepadNavEvent.RIGHT) 1 else -1
                    when (activeTab) {
                        OptionsTab.GRAPHICS -> when (focusedRow) {
                            0 -> {
                                val list = GraphicsPreset.entries
                                val next = (list.indexOf(settings.graphicsPreset).coerceAtLeast(0) + dir + list.size) % list.size
                                onSelectPreset(list[next])
                            }
                            1 -> onUpdateSettings(settings.copy(renderScale = (settings.renderScale + dir * 0.05f).coerceIn(0.55f, 1.0f)))
                            2 -> onUpdateSettings(settings.copy(farDrawDistance = (settings.farDrawDistance + dir * 4f).coerceIn(36f, 100f)))
                            3 -> {
                                val list = FogDensityLevel.entries
                                val next = (list.indexOf(settings.fogDensity).coerceAtLeast(0) + dir + list.size) % list.size
                                onUpdateSettings(settings.copy(fogDensity = list[next]))
                            }
                            4 -> {
                                val list = AmbientLifeLevel.entries
                                val next = (list.indexOf(settings.ambientLife).coerceAtLeast(0) + dir + list.size) % list.size
                                onUpdateSettings(settings.copy(ambientLife = list[next]))
                            }
                            5 -> {
                                val list = VfxQuality.entries
                                val next = (list.indexOf(settings.vfxQuality).coerceAtLeast(0) + dir + list.size) % list.size
                                onUpdateSettings(settings.copy(vfxQuality = list[next]))
                            }
                            6 -> onUpdateSettings(settings.copy(dynamicLightBoost = !settings.dynamicLightBoost))
                            7 -> onUpdateSettings(settings.copy(showFps = !settings.showFps))
                        }
                        OptionsTab.AUDIO -> when (focusedRow) {
                            0 -> onUpdateSettings(settings.copy(masterMuted = !settings.masterMuted))
                            1 -> onUpdateSettings(settings.copy(musicVolume = (settings.musicVolume + dir * 0.05f).coerceIn(0f, 1.0f)))
                            2 -> onUpdateSettings(settings.copy(sfxVolume = (settings.sfxVolume + dir * 0.05f).coerceIn(0f, 1.0f)))
                        }
                        OptionsTab.CONTROLS -> when (focusedRow) {
                            0 -> onUpdateSettings(settings.copy(cameraSensitivity = (settings.cameraSensitivity + dir * 0.05f).coerceIn(0.45f, 2.0f)))
                            1 -> onUpdateSettings(settings.copy(invertCameraX = !settings.invertCameraX))
                            2 -> {
                                val list = StickSize.entries
                                val next = (list.indexOf(settings.stickSize).coerceAtLeast(0) + dir + list.size) % list.size
                                onUpdateSettings(settings.copy(stickSize = list[next]))
                            }
                            3 -> onUpdateSettings(settings.copy(hapticFeedback = !settings.hapticFeedback))
                        }
                    }
                }
                GamepadNavEvent.CONFIRM -> {
                    when (activeTab) {
                        OptionsTab.GRAPHICS -> when (focusedRow) {
                            6 -> onUpdateSettings(settings.copy(dynamicLightBoost = !settings.dynamicLightBoost))
                            7 -> onUpdateSettings(settings.copy(showFps = !settings.showFps))
                        }
                        OptionsTab.AUDIO -> if (focusedRow == 0) onUpdateSettings(settings.copy(masterMuted = !settings.masterMuted))
                        OptionsTab.CONTROLS -> when (focusedRow) {
                            1 -> onUpdateSettings(settings.copy(invertCameraX = !settings.invertCameraX))
                            3 -> onUpdateSettings(settings.copy(hapticFeedback = !settings.hapticFeedback))
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    val metrics = LocalGameUiMetrics.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xE0131C1A), ObsidianVoid.copy(alpha = 0.94f)),
                    radius = 1200f,
                ),
            )
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = metrics.padH, vertical = metrics.padV),
        contentAlignment = Alignment.Center,
    ) {
        val isCompactW = maxWidth < 480.dp
        val isUltraNarrowTabs = maxWidth < 430.dp || metrics.isUltraNarrowW
        val isShortH = maxHeight < 420.dp
        val panelPad = metrics.s(16.dp, min = 8.dp)
        val panelGap = metrics.s(12.dp, min = 6.dp)
        Surface(
            color = BarkSurface.copy(alpha = 0.97f),
            shape = RoundedCornerShape(metrics.corner(18.dp)),
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp)
                .fillMaxHeight(if (isShortH) 0.96f else 0.92f)
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(panelPad),
                verticalArrangement = Arrangement.spacedBy(panelGap),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OPÇÕES",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (2.0f * metrics.uiScale).coerceIn(0.6f, 2.2f).sp,
                            ),
                            color = AmberGold,
                            maxLines = 1,
                        )
                        if (!metrics.isUltraShortH) {
                            Text(
                                text = "Ajuste desempenho gráfico, áudio e controles ao seu dispositivo",
                                style = MaterialTheme.typography.labelSmall,
                                color = AshMuted,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp))) {
                        Surface(
                            onClick = { onUpdateSettings(GameSettings()) },
                            color = StoneSurfaceHigh,
                            shape = RoundedCornerShape(metrics.corner(10.dp)),
                            border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.6f)),
                            modifier = Modifier.heightIn(min = metrics.buttonHeight).testTag("options_reset_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (isCompactW) metrics.s(10.dp, min = 6.dp) else metrics.s(12.dp, min = 8.dp)),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = "Padrão", tint = AshMuted, modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)))
                                if (!isCompactW) {
                                    Text("Padrão", style = MaterialTheme.typography.labelMedium, color = ParchmentWhite, maxLines = 1)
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
                                modifier = Modifier.size(metrics.iconButtonSize).testTag("options_close_button"),
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Fechar opções",
                                    tint = ParchmentWhite,
                                    modifier = Modifier.size(metrics.s(20.dp, min = 14.dp)),
                                )
                            }
                        }
                    }
                }

                // Category Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.gap),
                ) {
                    OptionsTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Surface(
                            onClick = { activeTab = tab },
                            color = if (selected) AmberGold.copy(alpha = 0.22f) else IronDark.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(metrics.corner(12.dp)),
                            border = BorderStroke(
                                width = if (selected) 1.4.dp else 1.dp,
                                color = if (selected) AmberGold else MistOutline.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = metrics.buttonHeight)
                                .testTag("options_tab_${tab.name.lowercase()}"),
                        ) {
                            if (isUltraNarrowTabs) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = metrics.s(6.dp, min = 3.dp)),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                        tint = if (selected) AmberGlow else AshMuted,
                                        modifier = Modifier.size(metrics.s(16.dp, min = 12.dp)),
                                    )
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) AmberGlow else ParchmentWhite,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = metrics.s(10.dp, min = 6.dp), vertical = metrics.s(8.dp, min = 4.dp)),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                        tint = if (selected) AmberGlow else AshMuted,
                                        modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)),
                                    )
                                    Spacer(modifier = Modifier.width(metrics.s(6.dp, min = 3.dp)))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) AmberGlow else ParchmentWhite,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Tab Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(IronDark.copy(alpha = 0.56f), RoundedCornerShape(metrics.corner(14.dp)))
                        .padding(metrics.s(14.dp, min = 7.dp)),
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "options_tab_transition",
                    ) { tab ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(metrics.s(12.dp, min = 6.dp)),
                        ) {
                            when (tab) {
                                OptionsTab.GRAPHICS -> GraphicsOptionsContent(
                                    settings = settings,
                                    focusedRow = if (showGamepadHints) focusedRow else -1,
                                    onSelectPreset = onSelectPreset,
                                    onUpdate = onUpdateSettings,
                                )
                                OptionsTab.AUDIO -> AudioOptionsContent(
                                    settings = settings,
                                    focusedRow = if (showGamepadHints) focusedRow else -1,
                                    onUpdate = onUpdateSettings,
                                )
                                OptionsTab.CONTROLS -> ControlsOptionsContent(
                                    settings = settings,
                                    focusedRow = if (showGamepadHints) focusedRow else -1,
                                    onUpdate = onUpdateSettings,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphicsOptionsContent(
    settings: GameSettings,
    focusedRow: Int,
    onSelectPreset: (GraphicsPreset) -> Unit,
    onUpdate: (GameSettings) -> Unit,
) {
    val metrics = LocalGameUiMetrics.current
    SectionLabel("Perfil Gráfico")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .gamepadFocusHighlight(focusedRow == 0, RoundedCornerShape(metrics.corner(12.dp)), GamepadFocusCyan, scaleWhenFocused = 1.01f)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(metrics.gap),
    ) {
        GraphicsPreset.entries.forEach { preset ->
            val selected = settings.graphicsPreset == preset
            Surface(
                onClick = { onSelectPreset(preset) },
                color = if (selected) AmberGold.copy(alpha = 0.24f) else StoneSurfaceHigh.copy(alpha = 0.6f),
                shape = RoundedCornerShape(metrics.corner(12.dp)),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) AmberGold else MistOutline.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .widthIn(min = metrics.s(136.dp, min = 86.dp))
                    .heightIn(min = metrics.buttonHeight)
                    .testTag("preset_${preset.name.lowercase()}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = metrics.s(12.dp, min = 7.dp), vertical = metrics.s(8.dp, min = 4.dp)),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) AmberGlow else ParchmentWhite,
                        maxLines = 1,
                    )
                    Text(
                        text = "${(preset.renderScale * 100).roundToInt()}% • ${preset.farDrawDistance.roundToInt()}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) ParchmentWhite.copy(alpha = 0.85f) else AshMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
    Text(
        text = settings.graphicsPreset.description,
        style = MaterialTheme.typography.bodySmall,
        color = StealthEmerald.copy(alpha = 0.9f),
    )

    OptionSliderRow(
        title = "Escala de Resolução 3D",
        valueLabel = "${(settings.renderScale * 100).roundToInt()}%",
        value = settings.renderScale,
        range = 0.55f..1.0f,
        focused = focusedRow == 1,
        onValueChange = { onUpdate(settings.copy(renderScale = it)) },
    )

    OptionSliderRow(
        title = "Distância de Visão",
        valueLabel = "${settings.farDrawDistance.roundToInt()} m",
        value = settings.farDrawDistance,
        range = 36f..100f,
        focused = focusedRow == 2,
        onValueChange = { onUpdate(settings.copy(farDrawDistance = it)) },
    )

    SectionLabel("Neblina da Floresta")
    OptionChipRow(
        items = FogDensityLevel.entries,
        selected = settings.fogDensity,
        labelOf = { it.label },
        focused = focusedRow == 3,
        onSelect = { onUpdate(settings.copy(fogDensity = it)) },
    )

    SectionLabel("Vida Noturna (Coruja, Morcegos e Insetos)")
    OptionChipRow(
        items = AmbientLifeLevel.entries,
        selected = settings.ambientLife,
        labelOf = { it.label },
        focused = focusedRow == 4,
        onSelect = { onUpdate(settings.copy(ambientLife = it)) },
    )

    SectionLabel("Qualidade dos Efeitos (VFX)")
    OptionChipRow(
        items = VfxQuality.entries,
        selected = settings.vfxQuality,
        labelOf = { it.label },
        focused = focusedRow == 5,
        onSelect = { onUpdate(settings.copy(vfxQuality = it)) },
    )

    OptionSwitchRow(
        title = "Iluminação Dinâmica Realçada",
        subtitle = "Intensifica lanterna, runas e brilho de golpes",
        checked = settings.dynamicLightBoost,
        focused = focusedRow == 6,
        onCheckedChange = { onUpdate(settings.copy(dynamicLightBoost = it)) },
    )

    OptionSwitchRow(
        title = "Mostrar Contador de FPS",
        subtitle = "Exibe taxa de quadros discreta no topo da tela",
        checked = settings.showFps,
        focused = focusedRow == 7,
        onCheckedChange = { onUpdate(settings.copy(showFps = it)) },
    )
}

@Composable
private fun AudioOptionsContent(
    settings: GameSettings,
    focusedRow: Int,
    onUpdate: (GameSettings) -> Unit,
) {
    OptionSwitchRow(
        title = "Silenciar Todo o Áudio",
        subtitle = "Desliga música e efeitos sonoros instantaneamente",
        checked = settings.masterMuted,
        focused = focusedRow == 0,
        onCheckedChange = { onUpdate(settings.copy(masterMuted = it)) },
    )
    OptionSliderRow(
        title = "Volume da Música (BGM)",
        valueLabel = "${(settings.musicVolume * 100).roundToInt()}%",
        value = settings.musicVolume,
        range = 0f..1.0f,
        onValueChange = { onUpdate(settings.copy(musicVolume = it)) },
        accent = ManaSlateBlue,
        focused = focusedRow == 1,
    )
    OptionSliderRow(
        title = "Volume dos Efeitos (SFX)",
        valueLabel = "${(settings.sfxVolume * 100).roundToInt()}%",
        value = settings.sfxVolume,
        range = 0f..1.0f,
        onValueChange = { onUpdate(settings.copy(sfxVolume = it)) },
        accent = AmberGold,
        focused = focusedRow == 2,
    )
}

@Composable
private fun ControlsOptionsContent(
    settings: GameSettings,
    focusedRow: Int,
    onUpdate: (GameSettings) -> Unit,
) {
    OptionSliderRow(
        title = "Sensibilidade da Câmera",
        valueLabel = "${(settings.cameraSensitivity * 100).roundToInt()}%",
        value = settings.cameraSensitivity,
        range = 0.45f..2.0f,
        focused = focusedRow == 0,
        onValueChange = { onUpdate(settings.copy(cameraSensitivity = it)) },
    )
    OptionSwitchRow(
        title = "Inverter Câmera Horizontal (X)",
        subtitle = "Inverte o arrasto lateral para girar a câmera",
        checked = settings.invertCameraX,
        focused = focusedRow == 1,
        onCheckedChange = { onUpdate(settings.copy(invertCameraX = it)) },
    )
    SectionLabel("Tamanho do Analógico Virtual")
    OptionChipRow(
        items = StickSize.entries,
        selected = settings.stickSize,
        labelOf = { it.label },
        focused = focusedRow == 2,
        onSelect = { onUpdate(settings.copy(stickSize = it)) },
    )
    OptionSwitchRow(
        title = "Vibração / Feedback Tátil",
        subtitle = "Resposta leve nos comandos e impactos",
        checked = settings.hapticFeedback,
        focused = focusedRow == 3,
        onCheckedChange = { onUpdate(settings.copy(hapticFeedback = it)) },
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
        ),
        color = AmberGlow.copy(alpha = 0.9f),
    )
}

@Composable
private fun OptionSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accent: Color = AmberGold,
    focused: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .gamepadFocusHighlight(focused, RoundedCornerShape(10.dp), GamepadFocusCyan, scaleWhenFocused = 1.01f)
            .padding(horizontal = if (focused) 8.dp else 0.dp, vertical = if (focused) 4.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = ParchmentWhite)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = MistOutline.copy(alpha = 0.45f),
            ),
        )
    }
}

@Composable
private fun OptionSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    focused: Boolean = false,
) {
    val metrics = LocalGameUiMetrics.current
    Surface(
        onClick = { onCheckedChange(!checked) },
        color = StoneSurfaceHigh.copy(alpha = 0.45f),
        shape = RoundedCornerShape(metrics.corner(12.dp)),
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) GamepadFocusCyan else MistOutline.copy(alpha = 0.4f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = metrics.buttonHeight)
            .gamepadFocusHighlight(focused, RoundedCornerShape(metrics.corner(12.dp)), GamepadFocusCyan, scaleWhenFocused = 1.01f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = metrics.s(12.dp, min = 7.dp), vertical = metrics.s(8.dp, min = 4.dp)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(text = title, style = MaterialTheme.typography.bodyMedium, color = ParchmentWhite)
                Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = AshMuted)
            }
            Spacer(modifier = Modifier.width(metrics.s(12.dp, min = 6.dp)))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = IronDark,
                    checkedTrackColor = AmberGold,
                    uncheckedThumbColor = AshMuted,
                    uncheckedTrackColor = IronDark,
                ),
            )
        }
    }
}

@Composable
private fun <T> OptionChipRow(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    focused: Boolean = false,
) {
    val metrics = LocalGameUiMetrics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .gamepadFocusHighlight(focused, RoundedCornerShape(metrics.corner(12.dp)), GamepadFocusCyan, scaleWhenFocused = 1.01f)
            .padding(if (focused) 4.dp else 0.dp),
        horizontalArrangement = Arrangement.spacedBy(metrics.gap),
    ) {
        items.forEach { item ->
            val isSel = item == selected
            Surface(
                onClick = { onSelect(item) },
                color = if (isSel) AmberGold.copy(alpha = 0.24f) else StoneSurfaceHigh.copy(alpha = 0.55f),
                shape = RoundedCornerShape(metrics.corner(10.dp)),
                border = BorderStroke(
                    width = if (isSel) 1.4.dp else 1.dp,
                    color = if (isSel) AmberGold else MistOutline.copy(alpha = 0.42f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = metrics.buttonHeight),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = metrics.s(8.dp, min = 4.dp), vertical = metrics.s(6.dp, min = 3.dp)),
                ) {
                    Text(
                        text = labelOf(item),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSel) AmberGlow else ParchmentWhite,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
