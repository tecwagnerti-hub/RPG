package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.input.GamepadNavEvent
import com.example.game.world.ElementType
import com.example.game.world.EquipItem
import com.example.game.world.EquipSlot
import com.example.game.world.PlayerStats
import com.example.game.world.RpgCatalog
import com.example.game.world.SkillDef
import com.example.game.world.SkillResource
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AshMuted
import com.example.ui.theme.BarkSurface
import com.example.ui.theme.BloodBright
import com.example.ui.theme.IronDark
import com.example.ui.theme.ManaSlateBlue
import com.example.ui.theme.MistOutline
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.StealthEmerald
import com.example.ui.theme.StoneSurfaceHigh
import kotlinx.coroutines.flow.SharedFlow

private enum class SkillPage(val label: String) {
    SP("SP • Arma"),
    MP1("MP 1"),
    MP2("MP 2"),
    MP3("MP 3"),
}

private enum class BagPage(val label: String) {
    CONSUMABLES("Consumíveis"),
    DROPS("Drops"),
}

private data class BagEntry(
    val id: String,
    val name: String,
    val qty: Int,
    val description: String,
    val accent: Color,
    val icon: ImageVector,
    val canUse: Boolean = false,
    val isKeyItem: Boolean = false,
)

// ------------------------ HABILIDADES ------------------------

@Composable
fun SkillsStageContent(
    stats: PlayerStats,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    contentFocused: Boolean = false,
    navEnabled: Boolean = false,
    onExitToRail: () -> Unit = {},
    onUseSkill: (String) -> Unit,
) {
    var page by remember { mutableStateOf(SkillPage.SP) }
    var selectedSkillId by remember { mutableStateOf("sp_1") }

    val displayedSkills = remember(page) {
        when (page) {
            SkillPage.SP -> RpgCatalog.spSkills // Single grid of 7 SP weapon techniques!
            SkillPage.MP1 -> RpgCatalog.mpSkills.filter { it.grade == 1 }
            SkillPage.MP2 -> RpgCatalog.mpSkills.filter { it.grade == 2 }
            SkillPage.MP3 -> RpgCatalog.mpSkills.filter { it.grade == 3 }
        }
    }

    val selectedSkill = displayedSkills.firstOrNull { it.id == selectedSkillId } ?: displayedSkills.first()

    LaunchedEffect(gamepadEvents, navEnabled, page, displayedSkills, selectedSkill, stats) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            val curIdx = displayedSkills.indexOfFirst { it.id == selectedSkill.id }.coerceAtLeast(0)
            when (ev) {
                GamepadNavEvent.ALT_X -> {
                    val next = (page.ordinal + SkillPage.entries.size - 1) % SkillPage.entries.size
                    page = SkillPage.entries[next]
                    selectedSkillId = when (page) {
                        SkillPage.SP -> RpgCatalog.spSkills.first().id
                        SkillPage.MP1 -> RpgCatalog.mpSkills.first { it.grade == 1 }.id
                        SkillPage.MP2 -> RpgCatalog.mpSkills.first { it.grade == 2 }.id
                        SkillPage.MP3 -> RpgCatalog.mpSkills.first { it.grade == 3 }.id
                    }
                }
                GamepadNavEvent.ALT_Y -> {
                    val next = (page.ordinal + 1) % SkillPage.entries.size
                    page = SkillPage.entries[next]
                    selectedSkillId = when (page) {
                        SkillPage.SP -> RpgCatalog.spSkills.first().id
                        SkillPage.MP1 -> RpgCatalog.mpSkills.first { it.grade == 1 }.id
                        SkillPage.MP2 -> RpgCatalog.mpSkills.first { it.grade == 2 }.id
                        SkillPage.MP3 -> RpgCatalog.mpSkills.first { it.grade == 3 }.id
                    }
                }
                GamepadNavEvent.LEFT -> if (curIdx % 2 == 0) onExitToRail() else selectedSkillId = displayedSkills[curIdx - 1].id
                GamepadNavEvent.RIGHT -> if (curIdx + 1 < displayedSkills.size) selectedSkillId = displayedSkills[curIdx + 1].id
                GamepadNavEvent.UP -> if (curIdx >= 2) selectedSkillId = displayedSkills[curIdx - 2].id
                GamepadNavEvent.DOWN -> if (curIdx + 2 < displayedSkills.size) selectedSkillId = displayedSkills[curIdx + 2].id
                GamepadNavEvent.CONFIRM -> {
                    val unlocked = RpgCatalog.isSkillUnlocked(selectedSkill, stats)
                    if (unlocked && selectedSkill.usableInMenu && selectedSkill.healHp > 0 &&
                        stats.mp >= selectedSkill.cost && stats.hp < stats.maxHp
                    ) {
                        onUseSkill(selectedSkill.id)
                    }
                }
                else -> Unit
            }
        }
    }

    val metrics = LocalGameUiMetrics.current
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 5.dp))) {
        // Capsule page selector: SP • Arma | MP 1 | MP 2 | MP 3
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp))) {
            SkillPage.entries.forEach { p ->
                val selected = p == page
                val accent = if (p == SkillPage.SP) AmberGold else ManaSlateBlue
                Surface(
                    onClick = {
                        page = p
                        selectedSkillId = when (p) {
                            SkillPage.SP -> RpgCatalog.spSkills.first().id
                            SkillPage.MP1 -> RpgCatalog.mpSkills.first { it.grade == 1 }.id
                            SkillPage.MP2 -> RpgCatalog.mpSkills.first { it.grade == 2 }.id
                            SkillPage.MP3 -> RpgCatalog.mpSkills.first { it.grade == 3 }.id
                        }
                    },
                    shape = RoundedCornerShape(metrics.corner(24.dp)),
                    color = if (selected) accent.copy(alpha = 0.24f) else BarkSurface.copy(alpha = 0.65f),
                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else MistOutline.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f).height(metrics.buttonHeight).testTag("skill_page_${p.name.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = metrics.s(4.dp, min = 2.dp))) {
                        Text(
                            text = p.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) accent else ParchmentWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Main Split: Skill Grid + Inspector & Elemental Compass (stacked on narrow pop-ups)
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val narrowSkills = maxWidth < 460.dp || metrics.isPortrait
            val gridCols = if (narrowSkills) 1 else 2
            val skillsGrid: @Composable (Modifier) -> Unit = { gridMod ->
                Column(
                    modifier = gridMod.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val rows = displayedSkills.chunked(gridCols)
                    rows.forEach { rowSkills ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowSkills.forEach { skill ->
                                val unlocked = RpgCatalog.isSkillUnlocked(skill, stats)
                                val isSelected = skill.id == selectedSkill.id
                                SkillTileCard(
                                    skill = skill,
                                    stats = stats,
                                    unlocked = unlocked,
                                    selected = isSelected,
                                    onClick = { selectedSkillId = skill.id },
                                    modifier = Modifier
                                        .weight(1f)
                                        .gamepadFocusHighlight(contentFocused && isSelected, RoundedCornerShape(12.dp), GamepadFocusCyan, scaleWhenFocused = 1.02f),
                                )
                            }
                            if (!narrowSkills && rowSkills.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            if (narrowSkills) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    skillsGrid(Modifier.weight(1f).fillMaxWidth())
                    SkillInspectorPanel(
                        skill = selectedSkill,
                        stats = stats,
                        showElementCompass = (page != SkillPage.SP),
                        onUseSkill = onUseSkill,
                        modifier = Modifier.weight(0.95f).fillMaxWidth(),
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    skillsGrid(Modifier.weight(1.22f).fillMaxHeight())
                    SkillInspectorPanel(
                        skill = selectedSkill,
                        stats = stats,
                        showElementCompass = (page != SkillPage.SP),
                        onUseSkill = onUseSkill,
                        modifier = Modifier.weight(0.95f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillTileCard(
    skill: SkillDef,
    stats: PlayerStats,
    unlocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = when {
        !unlocked -> MistOutline
        skill.resource == SkillResource.SP -> AmberGold
        else -> Color(skill.elements.firstOrNull()?.colorHex ?: 0xFF72EFDD)
    }
    val progress = if (unlocked) stats.starProgressOf(skill) else 0f
    val stars = RpgCatalog.computeFullStars(progress)

    val metrics = LocalGameUiMetrics.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(metrics.corner(12.dp)),
        color = when {
            selected && unlocked -> accent.copy(alpha = 0.18f)
            selected -> StoneSurfaceHigh.copy(alpha = 0.72f)
            unlocked -> BarkSurface.copy(alpha = 0.85f)
            else -> Color(0x99121616)
        },
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) accent else accent.copy(alpha = if (unlocked) 0.42f else 0.25f),
        ),
        modifier = modifier.height(metrics.s(82.dp, min = 54.dp)),
    ) {
        if (!unlocked) {
            // Locked SP weapon skills show NO hint of what they are!
            // Locked MP combos reveal only the elemental seal gems they awaken from.
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Default.Lock, contentDescription = "Bloqueada", tint = AshMuted.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "???",
                    style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 2.sp),
                    color = AshMuted.copy(alpha = 0.65f),
                )
                if (skill.resource == SkillResource.MP && skill.elements.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    ElementGemsRow(elements = skill.elements, stats = stats, mini = true)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = skill.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = ParchmentWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${skill.cost} ${skill.resource.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    skill.requiredWeapon?.let { wpn ->
                        WeaponRequirementIcon(weapon = wpn, size = 14.dp, tint = AmberGold)
                    }
                    if (skill.elements.isNotEmpty()) {
                        ElementGemsRow(elements = skill.elements, stats = stats, mini = true)
                    } else if (skill.requiredWeapon != null) {
                        Text(
                            text = if (skill.canCancel) "${skill.requiredWeapon.displayName} • CANCEL!" else skill.requiredWeapon.displayName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = AmberGlow.copy(alpha = 0.88f),
                            maxLines = 1,
                        )
                    }
                }
                StarMeterRow(stars = stars, progress = progress, accent = accent)
            }
        }
    }
}

@Composable
private fun SkillInspectorPanel(
    skill: SkillDef,
    stats: PlayerStats,
    showElementCompass: Boolean,
    onUseSkill: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val unlocked = RpgCatalog.isSkillUnlocked(skill, stats)
    val accent = when {
        !unlocked -> MistOutline
        skill.resource == SkillResource.SP -> AmberGold
        else -> Color(skill.elements.firstOrNull()?.colorHex ?: 0xFF72EFDD)
    }

    val metrics = LocalGameUiMetrics.current
    Surface(
        color = BarkSurface.copy(alpha = 0.72f),
        shape = RoundedCornerShape(metrics.corner(14.dp)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(metrics.s(12.dp, min = 7.dp))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(metrics.s(8.dp, min = 4.dp)),
        ) {
            if (!unlocked) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = AshMuted, modifier = Modifier.size(30.dp))
                        Text(
                            text = if (skill.resource == SkillResource.SP) "Técnica Oculta" else "Combinação Selada",
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentWhite,
                        )
                        Text(
                            text = if (skill.resource == SkillResource.SP) {
                                "Evolua de nível para despertar esta habilidade da espada."
                            } else {
                                "Pratique os elementos abaixo para despertar esta magia:"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AshMuted,
                            textAlign = TextAlign.Center,
                        )
                        if (skill.resource == SkillResource.MP && skill.elements.isNotEmpty()) {
                            ElementGemsRow(elements = skill.elements, stats = stats, mini = false)
                        }
                    }
                }
            } else {
                val progress = stats.starProgressOf(skill)
                val stars = RpgCatalog.computeFullStars(progress)
                val powerPct = (RpgCatalog.starPowerMultiplier(stars) * 100f).toInt()
                val speedPct = (RpgCatalog.starCastSpeedMultiplier(stars, skill.resource) * 100f).toInt()
                val speedLabel = when {
                    stars >= RpgCatalog.MAX_STARS && skill.resource == SkillResource.SP -> "INST."
                    stars >= RpgCatalog.MAX_STARS -> "Quase Inst."
                    else -> "${speedPct}%"
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = skill.comboLabel ?: if (skill.resource == SkillResource.SP) "Habilidade da Arma" else "Magia Elemental",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                        )
                        Text(skill.name, style = MaterialTheme.typography.titleMedium, color = ParchmentWhite)
                    }
                    Surface(
                        color = accent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, accent),
                    ) {
                        Text(
                            text = "${skill.cost} ${skill.resource.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                StarMeterRow(stars = stars, progress = progress, accent = accent, showNumeric = true)

                Text(skill.summary, style = MaterialTheme.typography.bodySmall, color = ParchmentWhite.copy(alpha = 0.9f))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniStatChip("Poder", "${powerPct}%", accent, Modifier.weight(1f))
                    MiniStatChip("Vel. ACT", speedLabel, if (stars >= 5) StealthEmerald else AmberGlow, Modifier.weight(1f))
                }

                if (skill.resource == SkillResource.SP) {
                    skill.requiredWeapon?.let { wpn ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = AmberGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.65f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    WeaponRequirementIcon(weapon = wpn, size = 14.dp, tint = AmberGold)
                                    Text(wpn.displayName, style = MaterialTheme.typography.labelSmall, color = ParchmentWhite)
                                }
                            }
                            if (skill.elements.isNotEmpty()) {
                                ElementGemsRow(elements = skill.elements, stats = stats, mini = true)
                            }
                        }
                    }
                    Surface(
                        color = IronDark.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "WAIT -${skill.waitDelay.toInt()}  •  ACT -${skill.actDelay.toInt()}" +
                                if (skill.canCancel) "  •  CANCEL!" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGlow,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
                        )
                    }
                } else {
                    if (skill.elements.isNotEmpty()) {
                        ElementGemsRow(elements = skill.elements, stats = stats, mini = false)
                    }
                    Text(
                        text = "Não reduz a barra WAIT nem ACT inimiga.",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = AshMuted,
                    )
                    if (skill.usableInMenu && skill.healHp > 0) {
                        val canHeal = stats.mp >= skill.cost && stats.hp < stats.maxHp
                        Button(
                            onClick = { onUseSkill(skill.id) },
                            enabled = canHeal,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = IronDark),
                            modifier = Modifier.fillMaxWidth().height(metrics.buttonHeight).testTag("use_skill_${skill.id}"),
                        ) {
                            Text("Conjurar Cura", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (showElementCompass) {
                ElementalAffinityCompass(
                    mastery = stats.elementMastery,
                    modifier = Modifier.fillMaxWidth().height(metrics.s(112.dp, min = 74.dp)),
                )
            }
        }
    }
}

@Composable
private fun StarMeterRow(stars: Int, progress: Float, accent: Color, showNumeric: Boolean = false) {
    val frac = (progress - stars).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (i in 1..RpgCatalog.MAX_STARS) {
                val filled = i <= stars
                Icon(
                    imageVector = if (filled) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = null,
                    tint = if (filled) accent else AshMuted.copy(alpha = 0.45f),
                    modifier = Modifier.size(if (showNumeric) 16.dp else 13.dp),
                )
            }
            if (showNumeric) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (stars >= 5) "MÁX." else "$stars/5",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (stars >= 5) StealthEmerald else accent,
                )
            }
        }
        // Fractional fill bar for the next star
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(StoneSurfaceHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (stars >= 5) 1f else frac)
                    .fillMaxHeight()
                    .background(if (stars >= 5) StealthEmerald else accent),
            )
        }
    }
}

@Composable
private fun ElementGemsRow(elements: List<ElementType>, stats: PlayerStats, mini: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        elements.forEach { el ->
            val col = Color(el.colorHex)
            val m = (stats.elementMastery[el] ?: 0f).coerceIn(0f, 5f)
            Surface(
                color = col.copy(alpha = 0.16f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, col.copy(alpha = 0.65f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (mini) 5.dp else 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    ElementSymbolIcon(element = el, size = if (mini) 11.dp else 13.dp, tint = col)
                    Text(
                        text = if (mini) el.displayName else "${el.displayName} ${RpgCatalog.computeFullStars(m)}★",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (mini) 9.sp else 10.sp),
                        color = ParchmentWhite,
                    )
                }
            }
        }
    }
}

@Composable
private fun ElementalAffinityCompass(mastery: Map<ElementType, Float>, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(IronDark.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val rx = size.width * 0.34f
            val ry = size.height * 0.36f
            drawCircle(color = MistOutline.copy(alpha = 0.32f), radius = minOf(rx, ry), center = c, style = Stroke(width = 1.dp.toPx()))
            val pts = listOf(
                ElementType.WATER to Offset(c.x - rx, c.y - ry * 0.55f),
                ElementType.FIRE to Offset(c.x + rx, c.y - ry * 0.55f),
                ElementType.EARTH to Offset(c.x - rx, c.y + ry * 0.55f),
                ElementType.WIND to Offset(c.x + rx, c.y + ry * 0.55f),
            )
            pts.forEach { (el, p) ->
                val lvl = (mastery[el] ?: 0f) / 5f
                val col = Color(el.colorHex)
                drawLine(col.copy(alpha = 0.28f + lvl * 0.6f), c, p, strokeWidth = (1.5f + lvl * 2.5f).dp.toPx())
                drawCircle(col.copy(alpha = 0.20f), radius = (10f + lvl * 12f).dp.toPx(), center = p)
                drawCircle(col, radius = 5.dp.toPx(), center = p)
            }
            drawCircle(AmberGold.copy(alpha = 0.7f), radius = 3.5.dp.toPx(), center = c)
        }
        // Corner element symbols + names
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
            ElementSymbolIcon(ElementType.WATER, size = 11.dp)
            Text("Água", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(ElementType.WATER.colorHex))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
            Text("Fogo", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(ElementType.FIRE.colorHex))
            ElementSymbolIcon(ElementType.FIRE, size = 11.dp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)) {
            ElementSymbolIcon(ElementType.EARTH, size = 11.dp)
            Text("Terra", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(ElementType.EARTH.colorHex))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)) {
            Text("Vento", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(ElementType.WIND.colorHex))
            ElementSymbolIcon(ElementType.WIND, size = 11.dp)
        }
    }
}

// ------------------------ MOCHILA ------------------------

@Composable
fun BagStageContent(
    stats: PlayerStats,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    contentFocused: Boolean = false,
    navEnabled: Boolean = false,
    onExitToRail: () -> Unit = {},
    onUseConsumable: (String) -> Unit,
) {
    var page by remember { mutableStateOf(BagPage.CONSUMABLES) }
    var selectedId by remember { mutableStateOf(RpgCatalog.CONSUMABLE_ELIXIR_ID) }

    val items = remember(page, stats.potions, stats.ethers, stats.drops) {
        if (page == BagPage.CONSUMABLES) {
            listOf(
                BagEntry(
                    id = RpgCatalog.CONSUMABLE_ELIXIR_ID,
                    name = "Elixir da Floresta",
                    qty = stats.potions,
                    description = "Infusão medicinal colhida entre raízes antigas. Restaura +55 PV imediatamente.",
                    accent = StealthEmerald,
                    icon = Icons.Default.LocalHospital,
                    canUse = stats.potions > 0 && stats.hp < stats.maxHp,
                ),
                BagEntry(
                    id = RpgCatalog.CONSUMABLE_ETHER_ID,
                    name = "Éter de Mana",
                    qty = stats.ethers,
                    description = "Essência cristalina condensada da névoa. Restaura +36 MP imediatamente.",
                    accent = ManaSlateBlue,
                    icon = Icons.Default.WaterDrop,
                    canUse = stats.ethers > 0 && stats.mp < stats.maxMp,
                ),
            )
        } else {
            stats.drops.filter { it.value > 0 }.map { (id, qty) ->
                val meta = RpgCatalog.dropsMeta[id]
                val accent = when (id) {
                    RpgCatalog.DROP_ICE_GLAND_ID -> Color(0xFF63F0FF)
                    RpgCatalog.DROP_DOOR_KEY_ID -> AmberGlow
                    else -> AmberGold
                }
                val icon = when (id) {
                    RpgCatalog.DROP_ICE_GLAND_ID -> Icons.Default.AcUnit
                    RpgCatalog.DROP_DOOR_KEY_ID -> Icons.Default.VpnKey
                    else -> Icons.Default.Diamond
                }
                BagEntry(
                    id = id,
                    name = meta?.name ?: id,
                    qty = qty,
                    description = meta?.description ?: "Material obtido na floresta.",
                    accent = accent,
                    icon = icon,
                    isKeyItem = meta?.isKeyItem == true,
                )
            }
        }
    }

    val activeItem = items.firstOrNull { it.id == selectedId } ?: items.firstOrNull()

    LaunchedEffect(gamepadEvents, navEnabled, page, items, activeItem) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            val curIdx = if (activeItem != null) items.indexOfFirst { it.id == activeItem.id }.coerceAtLeast(0) else 0
            when (ev) {
                GamepadNavEvent.ALT_X, GamepadNavEvent.ALT_Y -> {
                    page = if (page == BagPage.CONSUMABLES) BagPage.DROPS else BagPage.CONSUMABLES
                    selectedId = if (page == BagPage.CONSUMABLES) RpgCatalog.CONSUMABLE_ELIXIR_ID else stats.drops.keys.firstOrNull().orEmpty()
                }
                GamepadNavEvent.LEFT -> if (items.isEmpty() || curIdx % 2 == 0) onExitToRail() else selectedId = items[curIdx - 1].id
                GamepadNavEvent.RIGHT -> if (curIdx + 1 < items.size) selectedId = items[curIdx + 1].id
                GamepadNavEvent.UP -> if (curIdx >= 2) selectedId = items[curIdx - 2].id
                GamepadNavEvent.DOWN -> if (curIdx + 2 < items.size) selectedId = items[curIdx + 2].id
                GamepadNavEvent.CONFIRM -> {
                    if (page == BagPage.CONSUMABLES && activeItem?.canUse == true) {
                        onUseConsumable(activeItem.id)
                    }
                }
                else -> Unit
            }
        }
    }

    val metrics = LocalGameUiMetrics.current
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 5.dp))) {
        Row(horizontalArrangement = Arrangement.spacedBy(metrics.gap)) {
            BagPage.entries.forEach { p ->
                val selected = p == page
                Surface(
                    onClick = {
                        page = p
                        selectedId = if (p == BagPage.CONSUMABLES) RpgCatalog.CONSUMABLE_ELIXIR_ID else stats.drops.keys.firstOrNull().orEmpty()
                    },
                    shape = RoundedCornerShape(metrics.corner(24.dp)),
                    color = if (selected) AmberGold.copy(alpha = 0.24f) else BarkSurface.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, if (selected) AmberGold else MistOutline.copy(alpha = 0.45f)),
                    modifier = Modifier.height(metrics.buttonHeight).testTag("bag_tab_${p.name.lowercase()}"),
                ) {
                    Box(modifier = Modifier.padding(horizontal = metrics.s(22.dp, min = 10.dp)), contentAlignment = Alignment.Center) {
                        Text(p.label, style = MaterialTheme.typography.labelLarge, color = if (selected) AmberGlow else ParchmentWhite, maxLines = 1)
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
        val narrowBag = maxWidth < 460.dp || metrics.isPortrait
        val bagGrid: @Composable (Modifier) -> Unit = { gridMod ->
            // Left Slot Grid
            Column(
                modifier = gridMod.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(metrics.gap),
            ) {
                if (items.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = metrics.s(28.dp, min = 12.dp)), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(metrics.gap)) {
                            Icon(Icons.Default.Diamond, contentDescription = null, tint = AshMuted, modifier = Modifier.size(metrics.s(34.dp, min = 22.dp)))
                            Text("Nenhum drop obtido ainda.", style = MaterialTheme.typography.titleSmall, color = AshMuted)
                            Text("Derrote monstros na floresta para reunir materiais e relíquias.", style = MaterialTheme.typography.bodySmall, color = AshMuted.copy(alpha = 0.72f), textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    items.chunked(if (narrowBag) 1 else 2).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(metrics.gap)) {
                            rowItems.forEach { entry ->
                                val selected = entry.id == activeItem?.id
                                Surface(
                                    onClick = { selectedId = entry.id },
                                    shape = RoundedCornerShape(metrics.corner(12.dp)),
                                    color = if (selected) entry.accent.copy(alpha = 0.18f) else BarkSurface.copy(alpha = 0.85f),
                                    border = BorderStroke(if (selected) 1.6.dp else 1.dp, if (selected) entry.accent else MistOutline.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (narrowBag) metrics.s(64.dp, min = 44.dp) else metrics.s(86.dp, min = 56.dp))
                                        .gamepadFocusHighlight(contentFocused && selected, RoundedCornerShape(metrics.corner(12.dp)), GamepadFocusCyan, scaleWhenFocused = 1.02f),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(metrics.s(10.dp, min = 6.dp))) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 5.dp)), modifier = Modifier.align(Alignment.CenterStart).padding(end = metrics.s(28.dp, min = 20.dp))) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (narrowBag) metrics.s(36.dp, min = 24.dp) else metrics.s(42.dp, min = 28.dp))
                                                    .clip(CircleShape)
                                                    .background(entry.accent.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(entry.icon, contentDescription = null, tint = entry.accent, modifier = Modifier.size(if (narrowBag) metrics.s(19.dp, min = 13.dp) else metrics.s(22.dp, min = 15.dp)))
                                            }
                                            Column {
                                                Text(entry.name, style = MaterialTheme.typography.titleSmall, color = ParchmentWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    text = if (entry.isKeyItem) "Item Chave" else if (page == BagPage.CONSUMABLES) "Consumível" else "Material",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = entry.accent.copy(alpha = 0.85f),
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        Text(
                                            text = "x${entry.qty}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = entry.accent,
                                            modifier = Modifier.align(Alignment.TopEnd),
                                        )
                                    }
                                }
                            }
                            if (!narrowBag && rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        val bagDetail: @Composable (Modifier) -> Unit = { detailMod ->
            // Showcase Detail Card
            Surface(
                color = BarkSurface.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, (activeItem?.accent ?: MistOutline).copy(alpha = 0.5f)),
                modifier = detailMod,
            ) {
                if (activeItem == null) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                        Text("Selecione um item", style = MaterialTheme.typography.bodySmall, color = AshMuted)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if (narrowBag) 12.dp else 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 5.dp))) {
                            Box(
                                modifier = Modifier
                                    .size(metrics.s(72.dp, min = 42.dp))
                                    .clip(CircleShape)
                                    .background(Brush.radialGradient(listOf(activeItem.accent.copy(alpha = 0.34f), Color.Transparent))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(activeItem.icon, contentDescription = null, tint = activeItem.accent, modifier = Modifier.size(metrics.s(36.dp, min = 22.dp)))
                            }
                            Text(activeItem.name, style = MaterialTheme.typography.titleMedium, color = ParchmentWhite, textAlign = TextAlign.Center)
                            Text("Quantidade: ${activeItem.qty}", style = MaterialTheme.typography.labelMedium, color = activeItem.accent)
                            Text(activeItem.description, style = MaterialTheme.typography.bodySmall, color = AshMuted, textAlign = TextAlign.Center)
                        }
                        if (page == BagPage.CONSUMABLES) {
                            val tag = if (activeItem.id == RpgCatalog.CONSUMABLE_ELIXIR_ID) "use_elixir_button" else "use_ether_button"
                            Button(
                                onClick = { onUseConsumable(activeItem.id) },
                                enabled = activeItem.canUse,
                                colors = ButtonDefaults.buttonColors(containerColor = activeItem.accent, contentColor = IronDark),
                                modifier = Modifier.fillMaxWidth().height(metrics.buttonHeight).testTag(tag),
                            ) {
                                Text("Usar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        if (narrowBag) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bagGrid(Modifier.weight(1f).fillMaxWidth())
                bagDetail(Modifier.weight(0.9f).fillMaxWidth())
            }
        } else {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                bagGrid(Modifier.weight(1.15f).fillMaxHeight())
                bagDetail(Modifier.weight(0.9f).fillMaxHeight())
            }
        }
        }
    }
}

// ------------------------ EQUIP (PAPER-DOLL) ------------------------

@Composable
fun EquipStageContent(
    stats: PlayerStats,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    contentFocused: Boolean = false,
    navEnabled: Boolean = false,
    onExitToRail: () -> Unit = {},
    onEquipGear: (EquipSlot, String?) -> Unit,
) {
    var selectedSlot by remember { mutableStateOf(EquipSlot.WEAPON) }
    var previewItem by remember { mutableStateOf<EquipItem?>(null) }
    var focusInDrawer by remember { mutableStateOf(false) }
    var drawerFocusIdx by remember { mutableIntStateOf(0) }

    val currentEquipped = RpgCatalog.equipById(stats.equippedIdFor(selectedSlot))
    val options = RpgCatalog.equipForSlot(selectedSlot).filter { it.id in stats.ownedEquipmentIds }
    val activePreview = previewItem?.takeIf { it.slot == selectedSlot }

    LaunchedEffect(gamepadEvents, navEnabled, selectedSlot, focusInDrawer, drawerFocusIdx, options, currentEquipped) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        val slotOrder = listOf(EquipSlot.ARMOR, EquipSlot.NECKLACE, EquipSlot.WEAPON, EquipSlot.BRACELET)
        gamepadEvents.collect { ev ->
            val slotIdx = slotOrder.indexOf(selectedSlot).coerceAtLeast(0)
            when (ev) {
                GamepadNavEvent.UP -> {
                    if (focusInDrawer) {
                        focusInDrawer = false
                        previewItem = null
                    } else if (slotIdx >= 2) {
                        selectedSlot = slotOrder[slotIdx - 2]
                        drawerFocusIdx = 0
                    }
                }
                GamepadNavEvent.DOWN -> {
                    if (!focusInDrawer && slotIdx < 2) {
                        selectedSlot = slotOrder[slotIdx + 2]
                        drawerFocusIdx = 0
                    } else if (!focusInDrawer && options.isNotEmpty()) {
                        focusInDrawer = true
                        drawerFocusIdx = 0
                        previewItem = options[0]
                    }
                }
                GamepadNavEvent.LEFT -> {
                    if (focusInDrawer) {
                        if (drawerFocusIdx > 0) {
                            drawerFocusIdx--
                            previewItem = options.getOrNull(drawerFocusIdx)
                        } else {
                            focusInDrawer = false
                            previewItem = null
                        }
                    } else if (slotIdx % 2 == 0) {
                        onExitToRail()
                    } else {
                        selectedSlot = slotOrder[slotIdx - 1]
                        drawerFocusIdx = 0
                    }
                }
                GamepadNavEvent.RIGHT -> {
                    if (focusInDrawer) {
                        if (drawerFocusIdx + 1 < options.size) {
                            drawerFocusIdx++
                            previewItem = options.getOrNull(drawerFocusIdx)
                        }
                    } else if (slotIdx % 2 == 0) {
                        selectedSlot = slotOrder[slotIdx + 1]
                        drawerFocusIdx = 0
                    }
                }
                GamepadNavEvent.CONFIRM -> {
                    if (!focusInDrawer && options.isNotEmpty()) {
                        focusInDrawer = true
                        drawerFocusIdx = 0
                        previewItem = options[0]
                    } else if (focusInDrawer) {
                        val item = options.getOrNull(drawerFocusIdx)
                        if (item != null) {
                            if (item.id == currentEquipped?.id) onEquipGear(selectedSlot, null)
                            else onEquipGear(selectedSlot, item.id)
                            previewItem = null
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    val metrics = LocalGameUiMetrics.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactEquip = maxWidth < 500.dp || metrics.isPortrait
        val dAtk = (activePreview?.bonusAtk ?: currentEquipped?.bonusAtk ?: 0) - (currentEquipped?.bonusAtk ?: 0)
        val dDef = (activePreview?.bonusDef ?: currentEquipped?.bonusDef ?: 0) - (currentEquipped?.bonusDef ?: 0)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isCompactEquip) {
                // Compact 2x2 slot grid + stat delta strip for narrow pop-up windows
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        EquipSlotNode(EquipSlot.ARMOR, stats, selectedSlot == EquipSlot.ARMOR, contentFocused && !focusInDrawer && selectedSlot == EquipSlot.ARMOR) {
                            selectedSlot = EquipSlot.ARMOR; previewItem = null
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        EquipSlotNode(EquipSlot.NECKLACE, stats, selectedSlot == EquipSlot.NECKLACE, contentFocused && !focusInDrawer && selectedSlot == EquipSlot.NECKLACE) {
                            selectedSlot = EquipSlot.NECKLACE; previewItem = null
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        EquipSlotNode(EquipSlot.WEAPON, stats, selectedSlot == EquipSlot.WEAPON, contentFocused && !focusInDrawer && selectedSlot == EquipSlot.WEAPON) {
                            selectedSlot = EquipSlot.WEAPON; previewItem = null
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        EquipSlotNode(EquipSlot.BRACELET, stats, selectedSlot == EquipSlot.BRACELET, contentFocused && !focusInDrawer && selectedSlot == EquipSlot.BRACELET) {
                            selectedSlot = EquipSlot.BRACELET; previewItem = null
                        }
                    }
                }
                Surface(
                    color = IronDark.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        StatDeltaLabel("ATQ", stats.atk, dAtk)
                        StatDeltaLabel("DEF", stats.def, dDef)
                    }
                }
            } else {
                // Upper creative Paper-Doll Layout: [Armadura / Arma] — [Hero Silhouette] — [Colar / Pulseira]
                Row(
                    modifier = Modifier.fillMaxWidth().height(166.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        EquipSlotNode(EquipSlot.ARMOR, stats, selectedSlot == EquipSlot.ARMOR, contentFocused && !focusInDrawer && selectedSlot == EquipSlot.ARMOR) {
                            selectedSlot = EquipSlot.ARMOR; previewItem = null
                        }
                        EquipSlotNode(EquipSlot.WEAPON, stats, selectedSlot == EquipSlot.WEAPON, contentFocused && !focusInDrawer && selectedSlot == EquipSlot.WEAPON) {
                            selectedSlot = EquipSlot.WEAPON; previewItem = null
                        }
                    }

                    // Central Stylized Berserker Silhouette & Live Stat Deltas
                    Box(
                        modifier = Modifier
                            .width(154.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .background(IronDark.copy(alpha = 0.62f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        HeroPaperDollCanvas(selectedSlot = selectedSlot, modifier = Modifier.fillMaxSize().padding(10.dp))
                        Column(
                            modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatDeltaLabel("ATQ", stats.atk, dAtk)
                                StatDeltaLabel("DEF", stats.def, dDef)
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        EquipSlotNode(EquipSlot.NECKLACE, stats, selectedSlot == EquipSlot.NECKLACE, contentFocused && !focusInDrawer && selectedSlot == EquipSlot.NECKLACE) {
                            selectedSlot = EquipSlot.NECKLACE; previewItem = null
                        }
                        EquipSlotNode(EquipSlot.BRACELET, stats, selectedSlot == EquipSlot.BRACELET, contentFocused && !focusInDrawer && selectedSlot == EquipSlot.BRACELET) {
                            selectedSlot = EquipSlot.BRACELET; previewItem = null
                        }
                    }
                }
            }

            // Bottom Equipment Drawer for selected slot
            Surface(
                color = IronDark.copy(alpha = 0.66f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val drawerItemContent: @Composable (Int, com.example.game.world.EquipItem, Modifier) -> Unit = { idx, item, itemMod ->
                    val isEquipped = item.id == currentEquipped?.id
                    val itemFocused = contentFocused && focusInDrawer && drawerFocusIdx == idx
                    Surface(
                        color = if (isEquipped) StealthEmerald.copy(alpha = 0.14f) else BarkSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (itemFocused) 2.dp else 1.dp, if (itemFocused) GamepadFocusCyan else if (isEquipped) StealthEmerald else AmberGold.copy(alpha = 0.4f)),
                        modifier = itemMod
                            .gamepadFocusHighlight(itemFocused, RoundedCornerShape(10.dp), GamepadFocusCyan, scaleWhenFocused = 1.02f)
                            .clickable { previewItem = item },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, color = ParchmentWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(formatEquipBonuses(item), style = MaterialTheme.typography.labelSmall, color = StealthEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (isEquipped) {
                                OutlinedButton(
                                    onClick = { onEquipGear(selectedSlot, null); previewItem = null },
                                    border = BorderStroke(1.dp, MistOutline),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                        horizontal = metrics.s(12.dp, min = 7.dp),
                                        vertical = metrics.s(4.dp, min = 2.dp),
                                    ),
                                    modifier = Modifier.height(metrics.buttonHeight).testTag("unequip_${item.id}"),
                                ) { Text("Remover", maxLines = 1) }
                            } else {
                                Button(
                                    onClick = { onEquipGear(selectedSlot, item.id); previewItem = null },
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = IronDark),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                        horizontal = metrics.s(12.dp, min = 7.dp),
                                        vertical = metrics.s(4.dp, min = 2.dp),
                                    ),
                                    modifier = Modifier.height(metrics.buttonHeight).testTag("equip_${item.id}"),
                                ) { Text("Equipar", fontWeight = FontWeight.Bold, maxLines = 1) }
                            }
                        }
                    }
                }

                if (isCompactEquip) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        options.forEachIndexed { idx, item ->
                            drawerItemContent(idx, item, Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        options.forEachIndexed { idx, item ->
                            drawerItemContent(idx, item, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EquipSlotNode(slot: EquipSlot, stats: PlayerStats, selected: Boolean, focused: Boolean = false, onClick: () -> Unit) {
    val metrics = LocalGameUiMetrics.current
    val item = RpgCatalog.equipById(stats.equippedIdFor(slot))
    val shape = RoundedCornerShape(metrics.corner(12.dp))
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) AmberGold.copy(alpha = 0.22f) else BarkSurface.copy(alpha = 0.86f),
        border = BorderStroke(if (focused) 2.2.dp else if (selected) 1.6.dp else 1.dp, if (focused) GamepadFocusCyan else if (selected) AmberGold else MistOutline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(metrics.s(72.dp, min = 50.dp))
            .gamepadFocusHighlight(focused, shape, GamepadFocusCyan, scaleWhenFocused = 1.02f)
            .testTag("equip_slot_${slot.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = metrics.s(12.dp, min = 6.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 5.dp)),
        ) {
            Box(
                modifier = Modifier.size(metrics.s(36.dp, min = 24.dp)).clip(CircleShape).background(AmberGold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (slot) {
                        EquipSlot.ARMOR -> Icons.Default.Shield
                        EquipSlot.WEAPON -> Icons.Default.Bolt
                        EquipSlot.NECKLACE -> Icons.Default.AutoAwesome
                        EquipSlot.BRACELET -> Icons.Default.Diamond
                    },
                    contentDescription = null,
                    tint = if (selected) AmberGlow else AmberGold,
                    modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(slot.displayName.uppercase(), style = MaterialTheme.typography.labelSmall, color = AmberGold, maxLines = 1)
                Text(
                    text = item?.name ?: "Vazio",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (item != null) ParchmentWhite else AshMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item != null) {
                    Text(
                        formatEquipBonuses(item),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = metrics.sp(9.5f, min = 7.5f)),
                        color = StealthEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPaperDollCanvas(selectedSlot: EquipSlot, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val top = size.height * 0.10f
        val h = size.height * 0.72f
        // Halo ring
        drawCircle(AmberGold.copy(alpha = 0.10f), radius = h * 0.42f, center = Offset(cx, top + h * 0.44f))
        drawCircle(AmberGold.copy(alpha = 0.30f), radius = h * 0.42f, center = Offset(cx, top + h * 0.44f), style = Stroke(1.2.dp.toPx()))
        // Stylized Berserker greatsword silhouette behind torso
        drawLine(MistOutline.copy(alpha = 0.55f), Offset(cx - h * 0.24f, top + h * 0.04f), Offset(cx + h * 0.26f, top + h * 0.88f), strokeWidth = 5.dp.toPx())
        // Head + broad shoulders + cape silhouette
        drawCircle(ParchmentWhite.copy(alpha = 0.82f), radius = h * 0.095f, center = Offset(cx, top + h * 0.14f))
        val body = Path().apply {
            moveTo(cx - h * 0.22f, top + h * 0.28f)
            lineTo(cx + h * 0.22f, top + h * 0.28f)
            lineTo(cx + h * 0.14f, top + h * 0.62f)
            lineTo(cx + h * 0.20f, top + h * 0.90f)
            lineTo(cx + h * 0.05f, top + h * 0.90f)
            lineTo(cx, top + h * 0.64f)
            lineTo(cx - h * 0.05f, top + h * 0.90f)
            lineTo(cx - h * 0.20f, top + h * 0.90f)
            lineTo(cx - h * 0.14f, top + h * 0.62f)
            close()
        }
        drawPath(body, color = Color(0xFF3A4440))
        drawPath(body, color = AmberGold.copy(alpha = 0.65f), style = Stroke(1.4.dp.toPx()))

        // Highlight active slot anchor dot
        val anchor = when (selectedSlot) {
            EquipSlot.ARMOR -> Offset(cx, top + h * 0.44f)
            EquipSlot.WEAPON -> Offset(cx - h * 0.18f, top + h * 0.16f)
            EquipSlot.NECKLACE -> Offset(cx, top + h * 0.26f)
            EquipSlot.BRACELET -> Offset(cx + h * 0.21f, top + h * 0.50f)
        }
        drawCircle(AmberGlow.copy(alpha = 0.35f), radius = 14.dp.toPx(), center = anchor)
        drawCircle(AmberGlow, radius = 5.5.dp.toPx(), center = anchor)
    }
}

@Composable
private fun StatDeltaLabel(name: String, baseVal: Int, delta: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$name $baseVal", style = MaterialTheme.typography.labelSmall, color = ParchmentWhite)
        if (delta != 0) {
            Text(
                text = if (delta > 0) "+$delta" else "$delta",
                style = MaterialTheme.typography.labelSmall,
                color = if (delta > 0) StealthEmerald else BloodBright,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun MiniStatChip(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        color = IronDark.copy(alpha = 0.6f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = AshMuted)
            Text(value, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatEquipBonuses(item: EquipItem): String = buildList {
    if (item.bonusAtk != 0) add("+${item.bonusAtk} ATQ")
    if (item.bonusDef != 0) add("+${item.bonusDef} DEF")
    if (item.bonusMaxHp != 0) add("+${item.bonusMaxHp} PV")
    if (item.bonusMaxSp != 0) add("+${item.bonusMaxSp} SP")
    if (item.bonusMaxMp != 0) add("+${item.bonusMaxMp} MP")
}.joinToString(" • ")
