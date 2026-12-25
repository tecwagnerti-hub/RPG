package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.world.DebugStage
import com.example.game.world.DebugTeleport
import com.example.game.world.GamePhase
import com.example.game.world.HudSnapshot
import com.example.game.world.PartyActor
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

private val DebugCyan = Color(0xFF52F2FF)

@Composable
fun SecretDebugFab(
    phase: GamePhase,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inBattle = phase == GamePhase.BATTLE_INTRO || phase == GamePhase.BATTLE
    val metrics = LocalGameUiMetrics.current
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val compact = maxWidth < 560.dp || metrics.isPortrait
        val startPad = when {
            inBattle -> 0.dp
            compact -> metrics.padH
            else -> metrics.s(96.dp, min = 56.dp)
        }
        val endPad = when {
            !inBattle -> 0.dp
            compact -> metrics.padH
            else -> metrics.s(172.dp, min = 104.dp)
        }
        val topPad = if (compact) metrics.buttonHeight + metrics.padV + metrics.s(8.dp, min = 4.dp) else metrics.padV
        Surface(
            onClick = onClick,
            color = IronDark.copy(alpha = 0.88f),
            shape = RoundedCornerShape(metrics.corner(10.dp)),
            border = BorderStroke(1.5.dp, DebugCyan.copy(alpha = 0.85f)),
            modifier = Modifier
                .align(if (inBattle) Alignment.TopEnd else Alignment.TopStart)
                .padding(start = startPad, end = endPad, top = topPad)
                .heightIn(min = metrics.buttonHeight)
                .testTag("secret_debug_button")
                .semantics { contentDescription = "Abrir menu de debug" },
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = metrics.s(12.dp, min = 7.dp),
                    vertical = metrics.s(8.dp, min = 4.dp),
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = null,
                    tint = DebugCyan,
                    modifier = Modifier.size(metrics.s(16.dp, min = 12.dp)),
                )
                Text(
                    text = "DBG",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (1f * metrics.uiScale).coerceIn(0.3f, 1.1f).sp,
                    ),
                    color = DebugCyan,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebugMenuOverlay(
    hud: HudSnapshot,
    onSelectStage: (DebugStage) -> Unit,
    onTeleport: (DebugTeleport) -> Unit,
    onKillAllMonsters: () -> Unit,
    onRespawnMonsters: () -> Unit,
    onWinBattle: () -> Unit,
    onGrantAllDrops: () -> Unit,
    onMaxLevelSkills: () -> Unit,
    onLevelUp10: () -> Unit,
    onMonsterLevelUp10: () -> Unit,
    onResetMonsterLevel: () -> Unit,
    onToggleInfiniteMpSp: () -> Unit,
    onRestoreAll: () -> Unit,
    onOpenDoor: () -> Unit,
    onSelectFieldLeader: (PartyActor) -> Unit,
    onHideDebug: () -> Unit,
    onClose: () -> Unit,
) {
    val inBattle = hud.phase == GamePhase.BATTLE_INTRO || hud.phase == GamePhase.BATTLE
    val metrics = LocalGameUiMetrics.current
    val compactHeader = metrics.isPortrait || metrics.width < 520.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.72f))
            .clickable(onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = metrics.padH, vertical = metrics.padV),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = BarkSurface.copy(alpha = 0.97f),
            shape = RoundedCornerShape(metrics.corner(14.dp)),
            border = BorderStroke(1.5.dp, DebugCyan.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .clickable(enabled = false) { },
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = metrics.s(18.dp, min = 9.dp), vertical = metrics.s(14.dp, min = 8.dp))
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(metrics.s(12.dp, min = 6.dp)),
            ) {
                // Header
                val titleBlock = @Composable { mod: Modifier ->
                    Row(
                        modifier = mod,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(8.dp, min = 5.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = DebugCyan,
                            modifier = Modifier.size(metrics.s(20.dp, min = 15.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PAINEL DEBUG",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (1.4f * metrics.uiScale).coerceIn(0.4f, 1.5f).sp,
                                ),
                                color = DebugCyan,
                                maxLines = 1,
                            )
                            Text(
                                text = "Fase: ${hud.phase.name} • Zona: ${hud.worldZone.name} • Monstros: ${hud.monstersAlive}/${hud.monstersTotal} (Nv.${hud.debugMonsterLevel}/99) • Herói Nv.${hud.stats.level}/99",
                                style = MaterialTheme.typography.labelSmall,
                                color = AshMuted,
                                maxLines = 2,
                            )
                        }
                    }
                }
                val headerButtons = @Composable {
                    Row(horizontalArrangement = Arrangement.spacedBy(metrics.gap), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = onHideDebug,
                            shape = RoundedCornerShape(metrics.corner(8.dp)),
                            border = BorderStroke(1.dp, MistOutline),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = metrics.s(12.dp, min = 8.dp),
                                vertical = metrics.s(6.dp, min = 3.dp),
                            ),
                            modifier = Modifier
                                .heightIn(min = metrics.buttonHeight)
                                .testTag("debug_hide_button"),
                        ) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = AshMuted, modifier = Modifier.size(metrics.s(16.dp, min = 12.dp)))
                            Spacer(modifier = Modifier.width(metrics.s(6.dp, min = 3.dp)))
                            Text("Ocultar", color = AshMuted, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        Surface(
                            color = StoneSurfaceHigh,
                            shape = RoundedCornerShape(metrics.corner(10.dp)),
                            border = BorderStroke(1.dp, MistOutline),
                        ) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.size(metrics.iconButtonSize).testTag("debug_close_button"),
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Fechar debug",
                                    tint = ParchmentWhite,
                                    modifier = Modifier.size(metrics.s(20.dp, min = 14.dp)),
                                )
                            }
                        }
                    }
                }

                if (compactHeader) {
                    Column(verticalArrangement = Arrangement.spacedBy(metrics.gap)) {
                        titleBlock(Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            headerButtons()
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        titleBlock(Modifier.weight(1f))
                        headerButtons()
                    }
                }

                // Section 1: Select Stage
                DebugSectionHeader("Selecionar Estágio (Select Stage)", Icons.Default.AutoAwesome, AmberGlow)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DebugStage.entries.forEach { stage ->
                        val accent = when (stage) {
                            DebugStage.BOSS_DRYAD -> BloodBright
                            DebugStage.NORMAL_BATTLE -> AmberGold
                            DebugStage.GROTTO -> Color(0xFFC084FC)
                            DebugStage.VICTORY -> StealthEmerald
                            DebugStage.DEFEAT -> BloodBright
                            else -> ParchmentWhite
                        }
                        DebugActionChip(
                            label = stage.label,
                            accent = accent,
                            tag = "debug_stage_${stage.name.lowercase()}",
                            onClick = {
                                onSelectStage(stage)
                                onClose()
                            },
                        )
                    }
                }

                // Section 1B: Switch Protagonist (even before unlocked in story)
                DebugSectionHeader("Trocar Protagonista (Todos Jogáveis)", Icons.Default.Person, StealthEmerald)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val heroes = listOf(
                        Triple(PartyActor.HERO, "Kael (Espada)", AmberGold),
                        Triple(PartyActor.LINA, "Lina (Tesoura)", Color(0xFFFF6E8A)),
                        Triple(PartyActor.RAFAH, "Rafah (Lobisomem)", Color(0xFF3EF09A)),
                    )
                    heroes.forEach { (actor, label, accent) ->
                        val active = hud.fieldLeader == actor
                        DebugActionChip(
                            label = if (active) "$label • ATIVO" else label,
                            icon = Icons.Default.Person,
                            accent = accent,
                            selected = active,
                            tag = "debug_leader_${actor.name.lowercase()}",
                            onClick = {
                                onSelectFieldLeader(actor)
                                onClose()
                            },
                        )
                    }
                }

                // Section 2: Teleport landmarks
                DebugSectionHeader("Teletransporte (Locais Específicos)", Icons.Default.LocationOn, DebugCyan)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DebugTeleport.entries.forEach { tp ->
                        val accent = when (tp) {
                            DebugTeleport.GROTTO_BOSS_DOOR -> BloodBright
                            DebugTeleport.GROTTO_CHEST -> AmberGlow
                            DebugTeleport.GROTTO_SAVE -> DebugCyan
                            DebugTeleport.FOREST_DOOR -> AmberGold
                            else -> StealthEmerald
                        }
                        DebugActionChip(
                            label = tp.label,
                            accent = accent,
                            tag = "debug_tp_${tp.name.lowercase()}",
                            onClick = {
                                onTeleport(tp)
                                onClose()
                            },
                        )
                    }
                }

                // Section 3: Monsters & Combat
                DebugSectionHeader("Monstros & Combate", Icons.Default.Bolt, BloodBright)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DebugActionChip(
                        label = "Matar Todos Monstros",
                        icon = Icons.Default.Bolt,
                        accent = BloodBright,
                        tag = "debug_kill_all_monsters",
                        onClick = {
                            onKillAllMonsters()
                            onClose()
                        },
                    )
                    DebugActionChip(
                        label = "Restaurar Monstros",
                        icon = Icons.Default.Refresh,
                        accent = StealthEmerald,
                        tag = "debug_respawn_monsters",
                        onClick = {
                            onRespawnMonsters()
                            onClose()
                        },
                    )
                    DebugActionChip(
                        label = if (inBattle) "Vencer Batalha Atual" else "Vencer Batalha (Inativo)",
                        icon = Icons.Default.Star,
                        accent = if (inBattle) AmberGlow else MistOutline,
                        enabled = inBattle,
                        tag = "debug_win_battle",
                        onClick = {
                            onWinBattle()
                            onClose()
                        },
                    )
                    DebugActionChip(
                        label = "Curar HP / SP / MP",
                        icon = Icons.Default.LocalHospital,
                        accent = StealthEmerald,
                        tag = "debug_restore_all",
                        onClick = {
                            onRestoreAll()
                            onClose()
                        },
                    )
                    DebugActionChip(
                        label = if (hud.debugMonsterLevel >= 99) "Monstros Nv. Máx. (99)" else "+10 Nv. Monstros (${hud.debugMonsterLevel}/99)",
                        icon = Icons.Default.Bolt,
                        accent = if (hud.debugMonsterLevel >= 99) MistOutline else BloodBright,
                        enabled = hud.debugMonsterLevel < 99,
                        tag = "debug_monster_level_up_10",
                        onClick = {
                            onMonsterLevelUp10()
                        },
                    )
                    DebugActionChip(
                        label = "Resetar Nv. Monstros",
                        icon = Icons.Default.Refresh,
                        accent = if (hud.debugMonsterLevel > 1) AmberGlow else MistOutline,
                        enabled = hud.debugMonsterLevel > 1,
                        tag = "debug_monster_level_reset",
                        onClick = {
                            onResetMonsterLevel()
                        },
                    )
                    DebugActionChip(
                        label = if (hud.debugInfiniteMpSp) "MP/SP Infinito: ATIVO (∞)" else "MP/SP Infinito: OFF",
                        icon = Icons.Default.AutoAwesome,
                        accent = if (hud.debugInfiniteMpSp) StealthEmerald else DebugCyan,
                        tag = "debug_infinite_mp_sp",
                        onClick = {
                            onToggleInfiniteMpSp()
                        },
                    )
                }

                // Section 4: Drops, Gear & Progression
                DebugSectionHeader("Drops, Itens & Progresso", Icons.Default.Inventory2, AmberGold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DebugActionChip(
                        label = "Todos os Drops + Itens",
                        icon = Icons.Default.Inventory2,
                        accent = AmberGlow,
                        tag = "debug_grant_all_drops",
                        onClick = {
                            onGrantAllDrops()
                            onClose()
                        },
                    )
                    DebugActionChip(
                        label = "Abrir Porta da Floresta",
                        icon = Icons.Default.MeetingRoom,
                        accent = AmberGold,
                        tag = "debug_open_door",
                        onClick = {
                            onOpenDoor()
                            onClose()
                        },
                    )
                    DebugActionChip(
                        label = if (hud.stats.level >= 99) "Nível Máx. (99)" else "+10 Níveis (${hud.stats.level}/99)",
                        icon = Icons.Default.Star,
                        accent = if (hud.stats.level >= 99) MistOutline else AmberGlow,
                        enabled = hud.stats.level < 99,
                        tag = "debug_level_up_10",
                        onClick = {
                            onLevelUp10()
                        },
                    )
                    DebugActionChip(
                        label = "Skills/Magias 5★ (Nv. 6+)",
                        icon = Icons.Default.AutoAwesome,
                        accent = DebugCyan,
                        tag = "debug_max_level",
                        onClick = {
                            onMaxLevelSkills()
                            onClose()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DebugSectionHeader(title: String, icon: ImageVector, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 2.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = color,
        )
    }
}

@Composable
private fun DebugActionChip(
    label: String,
    accent: Color,
    tag: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val metrics = LocalGameUiMetrics.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = when {
            !enabled -> IronDark.copy(alpha = 0.45f)
            selected -> accent.copy(alpha = 0.24f)
            else -> IronDark.copy(alpha = 0.90f)
        },
        shape = RoundedCornerShape(metrics.corner(8.dp)),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (enabled) accent.copy(alpha = if (selected) 1f else 0.80f) else MistOutline.copy(alpha = 0.4f),
        ),
        modifier = Modifier
            .heightIn(min = metrics.buttonHeight)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = metrics.s(12.dp, min = 7.dp),
                vertical = metrics.s(8.dp, min = 4.dp),
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accent else AshMuted.copy(alpha = 0.5f),
                    modifier = Modifier.size(metrics.s(16.dp, min = 12.dp)),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) ParchmentWhite else AshMuted.copy(alpha = 0.5f),
                maxLines = 1,
            )
        }
    }
}
