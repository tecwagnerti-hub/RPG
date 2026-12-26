package com.example.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.world.AutoBattleMode
import com.example.game.world.BattleHudInfo
import com.example.game.world.BuffState
import com.example.game.world.BuffType
import com.example.game.world.HudSnapshot
import com.example.game.world.IP_COM_POINT
import com.example.game.world.PartyActor
import com.example.game.world.PlayerStats
import com.example.game.world.RpgCatalog
import com.example.game.world.SkillDef
import com.example.game.world.SkillResource
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AshMuted
import com.example.ui.theme.BarkSurface
import com.example.ui.theme.BloodBright
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.IronDark
import com.example.ui.theme.ManaSlateBlue
import com.example.ui.theme.MistOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.StealthEmerald
import com.example.ui.theme.StoneSurfaceHigh
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val GrandiaGoldBright = Color(0xFFF0D47E)
private val GrandiaGoldMid = Color(0xFFC29A3E)
private val GrandiaGoldDark = Color(0xFF6B521D)
private val GrandiaHpLabel = Color(0xFFFF8C3A)
private val GrandiaHpNum = Color(0xFF9DF0FF)
private val GrandiaSpLabel = Color(0xFF83F253)
private val GrandiaWaitBlue = Color(0xFF2887F0)
private val GrandiaWaitBlueDark = Color(0xFF103F86)
private val GrandiaActOrange = Color(0xFFFFA02A)
private val GrandiaActRed = Color(0xFFEC2626)
private val GrandiaGlassCore = Color(0xFF1E4C3E)
private val GrandiaMetalLight = Color(0xFFE8EFF4)
private val GrandiaMetalMid = Color(0xFF9EA9B8)
private val GrandiaMetalDark = Color(0xFF3E4958)

enum class BattleCmdStep {
    RING,
    SKILLS,
    SELECT_TARGET,
}

enum class BattleCarouselOption(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
) {
    ATTACK("Atacar", Icons.Default.Bolt, Color(0xFFFFD86B), "battle_combo_button"),
    CRITICAL("Crítico", Icons.Default.FlashOn, Color(0xFFFF7A3D), "battle_critical_button"),
    SKILLS("Habilidades", Icons.Default.Whatshot, Color(0xFF56C8FF), "battle_skills_button"),
    GUARD("Guarda", Icons.Default.Shield, Color(0xFF9AC5EB), "battle_guard_button"),
    BAG("Mochila", Icons.Default.Backpack, Color(0xFF59E88D), "battle_potion_button"),
    FLEE("Fugir", Icons.AutoMirrored.Filled.DirectionsRun, Color(0xFFC9CFD8), "battle_flee_button"),
}

enum class BattleSkillTab(val label: String, val resource: SkillResource, val grade: Int, val accent: Color) {
    SP("SP", SkillResource.SP, 1, AmberGold),
    MP1("MP 1", SkillResource.MP, 1, ManaSlateBlue),
    MP2("MP 2", SkillResource.MP, 2, Color(0xFF72EFDD)),
    MP3("MP 3", SkillResource.MP, 3, Color(0xFFC084FC)),
}

/**
 * Authentic Grandia Xtreme–inspired compact battle status plates (strictly keeping the 584.dp x 60.dp
 * footprint for a full 3-member party): portrait with embedded level badge, name + dedicated buff lane,
 * and three aligned HP / SP / MP gauges with numeric readouts.
 */
@Composable
internal fun GrandiaXtremePartyStrip(
    hud: HudSnapshot,
    modifier: Modifier = Modifier,
    availableWidthDp: androidx.compose.ui.unit.Dp = 760.dp,
    compact: Boolean = false,
) {
    val showLina = hud.linaJoined || hud.battle?.linaInBattle == true
    val showRafah = hud.rafahJoined || hud.battle?.rafahInBattle == true
    val activeActor = hud.battle?.activeCommandActor ?: PartyActor.HERO
    val flow = hud.battle?.flowState
    val activeActing = hud.battle?.activeHeroActing

    val isComTurn = (flow == com.example.game.world.BattleFlowState.PLAYER_COMMAND && activeActor == PartyActor.HERO) ||
        hud.battle?.heroIp?.inActZone == true
    val isHeroAttacking = activeActing == PartyActor.HERO && flow != com.example.game.world.BattleFlowState.PLAYER_COMMAND
    val isHeroActive = isComTurn || isHeroAttacking

    val isLinaComTurn = showLina && (
        (flow == com.example.game.world.BattleFlowState.PLAYER_COMMAND && activeActor == PartyActor.LINA) ||
            hud.battle?.linaIp?.inActZone == true
        )
    val isLinaAttacking = showLina && activeActing == PartyActor.LINA && flow != com.example.game.world.BattleFlowState.PLAYER_COMMAND
    val isLinaActive = isLinaComTurn || isLinaAttacking

    val isRafahComTurn = showRafah && (
        (flow == com.example.game.world.BattleFlowState.PLAYER_COMMAND && activeActor == PartyActor.RAFAH) ||
            hud.battle?.rafahIp?.inActZone == true
        )
    val isRafahAttacking = showRafah && activeActing == PartyActor.RAFAH && flow != com.example.game.world.BattleFlowState.PLAYER_COMMAND
    val isRafahActive = isRafahComTurn || isRafahAttacking

    val anyOtherActive = isLinaActive || isRafahActive
    val heroScale by animateFloatAsState(if (isHeroActive) 1.045f else 1.0f, label = "hero_plate_scale")
    val linaScale by animateFloatAsState(if (isLinaActive) 1.045f else 1.0f, label = "lina_plate_scale")
    val rafahScale by animateFloatAsState(if (isRafahActive) 1.045f else 1.0f, label = "rafah_plate_scale")
    val heroAlpha by animateFloatAsState(if (anyOtherActive && !isHeroActive) 0.58f else 1.0f, label = "hero_plate_alpha")
    val linaAlpha by animateFloatAsState(if ((isHeroActive || isRafahActive) && !isLinaActive) 0.58f else 1.0f, label = "lina_plate_alpha")
    val rafahAlpha by animateFloatAsState(if ((isHeroActive || isLinaActive) && !isRafahActive) 0.58f else 1.0f, label = "rafah_plate_alpha")

    val metrics = LocalGameUiMetrics.current
    val s = metrics.uiScale
    val gapDp = metrics.s(if (compact) 4.dp else 8.dp, min = 2.dp)
    val partyCount = 1 + (if (showLina) 1 else 0) + (if (showRafah) 1 else 0)
    val totalGap = gapDp * (partyCount - 1).coerceAtLeast(0)
    val perPlateMax = ((availableWidthDp - totalGap) / partyCount).coerceAtLeast(52.dp)
    val heroPlateW = minOf((192f * s).coerceIn(52f, 206f).dp, perPlateMax)
    val allyPlateW = minOf((188f * s).coerceIn(52f, 202f).dp, perPlateMax)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(gapDp),
        verticalAlignment = Alignment.Top,
    ) {
        GrandiaPartyMemberPlate(
            name = "Kael",
            level = hud.stats.level,
            hp = hud.stats.hp,
            maxHp = hud.stats.maxHp,
            sp = hud.stats.fury,
            maxSp = hud.stats.maxFury,
            mp = hud.stats.mp,
            maxMp = hud.stats.maxMp,
            buffs = hud.battle?.heroBuffs ?: BuffState(),
            infiniteResources = hud.debugInfiniteMpSp,
            isActive = isHeroActive,
            isAttacking = isHeroAttacking,
            scale = heroScale,
            alpha = heroAlpha,
            widthDp = heroPlateW,
            compact = compact,
            portraitBorderColor = GrandiaGoldMid,
            nameColor = Color(0xFFEAF7FF),
            hpNumColor = GrandiaHpNum,
            activeBorderColors = listOf(Color(0xFFE0FAFF), Color(0xFF42D6FF), Color(0xFF0A6A9B)),
            activeBgColors = listOf(Color(0xFF1F384A), Color(0xFF11202D), Color(0xFF0A141E)),
            idleBgColors = listOf(Color(0xFF232B34), Color(0xFF10151C), Color(0xFF0A0E14)),
            stampColor = if (isHeroAttacking) Color(0xFF0E3B59) else Color(0xFF0A2444),
            stampBorderColor = if (isHeroAttacking) Color(0xFF9DF7FF) else Color(0xFF6CE7FF),
            stampTextColor = Color(0xFFE0FAFF),
            testTag = "battle_hero_status_card",
            portrait = { HeroPortraitSquare(modifier = Modifier.fillMaxSize()) },
        )

        if (showLina) {
            GrandiaPartyMemberPlate(
                name = "Lina",
                level = hud.linaLevel,
                hp = hud.linaHp,
                maxHp = hud.linaMaxHp,
                sp = hud.linaSp,
                maxSp = hud.linaMaxSp,
                mp = hud.linaMp,
                maxMp = hud.linaMaxMp,
                buffs = hud.battle?.linaBuffs ?: BuffState(),
                infiniteResources = hud.debugInfiniteMpSp,
                isActive = isLinaActive,
                isAttacking = isLinaAttacking,
                scale = linaScale,
                alpha = linaAlpha,
                widthDp = allyPlateW,
                compact = compact,
                portraitBorderColor = Color(0xFFE05B78),
                nameColor = Color(0xFFFFDCE6),
                hpNumColor = Color(0xFFFFD8E0),
                activeBorderColors = listOf(Color(0xFFFFE5B8), Color(0xFFFF5277), Color(0xFF991A36)),
                activeBgColors = listOf(Color(0xFF421C29), Color(0xFF22101A), Color(0xFF14080F)),
                idleBgColors = listOf(Color(0xFF28202B), Color(0xFF14101A), Color(0xFF0C0A12)),
                stampColor = if (isLinaAttacking) Color(0xFF6B142C) else Color(0xFF421022),
                stampBorderColor = if (isLinaAttacking) Color(0xFFFFDF8E) else Color(0xFFFF8EA4),
                stampTextColor = Color(0xFFFFF0D8),
                testTag = "battle_lina_status_card",
                portrait = { LinaPortraitSquare(modifier = Modifier.fillMaxSize()) },
            )
        }

        if (showRafah) {
            GrandiaPartyMemberPlate(
                name = "Rafah",
                level = hud.rafahLevel,
                hp = hud.rafahHp,
                maxHp = hud.rafahMaxHp,
                sp = hud.rafahSp,
                maxSp = hud.rafahMaxSp,
                mp = hud.rafahMp,
                maxMp = hud.rafahMaxMp,
                buffs = hud.battle?.rafahBuffs ?: BuffState(),
                infiniteResources = hud.debugInfiniteMpSp,
                isActive = isRafahActive,
                isAttacking = isRafahAttacking,
                scale = rafahScale,
                alpha = rafahAlpha,
                widthDp = allyPlateW,
                compact = compact,
                portraitBorderColor = Color(0xFFF2A81D),
                nameColor = Color(0xFFFFECC2),
                hpNumColor = Color(0xFFFFE59E),
                activeBorderColors = listOf(Color(0xFFFFE57F), Color(0xFFFF8C24), Color(0xFF7A28CC)),
                activeBgColors = listOf(Color(0xFF3E1C59), Color(0xFF1F1233), Color(0xFF100A1C)),
                idleBgColors = listOf(Color(0xFF282034), Color(0xFF14101E), Color(0xFF0C0A14)),
                stampColor = if (isRafahAttacking) Color(0xFF6B2D0E) else Color(0xFF3E195C),
                stampBorderColor = if (isRafahAttacking) Color(0xFFFFE066) else Color(0xFFC084FC),
                stampTextColor = Color(0xFFFFF0C2),
                testTag = "battle_rafah_status_card",
                portrait = { RafahPortraitSquare(modifier = Modifier.fillMaxSize()) },
            )
        }

        // Reserve empty space for future party members on roomy screens without drawing dim placeholder bars
        if (!compact) {
            val activePartyCount = 1 + (if (showLina) 1 else 0) + (if (showRafah) 1 else 0)
            repeat(maxOf(0, 3 - activePartyCount)) {
                Spacer(
                    modifier = Modifier
                        .width(96.dp)
                        .height(60.dp),
                )
            }
        }
    }
}

@Composable
private fun GrandiaPartyMemberPlate(
    name: String,
    level: Int,
    hp: Int,
    maxHp: Int,
    sp: Int,
    maxSp: Int,
    mp: Int,
    maxMp: Int,
    buffs: BuffState,
    infiniteResources: Boolean,
    isActive: Boolean,
    isAttacking: Boolean,
    scale: Float,
    alpha: Float,
    widthDp: androidx.compose.ui.unit.Dp,
    compact: Boolean = false,
    portraitBorderColor: Color,
    nameColor: Color,
    hpNumColor: Color,
    activeBorderColors: List<Color>,
    activeBgColors: List<Color>,
    idleBgColors: List<Color>,
    stampColor: Color,
    stampBorderColor: Color,
    stampTextColor: Color,
    testTag: String,
    portrait: @Composable () -> Unit,
) {
    val metrics = LocalGameUiMetrics.current
    val s = metrics.uiScale.coerceIn(0.48f, 1.08f)
    val fs = metrics.fontScale.coerceIn(0.56f, 1.06f)
    val hpFrac = (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val spFrac = (sp.toFloat() / maxSp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val mpFrac = (mp.toFloat() / maxMp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val plateShape = CutCornerShape(topStart = 2.dp * s, topEnd = 8.dp * s, bottomEnd = 2.dp * s, bottomStart = 8.dp * s)
    val plateH = ((if (compact) 52f else 60f) * s).coerceIn(32f, 64f).dp
    val ultraNarrowPlate = widthDp < 106.dp
    val portraitSz = ((if (compact) 36f else 50f) * s).coerceIn(22f, 52f).dp
    val labelW = if (ultraNarrowPlate) (12f * s).coerceIn(10f, 14f).dp else (14f * s).coerceIn(11f, 16f).dp
    val numW = if (ultraNarrowPlate) (20f * s).coerceIn(16f, 24f).dp else (27f * s).coerceIn(18f, 30f).dp
    val rowH = ((if (compact) 9.5f else 10.5f) * s).coerceIn(6.5f, 12f).dp
    val barH = (6.0f * s).coerceIn(3.5f, 7f).dp

    val (hpFillStart, hpFillEnd) = when {
        hpFrac <= 0.30f -> Color(0xFFB81E2B) to Color(0xFFFF5E6C)
        hpFrac <= 0.55f -> Color(0xFFD98216) to Color(0xFFFFD15C)
        else -> Color(0xFF159A9C) to Color(0xFF6EF5E5)
    }

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .width(widthDp)
                .height(plateH)
                .clip(plateShape)
                .background(
                    Brush.verticalGradient(
                        if (isActive) activeBorderColors
                        else listOf(GrandiaGoldBright, GrandiaGoldMid, GrandiaGoldDark),
                    ),
                )
                .padding((if (isActive) 2.dp else 1.6.dp) * s.coerceAtLeast(0.65f))
                .clip(plateShape)
                .background(
                    Brush.verticalGradient(if (isActive) activeBgColors else idleBgColors),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = (if (compact) 2f else 2.5f).dp * s,
                        end = (if (compact) 3f else 5f).dp * s,
                        top = 1.5.dp * s,
                        bottom = 1.5.dp * s,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((if (compact) 3f else 5f).dp * s),
            ) {
                // Framed square portrait with embedded level ribbon
                if (widthDp >= 78.dp) {
                    Box(
                        modifier = Modifier
                            .size(portraitSz)
                            .border(1.2.dp * s.coerceAtLeast(0.7f), portraitBorderColor, RoundedCornerShape(3.dp * s))
                            .clip(RoundedCornerShape(3.dp * s)),
                    ) {
                        portrait()
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height((13f * s).coerceIn(8f, 14f).dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xE8070A10)),
                                    ),
                                ),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Text(
                                text = "Nv.$level",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (7.8f * fs).coerceIn(5.5f, 8.5f).sp,
                                    lineHeight = (8.2f * fs).coerceIn(6f, 9f).sp,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                    letterSpacing = 0.1.sp,
                                ),
                                color = Color(0xFFFFE59E),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(bottom = 0.5.dp),
                            )
                        }
                    }
                }

                // Right column: Header (Name + Buff lane) + HP, SP, MP aligned gauges
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((13f * s).coerceIn(8f, 14f).dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (widthDp < 78.dp) "$name $level" else name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (10f * fs).coerceIn(6.5f, 10.5f).sp,
                                lineHeight = (10.5f * fs).coerceIn(7f, 11f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Italic,
                                letterSpacing = 0.1.sp,
                            ),
                            color = if (hp <= 0) AshMuted else nameColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (buffs.anyActive && !ultraNarrowPlate) {
                            BattleCompactBuffRow(buffs = buffs)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().height(rowH),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (!ultraNarrowPlate) {
                            Text(
                                text = "HP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (7.5f * fs).coerceIn(5.2f, 8f).sp,
                                    lineHeight = (8f * fs).coerceIn(5.8f, 8.5f).sp,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                ),
                                color = GrandiaHpLabel,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.width(labelW),
                            )
                        }
                        GrandiaStatGauge(
                            fraction = hpFrac,
                            fillStart = hpFillStart,
                            fillEnd = hpFillEnd,
                            modifier = Modifier.weight(1f).height(barH),
                        )
                        Text(
                            text = "$hp",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (9.5f * fs).coerceIn(6f, 10f).sp,
                                lineHeight = (9.8f * fs).coerceIn(6.5f, 10.5f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Italic,
                            ),
                            color = when {
                                hp <= 0 -> AshMuted
                                hpFrac <= 0.30f -> BloodBright
                                else -> hpNumColor
                            },
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.width(numW),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().height(rowH),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (!ultraNarrowPlate) {
                            Text(
                                text = "SP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (7.5f * fs).coerceIn(5.2f, 8f).sp,
                                    lineHeight = (8f * fs).coerceIn(5.8f, 8.5f).sp,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                ),
                                color = GrandiaSpLabel,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.width(labelW),
                            )
                        }
                        GrandiaSegmentedBar(
                            fraction = if (infiniteResources) 1f else spFrac,
                            segments = 4,
                            fillStart = Color(0xFF28C63D),
                            fillEnd = Color(0xFF8CFF60),
                            modifier = Modifier.weight(1f).height(barH * 0.9f),
                        )
                        Text(
                            text = if (infiniteResources) "∞" else "$sp",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (8.4f * fs).coerceIn(5.8f, 9f).sp,
                                lineHeight = (8.6f * fs).coerceIn(6f, 9.2f).sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color(0xFF9BFF78),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.width(numW),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().height(rowH),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (!ultraNarrowPlate) {
                            Text(
                                text = "MP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (7.5f * fs).coerceIn(5.2f, 8f).sp,
                                    lineHeight = (8f * fs).coerceIn(5.8f, 8.5f).sp,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                ),
                                color = Color(0xFF69C9FF),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.width(labelW),
                            )
                        }
                        GrandiaStatGauge(
                            fraction = if (infiniteResources) 1f else mpFrac,
                            fillStart = Color(0xFF236BFF),
                            fillEnd = Color(0xFF6BE2FF),
                            modifier = Modifier.weight(1f).height(barH * 0.9f),
                        )
                        Text(
                            text = if (infiniteResources) "∞" else "$mp",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (8.4f * fs).coerceIn(5.8f, 9f).sp,
                                lineHeight = (8.6f * fs).coerceIn(6f, 9.2f).sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color(0xFF7CD8FF),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.width(numW),
                        )
                    }
                }
            }
        }

        if (isActive) {
            Surface(
                color = stampColor.copy(alpha = 0.96f),
                shape = CutCornerShape(2.dp),
                border = BorderStroke(1.dp, stampBorderColor),
                modifier = Modifier.offset(x = (-1).dp, y = (-6).dp * s),
            ) {
                Text(
                    text = if (isAttacking) "ATQ" else "COM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (8.2f * fs).coerceIn(5.8f, 9f).sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 0.4.sp,
                    ),
                    color = stampTextColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 4.dp * s.coerceAtLeast(0.65f), vertical = 1.dp),
                )
            }
        }
    }
}

@Composable
private fun GrandiaStatGauge(
    fraction: Float,
    fillStart: Color,
    fillEnd: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val clamped = fraction.coerceIn(0f, 1f)

        // Recessed dark track
        drawRect(
            color = Color(0xFF121820),
            topLeft = Offset.Zero,
            size = Size(w, h),
        )
        if (clamped > 0.01f) {
            val fillW = (w - 1.2f).coerceAtLeast(0f) * clamped
            drawRect(
                brush = Brush.verticalGradient(listOf(fillEnd, fillStart)),
                topLeft = Offset(0.6f, 0.6f),
                size = Size(fillW, (h - 1.2f).coerceAtLeast(0f)),
            )
            // Subtle top specular highlight strip for crisp readability
            drawRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(0.6f, 0.6f),
                size = Size(fillW, (h * 0.28f).coerceAtLeast(1f)),
            )
        }
        // Metallic rim
        drawRect(
            color = Color(0xFF6B798A).copy(alpha = 0.70f),
            topLeft = Offset.Zero,
            size = Size(w, h),
            style = Stroke(width = 0.75.dp.toPx()),
        )
    }
}

@Composable
private fun BattleCompactBuffRow(buffs: BuffState, modifier: Modifier = Modifier) {
    if (!buffs.anyActive) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (buffs.atkTurns > 0) BattleCompactBuffBadge("ATQ${buffs.atkTurns}", Color(0xFFFF884D))
        if (buffs.defTurns > 0) BattleCompactBuffBadge("DEF${buffs.defTurns}", AmberGlow)
        if (buffs.spdTurns > 0) BattleCompactBuffBadge("VEL${buffs.spdTurns}", Color(0xFF4BE8B5))
    }
}

@Composable
private fun BattleCompactBuffBadge(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.5.dp))
            .background(Color(0xFF0A0F16).copy(alpha = 0.90f))
            .border(0.75.dp, color.copy(alpha = 0.90f), RoundedCornerShape(2.5.dp))
            .padding(horizontal = 2.dp, vertical = 0.5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 6.7.sp,
                lineHeight = 7.2.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.1).sp,
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
        )
    }
}


@Composable
private fun GrandiaSegmentedBar(
    fraction: Float,
    segments: Int,
    fillStart: Color,
    fillEnd: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gap = 2.dp.toPx()
        val segW = (w - gap * (segments - 1)) / segments.toFloat()
        val clamped = fraction.coerceIn(0f, 1f)

        for (i in 0 until segments) {
            val left = i * (segW + gap)
            val segStart = i.toFloat() / segments
            val segEnd = (i + 1).toFloat() / segments
            val localFill = ((clamped - segStart) / (segEnd - segStart)).coerceIn(0f, 1f)

            // Recessed dark track
            drawRect(
                color = Color(0xFF141B22),
                topLeft = Offset(left, 0f),
                size = Size(segW, h),
            )
            // Metallic rim
            drawRect(
                color = Color(0xFF5D6A78).copy(alpha = 0.65f),
                topLeft = Offset(left, 0f),
                size = Size(segW, h),
                style = Stroke(width = 0.8.dp.toPx()),
            )
            if (localFill > 0.01f) {
                drawRect(
                    brush = Brush.verticalGradient(listOf(fillEnd, fillStart)),
                    topLeft = Offset(left + 0.6f, 0.6f),
                    size = Size((segW - 1.2f) * localFill, h - 1.2f),
                )
            }
        }
    }
}

@Composable
internal fun CompactTopRightBattleControls(
    autoMode: AutoBattleMode,
    onToggleAuto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalGameUiMetrics.current
    val autoActive = autoMode != AutoBattleMode.OFF
    val accentColor = when (autoMode) {
        AutoBattleMode.OFF -> AshMuted.copy(alpha = 0.45f)
        AutoBattleMode.ATTACK -> Color(0xFFFFB74D)
        AutoBattleMode.MAGIC -> StealthEmerald
    }
    val containerColor = when (autoMode) {
        AutoBattleMode.OFF -> IronDark.copy(alpha = 0.68f)
        AutoBattleMode.ATTACK -> Color(0xFF33200C).copy(alpha = 0.90f)
        AutoBattleMode.MAGIC -> Color(0xFF0E2B20).copy(alpha = 0.90f)
    }
    val borderColor = when (autoMode) {
        AutoBattleMode.OFF -> GrandiaGoldMid.copy(alpha = 0.45f)
        AutoBattleMode.ATTACK -> Color(0xFFFFB74D).copy(alpha = 0.88f)
        AutoBattleMode.MAGIC -> StealthEmerald.copy(alpha = 0.88f)
    }
    val desc = when (autoMode) {
        AutoBattleMode.OFF -> "Ativar batalha automática (Modo Ataque)"
        AutoBattleMode.ATTACK -> "Auto Ataque ativo — tocar para Modo Magia"
        AutoBattleMode.MAGIC -> "Auto Magia ativo — tocar para desativar"
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onToggleAuto,
            color = containerColor,
            shape = RoundedCornerShape(metrics.corner(12.dp)),
            border = BorderStroke(
                width = if (autoActive) 1.25.dp else 1.dp,
                color = borderColor,
            ),
            modifier = Modifier
                .heightIn(min = metrics.buttonHeight)
                .testTag("battle_auto_button")
                .semantics {
                    contentDescription = desc
                },
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = metrics.s(10.dp, min = 6.dp),
                    vertical = metrics.s(6.dp, min = 3.dp),
                ),
                horizontalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(metrics.s(7.dp, min = 5.dp))
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Text(
                    text = autoMode.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = metrics.sp(10.5f, min = 7.5f, max = 11.5f),
                        fontWeight = if (autoActive) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (autoActive) accentColor else ParchmentWhite.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Iconic Grandia Xtreme circular IP Gauge wheel placed in the bottom-right corner:
 * - Segmented blue WAIT arc clockwise from ACT (-125°) across top/right/bottom to COM (+130°)
 * - Orange-to-red ACT arc clockwise from COM (+130°) up the left side to ACT (+235° / -125°)
 * - Metallic silver outer bevel frame, emerald glass hub, extended COM arm, bold ACT plaque
 * - Live orbiting hero & enemy portrait badges!
 */
@Composable
internal fun GrandiaXtremeIpWheel(
    battle: BattleHudInfo,
    modifier: Modifier = Modifier,
    wheelScale: Float = 1f,
) {
    val s = wheelScale.coerceIn(0.44f, 1.05f)
    val boxW = 168.dp * s
    val boxH = 152.dp * s
    val wheelDp = 148.dp * s
    val waitStartDeg = -125f
    val waitSweepDeg = 255f
    val comDeg = 130f
    val actSweepDeg = 105f

    fun ipToAngleDeg(ip: Float): Float {
        val clamped = ip.coerceIn(0f, 100f)
        return if (clamped <= IP_COM_POINT) {
            waitStartDeg + (clamped / IP_COM_POINT) * waitSweepDeg
        } else {
            val frac = (clamped - IP_COM_POINT) / (100f - IP_COM_POINT)
            comDeg + frac * actSweepDeg
        }
    }

    Box(
        modifier = modifier
            .size(width = boxW, height = boxH)
            .testTag("battle_ip_gauge"),
    ) {
        // Core circular metallic Grandia Xtreme dial
        Canvas(
            modifier = Modifier
                .size(wheelDp)
                .align(Alignment.CenterEnd)
                .padding(4.dp * s),
        ) {
            val c = Offset(size.width * 0.52f, size.height * 0.50f)
            val outerR = size.minDimension * 0.45f
            val trackR = size.minDimension * 0.34f
            val innerGlassR = size.minDimension * 0.25f
            val freezeAlpha = if (battle.isTimelineFrozen) 0.45f else 1f

            // Subtle dark outer backing shadow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xD90E1C22), Color(0xBB091216), Color.Transparent),
                    center = c,
                    radius = outerR * 1.15f,
                ),
                radius = outerR * 1.12f,
                center = c,
            )

            // Inner translucent emerald/teal glass disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4BE37A).copy(alpha = 0.55f * freezeAlpha),
                        GrandiaGlassCore.copy(alpha = 0.85f * freezeAlpha),
                        Color(0xFF0A1D24).copy(alpha = 0.90f),
                    ),
                    center = c,
                    radius = innerGlassR * 1.25f,
                ),
                radius = innerGlassR * 1.05f,
                center = c,
            )

            // Crosshair metallic spokes inside glass
            for (i in 0 until 4) {
                val rad = (i * 90.0 + 40.0) * PI / 180.0
                val p1 = Offset(c.x + (cos(rad) * 10.dp.toPx()).toFloat(), c.y + (sin(rad) * 10.dp.toPx()).toFloat())
                val p2 = Offset(c.x + (cos(rad) * (outerR - 2.dp.toPx())).toFloat(), c.y + (sin(rad) * (outerR - 2.dp.toPx())).toFloat())
                drawLine(GrandiaMetalLight.copy(alpha = 0.36f), p1, p2, strokeWidth = 1.6.dp.toPx())
            }

            // Blue segmented WAIT arc
            val waitTopLeft = Offset(c.x - trackR, c.y - trackR)
            val waitArcSize = Size(trackR * 2f, trackR * 2f)
            val arcStroke = (12.dp * s).toPx()

            drawArc(
                color = GrandiaWaitBlueDark.copy(alpha = 0.92f * freezeAlpha),
                startAngle = waitStartDeg,
                sweepAngle = waitSweepDeg,
                useCenter = false,
                topLeft = waitTopLeft,
                size = waitArcSize,
                style = Stroke(width = arcStroke + 2.dp.toPx(), cap = StrokeCap.Butt),
            )
            drawArc(
                color = GrandiaWaitBlue.copy(alpha = 0.95f * freezeAlpha),
                startAngle = waitStartDeg + 2f,
                sweepAngle = waitSweepDeg - 4f,
                useCenter = false,
                topLeft = waitTopLeft,
                size = waitArcSize,
                style = Stroke(width = arcStroke - 1.dp.toPx(), cap = StrokeCap.Butt),
            )

            // Crisp tick dividers along the WAIT blue zone
            for (t in 1 until 10) {
                val deg = waitStartDeg + (waitSweepDeg * t / 10f)
                val rad = deg * PI / 180.0
                val rIn = trackR - arcStroke * 0.55f
                val rOut = trackR + arcStroke * 0.55f
                drawLine(
                    color = Color(0xFF9CD4FF).copy(alpha = 0.65f * freezeAlpha),
                    start = Offset(c.x + (cos(rad) * rIn).toFloat(), c.y + (sin(rad) * rIn).toFloat()),
                    end = Offset(c.x + (cos(rad) * rOut).toFloat(), c.y + (sin(rad) * rOut).toFloat()),
                    strokeWidth = 1.1.dp.toPx(),
                )
            }

            // Orange -> Red ACT charging arc
            val actSlices = 14
            for (s in 0 until actSlices) {
                val f0 = s.toFloat() / actSlices
                val col = Color(
                    red = 1f,
                    green = (0.68f * (1f - f0) + 0.12f * f0),
                    blue = (0.14f * (1f - f0) + 0.12f * f0),
                    alpha = 0.96f * freezeAlpha,
                )
                drawArc(
                    color = col,
                    startAngle = comDeg + f0 * actSweepDeg,
                    sweepAngle = (actSweepDeg / actSlices) + 1.2f,
                    useCenter = false,
                    topLeft = waitTopLeft,
                    size = waitArcSize,
                    style = Stroke(width = arcStroke + 1.dp.toPx(), cap = StrokeCap.Butt),
                )
            }

            // Metallic silver bevel rings
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(GrandiaMetalLight, GrandiaMetalMid, GrandiaMetalDark, GrandiaMetalLight),
                    center = c,
                ),
                radius = outerR,
                center = c,
                style = Stroke(width = (3.5.dp * s).toPx()),
            )
            drawCircle(
                color = GrandiaMetalLight.copy(alpha = 0.72f),
                radius = innerGlassR,
                center = c,
                style = Stroke(width = (1.8.dp * s).toPx()),
            )

            // Extended metallic pointer arm at COM (~130°)
            val comRad = comDeg * PI / 180.0
            val armEnd = Offset(c.x + (cos(comRad) * (outerR + (12.dp * s).toPx())).toFloat(), c.y + (sin(comRad) * (outerR + (12.dp * s).toPx())).toFloat())
            drawLine(GrandiaMetalDark, c, armEnd, strokeWidth = (5.dp * s).toPx(), cap = StrokeCap.Round)
            drawLine(GrandiaMetalLight, c, armEnd, strokeWidth = (2.4.dp * s).toPx(), cap = StrokeCap.Round)

            // Center glowing emerald jewel hub
            drawCircle(color = GrandiaMetalDark, radius = (9.dp * s).toPx(), center = c)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFB7FFCB), Color(0xFF28DB5C), Color(0xFF0E6C32)),
                    center = Offset(c.x - 1.5f, c.y - 1.5f),
                    radius = (7.dp * s).toPx(),
                ),
                radius = (6.5.dp * s).toPx(),
                center = c,
            )
            drawCircle(color = GrandiaMetalLight, radius = (9.dp * s).toPx(), center = c, style = Stroke(width = (1.2.dp * s).toPx()))
        }

        // Bold ACT plaque anchored top-left of wheel
        val anyEnemyCharging = battle.enemies.any { it.alive && it.ip.inActZone } || battle.enemyIp.inActZone
        Surface(
            color = if (anyEnemyCharging) Color(0xFF7D0E0E) else Color(0xFF1F2730),
            shape = CutCornerShape(topStart = 2.dp * s, bottomEnd = 6.dp * s),
            border = BorderStroke(1.2.dp * s.coerceAtLeast(0.7f), if (anyEnemyCharging) BloodBright else GrandiaMetalLight),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 6.dp * s, y = 10.dp * s),
        ) {
            Text(
                text = if (battle.isTimelineFrozen) "HOLD" else "ACT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = (10f * s).coerceIn(6.5f, 10.5f).sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = (0.6f * s).sp,
                ),
                color = if (anyEnemyCharging) Color(0xFFFFD8D8) else GrandiaActRed,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp * s.coerceAtLeast(0.6f), vertical = 2.dp * s.coerceAtLeast(0.6f)),
            )
        }

        // Bold COM plaque anchored bottom-left of wheel (at end of metallic arm)
        Surface(
            color = Color(0xFF102B52),
            shape = CutCornerShape(topEnd = 5.dp * s, bottomStart = 2.dp * s),
            border = BorderStroke(1.2.dp * s.coerceAtLeast(0.7f), GrandiaMetalLight),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 0.dp, y = (-4).dp * s),
        ) {
            Text(
                text = "COM",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = (9.5f * s).coerceIn(6.2f, 10f).sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = (0.6f * s).sp,
                ),
                color = Color(0xFF8BE4FF),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp * s.coerceAtLeast(0.6f), vertical = 2.dp * s.coerceAtLeast(0.6f)),
            )
        }

        // Orbiting combatant tokens along the circular dial
        val density = LocalDensity.current
        val cxPx = with(density) { (boxW - wheelDp + wheelDp * 0.52f).toPx() }
        val cyPx = with(density) { (boxH * 0.50f).toPx() }
        val enemyOrbitPx = with(density) { (49.dp * s).toPx() }
        val heroOrbitPx = with(density) { (38.dp * s).toPx() }

        val living = battle.enemies.filter { it.alive }
        living.forEachIndexed { idx, foe ->
            val deg = ipToAngleDeg(foe.ip.ipProgress)
            val rad = deg * PI / 180.0
            val pSize = (if (foe.slotId == battle.selectedEnemySlotId) 24.dp else 21.dp) * s
            val halfPx = with(density) { (pSize / 2f).toPx() }
            val nudge = if (idx % 2 == 1) 5.dp * s else 0.dp
            val rPx = enemyOrbitPx + with(density) { nudge.toPx() }
            val xPx = (cxPx + cos(rad) * rPx - halfPx).roundToInt()
            val yPx = (cyPx + sin(rad) * rPx - halfPx).roundToInt()
            val eBorder = when {
                foe.ip.stalled -> Color(0xFF7BE8C7)
                foe.ip.inActZone -> BloodBright
                foe.slotId == battle.selectedEnemySlotId -> AmberGlow
                else -> GrandiaMetalLight
            }
            IpPortraitBadge(
                isHero = false,
                archetype = foe.archetype,
                borderColor = eBorder,
                isActive = foe.ip.inActZone || foe.slotId == battle.selectedEnemySlotId,
                size = pSize,
                contentDesc = foe.name,
                modifier = Modifier.offset { IntOffset(xPx, yPx) },
            )
        }

        val hDeg = ipToAngleDeg(battle.heroIp.ipProgress)
        val hRad = hDeg * PI / 180.0
        val hSize = 26.dp * s
        val hHalfPx = with(density) { (hSize / 2f).toPx() }
        val hxPx = (cxPx + cos(hRad) * heroOrbitPx - hHalfPx).roundToInt()
        val hyPx = (cyPx + sin(hRad) * heroOrbitPx - hHalfPx).roundToInt()
        IpPortraitBadge(
            isHero = true,
            borderColor = if (battle.heroIp.inActZone) Color(0xFF8EF6FF) else GrandiaGoldBright,
            isActive = battle.heroIp.inActZone || (battle.flowState == com.example.game.world.BattleFlowState.PLAYER_COMMAND && battle.activeCommandActor == PartyActor.HERO),
            size = hSize,
            contentDesc = "Kael",
            modifier = Modifier.offset { IntOffset(hxPx, hyPx) },
        )

        val linaIp = battle.linaIp
        if (battle.linaInBattle && linaIp != null) {
            val lDeg = ipToAngleDeg(linaIp.ipProgress)
            val lRad = lDeg * PI / 180.0
            val lSize = 25.dp * s
            val lHalfPx = with(density) { (lSize / 2f).toPx() }
            val lOrbitPx = with(density) { (31.dp * s).toPx() }
            val lxPx = (cxPx + cos(lRad) * lOrbitPx - lHalfPx).roundToInt()
            val lyPx = (cyPx + sin(lRad) * lOrbitPx - lHalfPx).roundToInt()
            IpPortraitBadge(
                isHero = false,
                isLina = true,
                borderColor = if (linaIp.inActZone) Color(0xFFFF8EA4) else Color(0xFFE05B78),
                isActive = linaIp.inActZone || (battle.flowState == com.example.game.world.BattleFlowState.PLAYER_COMMAND && battle.activeCommandActor == PartyActor.LINA),
                size = lSize,
                contentDesc = "Lina",
                modifier = Modifier.offset { IntOffset(lxPx, lyPx) },
            )
        }

        val rafahIp = battle.rafahIp
        if (battle.rafahInBattle && rafahIp != null) {
            val rDeg = ipToAngleDeg(rafahIp.ipProgress)
            val rRad = rDeg * PI / 180.0
            val rSize = 25.dp * s
            val rHalfPx = with(density) { (rSize / 2f).toPx() }
            val rOrbitPx = with(density) { (27.dp * s).toPx() }
            val rxPx = (cxPx + cos(rRad) * rOrbitPx - rHalfPx).roundToInt()
            val ryPx = (cyPx + sin(rRad) * rOrbitPx - rHalfPx).roundToInt()
            IpPortraitBadge(
                isHero = false,
                isRafah = true,
                borderColor = if (rafahIp.inActZone) Color(0xFFFFD654) else Color(0xFFA855F7),
                isActive = rafahIp.inActZone || (battle.flowState == com.example.game.world.BattleFlowState.PLAYER_COMMAND && battle.activeCommandActor == PartyActor.RAFAH),
                size = rSize,
                contentDesc = "Rafah",
                modifier = Modifier.offset { IntOffset(rxPx, ryPx) },
            )
        }
    }
}

/**
 * Grandia / Grandia Xtreme-inspired 3D Vertical Elliptical Command Icon Ring!
 * - Glossy circular icon emblems orbiting smoothly along a translucent blue ellipse
 * - UP / DOWN (or vertical drag) steps one action at a time through the ring
 * - LEFT / RIGHT (or horizontal drag) rotates the ring queue by half a turn so actions
 *   sitting in the back immediately swing forward into focus!
 * - Metallic chrome bracket & golden yellow triangle pointing to the selected front icon
 * - Clean sleek ribbon displaying ONLY the honest action name ("Atacar", "Crítico", "Habilidades"...)
 */
@Composable
internal fun GrandiaXtremeCommandRing(
    selectedIndex: Int,
    potions: Int,
    canAffordAnySp: Boolean,
    canAffordAnyMp: Boolean,
    enemyCharging: Boolean,
    queueFlipSeq: Int = 0,
    queueFlipDir: Int = 1,
    onRotateQueue: (Int) -> Unit = {},
    onChangeIndex: (Int) -> Unit,
    onConfirm: (BattleCarouselOption) -> Unit,
    modifier: Modifier = Modifier,
    ringScale: Float = 1f,
) {
    val ringS = ringScale.coerceIn(0.44f, 1.02f)
    val options = BattleCarouselOption.entries
    val count = options.size
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }
    // Continuous floating orbit phase prevents jarring wrap-around jumps across index 5 -> 0
    // and spins smoothly in the exact direction the user swiped or pressed Left/Right.
    var orbitTargetStep by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var lastHandledIndex by remember { androidx.compose.runtime.mutableIntStateOf(selectedIndex) }
    var lastHandledFlipSeq by remember { androidx.compose.runtime.mutableIntStateOf(queueFlipSeq) }

    LaunchedEffect(selectedIndex, queueFlipSeq, queueFlipDir) {
        if (queueFlipSeq != lastHandledFlipSeq) {
            val halfTurn = count / 2
            orbitTargetStep += queueFlipDir * halfTurn.toFloat()
            lastHandledFlipSeq = queueFlipSeq
            lastHandledIndex = selectedIndex
        } else if (selectedIndex != lastHandledIndex) {
            var delta = selectedIndex - lastHandledIndex
            if (delta > count / 2) delta -= count
            if (delta < -count / 2) delta += count
            orbitTargetStep += delta.toFloat()
            lastHandledIndex = selectedIndex
        }
    }

    val animatedOrbitStep by animateFloatAsState(
        targetValue = orbitTargetStep,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 310f),
        label = "ring_orbit_step",
    )

    val density = LocalDensity.current
    val stepThresholdPx = with(density) { 36.dp.toPx() }
    val flipThresholdPx = with(density) { 46.dp.toPx() }

    val selectedOption = options[selectedIndex.coerceIn(0, count - 1)]
    val highlightCancel = selectedOption == BattleCarouselOption.CRITICAL && enemyCharging
    val selectedAccent = when {
        highlightCancel -> BloodBright
        selectedOption == BattleCarouselOption.SKILLS && !canAffordAnySp && !canAffordAnyMp -> AshMuted
        else -> selectedOption.accent
    }
    val selectedLabel = when {
        highlightCancel -> "Crítico!"
        selectedOption == BattleCarouselOption.BAG && potions > 0 -> "Mochila ($potions)"
        else -> selectedOption.label
    }
    val selectedEnabled = when (selectedOption) {
        BattleCarouselOption.BAG -> potions > 0
        else -> true
    }

    Box(
        modifier = modifier
            .width(282.dp * ringS)
            .height(222.dp * ringS)
            .pointerInput(selectedIndex, count) {
                detectDragGestures(
                    onDragStart = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                    },
                    onDragEnd = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                    },
                    onDragCancel = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                    },
                ) { change, dragAmount ->
                    change.consume()
                    dragAccumX += dragAmount.x
                    dragAccumY += dragAmount.y
                    if (abs(dragAccumX) >= flipThresholdPx && abs(dragAccumX) > abs(dragAccumY) * 1.25f) {
                        val dir = if (dragAccumX > 0f) -1 else 1
                        dragAccumX = 0f
                        dragAccumY = 0f
                        onRotateQueue(dir)
                    } else if (dragAccumY <= -stepThresholdPx) {
                        dragAccumX = 0f
                        dragAccumY = 0f
                        onChangeIndex((selectedIndex + 1) % count)
                    } else if (dragAccumY >= stepThresholdPx) {
                        dragAccumX = 0f
                        dragAccumY = 0f
                        onChangeIndex((selectedIndex + count - 1) % count)
                    }
                }
            }
            .testTag("battle_3d_carousel"),
    ) {
        // Translucent 3D tilted ellipse guide arc + sleek Grandia Xtreme chrome selection bracket
        Canvas(
            modifier = Modifier
                .width(142.dp * ringS)
                .height(212.dp * ringS)
                .align(Alignment.CenterStart),
        ) {
            val rx = size.width * 0.27f
            val ry = size.height * 0.42f
            val cx = size.width * 0.48f
            val cy = size.height * 0.50f

            // Glowing vertical ellipse ring clearly showing front & back queue slots
            drawOval(
                brush = Brush.verticalGradient(
                    listOf(
                        Color(0xFF4268FF).copy(alpha = 0.12f),
                        Color(0xFF66D8FF).copy(alpha = 0.50f),
                        Color(0xFF4268FF).copy(alpha = 0.12f),
                    ),
                ),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = (6.dp * ringS).toPx()),
            )
            drawOval(
                color = Color(0xFFBDF0FF).copy(alpha = 0.72f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = (1.6.dp * ringS).toPx()),
            )

            // Chrome angular pointer bracket curving from front icon inward toward the action ribbon
            val bracketPath = Path().apply {
                moveTo(cx + rx + (11.dp * ringS).toPx(), cy - (28.dp * ringS).toPx())
                lineTo(cx + rx + (26.dp * ringS).toPx(), cy - (16.dp * ringS).toPx())
                lineTo(cx + rx + (26.dp * ringS).toPx(), cy + (16.dp * ringS).toPx())
                lineTo(cx + rx + (11.dp * ringS).toPx(), cy + (28.dp * ringS).toPx())
            }
            drawPath(bracketPath, GrandiaMetalDark.copy(alpha = 0.9f), style = Stroke(width = (5.dp * ringS).toPx(), cap = StrokeCap.Round))
            drawPath(bracketPath, GrandiaMetalLight.copy(alpha = 0.95f), style = Stroke(width = (2.dp * ringS).toPx(), cap = StrokeCap.Round))

            // Classic Grandia golden yellow triangle pointer on the outer edge of the active emblem
            val tri = Path().apply {
                moveTo(cx + rx - (48.dp * ringS).toPx(), cy - (8.dp * ringS).toPx())
                lineTo(cx + rx - (33.dp * ringS).toPx(), cy)
                lineTo(cx + rx - (48.dp * ringS).toPx(), cy + (8.dp * ringS).toPx())
                close()
            }
            drawPath(tri, Color(0xFFFFE53B))
            drawPath(tri, Color(0xFF7D3200), style = Stroke(width = (1.2.dp * ringS).toPx()))

            val backTri = Path().apply {
                moveTo(cx - rx - (4.dp * ringS).toPx(), cy - (5.dp * ringS).toPx())
                lineTo(cx - rx - (10.dp * ringS).toPx(), cy)
                lineTo(cx - rx - (4.dp * ringS).toPx(), cy + (5.dp * ringS).toPx())
            }
            drawPath(backTri, Color(0xFF9DF0FF).copy(alpha = 0.58f), style = Stroke(width = (1.6.dp * ringS).toPx(), cap = StrokeCap.Round))
        }

        // Sleek translucent horizontal ribbon extending rightward from the active icon
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 114.dp * ringS, y = 0.dp)
                .heightIn(min = (44.dp * ringS.coerceAtLeast(0.68f)))
                .widthIn(min = (148.dp * ringS).coerceAtLeast(68.dp), max = 166.dp * ringS)
                .clickable(enabled = selectedEnabled) { onConfirm(selectedOption) }
                .semantics { contentDescription = selectedLabel },
            contentAlignment = Alignment.CenterStart,
        ) {
            val ribbonShape = CutCornerShape(topStart = 2.dp * ringS, bottomStart = 2.dp * ringS)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xCC121A26), selectedAccent.copy(alpha = 0.24f), Color.Transparent),
                        ),
                        shape = ribbonShape,
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(GrandiaMetalLight.copy(alpha = 0.85f), selectedAccent.copy(alpha = 0.55f), Color.Transparent),
                        ),
                        shape = ribbonShape,
                    )
                    .padding(start = 10.dp * ringS, end = 12.dp * ringS, top = 5.dp * ringS.coerceAtLeast(0.6f), bottom = 5.dp * ringS.coerceAtLeast(0.6f)),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (16f * ringS).coerceIn(9.5f, 16.5f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = (0.5f * ringS).sp,
                    ),
                    color = if (selectedEnabled) ParchmentWhite else AshMuted.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Orbiting 3D circular glossy command emblems following the true ellipse curve
        options.forEachIndexed { idx, opt ->
            val rawRel = idx - animatedOrbitStep
            val thetaRad = rawRel * (2.0 * PI / count.toDouble())
            val cosT = cos(thetaRad).toFloat()
            val sinT = sin(thetaRad).toFloat()
            val isCenter = idx == selectedIndex

            val hitSize = (48f * ringS.coerceAtLeast(0.54f)).dp
            val px = ((68f + cosT * 38f) * ringS).dp - (hitSize / 2f)
            val py = ((111f + sinT * 82f) * ringS).dp - (hitSize / 2f)
            val depth01 = (cosT + 1f) * 0.5f
            val optScale = if (isCenter) 1.12f else (0.66f + depth01 * 0.28f)
            val optAlpha = if (isCenter) 1f else (0.42f + depth01 * 0.46f).coerceIn(0.38f, 0.90f)
            val optEnabled = opt != BattleCarouselOption.BAG || potions > 0
            val optAccent = if (opt == BattleCarouselOption.CRITICAL && enemyCharging) BloodBright else opt.accent
            val emblemDp = (if (isCenter) 42f else 36f).dp * ringS.coerceAtLeast(0.54f)
            val iconDp = (if (isCenter) 22f else 18f).dp * ringS.coerceAtLeast(0.54f)

            Box(
                modifier = Modifier
                    .zIndex(if (isCenter) 12f else 5f + cosT * 3f)
                    .offset { IntOffset(px.roundToPx(), py.roundToPx()) }
                    .size(hitSize)
                    .graphicsLayer {
                        scaleX = optScale
                        scaleY = optScale
                        alpha = if (optEnabled) optAlpha else optAlpha * 0.55f
                    }
                    .clip(CircleShape)
                    .clickable {
                        if (isCenter) {
                            if (optEnabled) onConfirm(opt)
                        } else {
                            onChangeIndex(idx)
                        }
                    }
                    .testTag(opt.testTag)
                    .semantics { contentDescription = opt.label },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(emblemDp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    if (isCenter) optAccent.copy(alpha = 0.42f) else Color(0xFF283444),
                                    Color(0xFF101824),
                                ),
                            ),
                        )
                        .border(
                            width = (if (isCenter) 2.2.dp else 1.2.dp) * ringS.coerceAtLeast(0.6f),
                            color = if (isCenter) GrandiaMetalLight else optAccent.copy(alpha = 0.72f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = opt.icon,
                        contentDescription = null,
                        tint = if (optEnabled) optAccent else AshMuted.copy(alpha = 0.5f),
                        modifier = Modifier.size(iconDp),
                    )
                }
            }
        }
    }
}

/**
 * Bottom-left horizontal Enemy HP plates styled in dark bevelled bronze/gold matching Grandia Xtreme.
 * Kept cleanly inside available width so it never overlaps the bottom-right circular IP wheel!
 */
@Composable
internal fun EnemyBottomRowPanel(
    battle: BattleHudInfo,
    selectingTarget: Boolean,
    isAreaTarget: Boolean,
    onEnemyTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    reservedEndPadding: androidx.compose.ui.unit.Dp = 176.dp,
    compact: Boolean = false,
) {
    val metrics = LocalGameUiMetrics.current
    val s = metrics.uiScale
    val fs = metrics.fontScale
    val group = battle.enemies
    if (group.isEmpty()) return

    val plateShape = CutCornerShape(topStart = 2.dp * s, topEnd = 7.dp * s, bottomEnd = 2.dp * s, bottomStart = 7.dp * s)

    Row(
        modifier = modifier
            .padding(end = reservedEndPadding)
            .testTag("battle_enemies_bottom_row"),
        horizontalArrangement = Arrangement.spacedBy(metrics.s(if (compact) 4.dp else 7.dp, min = 2.dp), Alignment.Start),
        verticalAlignment = Alignment.Bottom,
    ) {
        group.forEach { foe ->
            val isTargeted = selectingTarget && foe.alive && (isAreaTarget || foe.slotId == battle.selectedEnemySlotId)
            val isPassiveFocus = !selectingTarget && foe.alive && foe.slotId == battle.selectedEnemySlotId
            val hpFrac = when {
                !foe.alive -> 0f
                foe.hpKnown -> (foe.hp.toFloat() / foe.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                else -> 1f
            }
            val hpText = when {
                !foe.alive -> "Abatido"
                foe.hpKnown -> "${foe.hp}/${foe.maxHp}"
                else -> "???"
            }
            val borderBrush = when {
                !foe.alive -> Brush.verticalGradient(listOf(Color(0xFF3E454E), Color(0xFF232830)))
                isTargeted && isAreaTarget -> Brush.verticalGradient(listOf(Color(0xFFFFB4B4), BloodBright))
                isTargeted -> Brush.verticalGradient(listOf(Color(0xFFC2FAFF), GamepadFocusCyan))
                foe.ip.inActZone -> Brush.verticalGradient(listOf(GrandiaActOrange, GrandiaActRed))
                isPassiveFocus -> Brush.verticalGradient(listOf(GrandiaGoldBright, GrandiaGoldDark))
                else -> Brush.verticalGradient(listOf(GrandiaGoldMid.copy(alpha = 0.72f), GrandiaGoldDark.copy(alpha = 0.72f)))
            }
            val liftDp by animateDpAsState(
                targetValue = if (isTargeted) (-5).dp * s else 0.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "enemy_target_lift",
            )

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(min = metrics.s(if (compact) 68.dp else 112.dp, min = 48.dp), max = 188.dp)
                    .heightIn(min = metrics.s(46.dp, min = 30.dp))
                    .offset(y = liftDp)
                    .alpha(if (!foe.alive) 0.42f else if (selectingTarget && !isTargeted) 0.62f else 0.94f)
                    .clip(plateShape)
                    .background(borderBrush)
                    .padding((if (isTargeted) 2.2.dp else 1.4.dp) * s.coerceAtLeast(0.65f))
                    .clip(plateShape)
                    .background(
                        Brush.verticalGradient(
                            if (isTargeted) listOf(Color(0xFF2A181D), Color(0xFF140D12))
                            else listOf(Color(0xFF1E222A), Color(0xFF0D1016)),
                        ),
                    )
                    .clickable(enabled = foe.alive) { onEnemyTap(foe.slotId) }
                    .testTag("battle_target_slot_${foe.slotId}")
                    .semantics {
                        contentDescription = buildString {
                            append(foe.name)
                            append(", ")
                            append(hpText)
                            if (isTargeted && isAreaTarget) append(", atingido em área")
                            else if (isTargeted) append(", alvo selecionado")
                        }
                    },
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = metrics.s(8.dp, min = 4.dp),
                        vertical = metrics.s(5.dp, min = 2.5.dp),
                    ),
                    verticalArrangement = Arrangement.spacedBy(metrics.s(3.dp, min = 1.5.dp)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            ElementSymbolIcon(element = foe.element, size = metrics.s(11.dp, min = 8.dp))
                            Text(
                                text = if (foe.isBossCore) "${foe.name} ★" else foe.name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (10f * fs).coerceIn(6.8f, 10.8f).sp,
                                    fontWeight = if (isTargeted || isPassiveFocus) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (foe.alive) ParchmentWhite else AshMuted.copy(alpha = 0.5f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        when {
                            isTargeted && isAreaTarget -> TargetTagPill("ÁREA", BloodBright)
                            isTargeted -> TargetTagPill("ALVO", GamepadFocusCyan)
                            foe.stunTurns > 0 && foe.alive -> TargetTagPill("ATORD", Color(0xFFFFD84D))
                            foe.isMissStunned && foe.alive -> TargetTagPill("EXPOS", Color(0xFFFFB84D))
                            foe.ip.inActZone && foe.alive -> TargetTagPill("ACT!", BloodBright)
                        }
                    }

                    BattleStatBar(
                        fraction = hpFrac,
                        fill = when {
                            !foe.alive -> StoneSurfaceHigh
                            foe.isBossCore -> Color(0xFFA6F24B)
                            foe.hpKnown -> BloodBright
                            else -> Color(0xFF454C59)
                        },
                        heightDp = (5f * s).roundToInt().coerceIn(3, 6),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Nv.${foe.level}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (8.5f * fs).coerceIn(6.0f, 9.2f).sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = AmberGold,
                                maxLines = 1,
                            )
                            if (!metrics.isUltraCompact) {
                                Text("Frq:", style = MaterialTheme.typography.labelSmall.copy(fontSize = (7.8f * fs).coerceIn(5.8f, 8.5f).sp), color = AshMuted, maxLines = 1)
                            }
                            ElementSymbolIcon(element = foe.weakness, size = metrics.s(10.dp, min = 7.dp))
                        }
                        Text(
                            text = hpText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (9.5f * fs).coerceIn(6.4f, 10.2f).sp,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                            ),
                            color = if (foe.hpKnown && foe.alive) GrandiaHpNum else AshMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetTagPill(text: String, color: Color) {
    val metrics = LocalGameUiMetrics.current
    Surface(
        color = color.copy(alpha = 0.22f),
        shape = RoundedCornerShape(metrics.corner(4.dp)),
        border = BorderStroke(0.8.dp, color),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = (7.5f * metrics.fontScale).coerceIn(5.5f, 8.2f).sp,
                fontWeight = FontWeight.ExtraBold,
            ),
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = metrics.s(4.dp, min = 2.dp), vertical = 0.5.dp),
        )
    }
}

/**
 * Expandable Battle Skill Picker with tabs (SP | MP 1 | MP 2 | MP 3).
 * Locked skills stay visible in gray with their exact unlock requirements.
 */
@Composable
internal fun ExpandableBattleSkillPanel(
    stats: PlayerStats,
    infiniteMpSp: Boolean,
    enemyCharging: Boolean,
    activeTab: BattleSkillTab,
    focusedSkillIdx: Int,
    onChangeTab: (BattleSkillTab) -> Unit,
    onPickSkill: (SkillDef) -> Unit,
    onBack: () -> Unit,
    isLinaTurn: Boolean = false,
    linaStats: PlayerStats = stats,
    isRafahTurn: Boolean = false,
    rafahStats: PlayerStats = stats,
    modifier: Modifier = Modifier,
    maxPanelWidthDp: androidx.compose.ui.unit.Dp = 418.dp,
    maxPanelHeightDp: androidx.compose.ui.unit.Dp = 246.dp,
    compactPanel: Boolean = false,
) {
    val activeStats = when {
        isRafahTurn -> rafahStats
        isLinaTurn -> linaStats
        else -> stats
    }
    val tabSkills = remember(activeTab, isLinaTurn, isRafahTurn) {
        when (activeTab) {
            BattleSkillTab.SP -> when {
                isRafahTurn -> RpgCatalog.rafahSkills
                isLinaTurn -> RpgCatalog.linaSkills
                else -> RpgCatalog.spSkills
            }
            BattleSkillTab.MP1 -> RpgCatalog.mpSkills.filter { it.grade == 1 }
            BattleSkillTab.MP2 -> RpgCatalog.mpSkills.filter { it.grade == 2 }
            BattleSkillTab.MP3 -> RpgCatalog.mpSkills.filter { it.grade == 3 }
        }
    }
    val isSp = activeTab.resource == SkillResource.SP
    val pool = if (isSp) activeStats.fury else activeStats.mp
    val resLabel = if (isSp) "SP" else "MP"
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    LaunchedEffect(focusedSkillIdx, activeTab) {
        if (focusedSkillIdx >= 0) {
            val rowPx = with(density) { 64.dp.roundToPx() }
            scrollState.animateScrollTo((focusedSkillIdx * rowPx - rowPx).coerceAtLeast(0))
        }
    }

    val metrics = LocalGameUiMetrics.current
    val tabH = metrics.buttonHeight
    Surface(
        color = IronDark.copy(alpha = 0.95f),
        shape = RoundedCornerShape(metrics.corner(14.dp)),
        border = BorderStroke(1.5.dp, GrandiaGoldMid.copy(alpha = 0.85f)),
        shadowElevation = 14.dp,
        modifier = modifier
            .fillMaxWidth(if (compactPanel) 0.96f else 0.92f)
            .widthIn(max = maxPanelWidthDp)
            .heightIn(max = maxPanelHeightDp)
            .testTag("battle_skill_picker_panel"),
    ) {
        Column(
            modifier = Modifier.padding(metrics.s(10.dp, min = 5.dp)),
            verticalArrangement = Arrangement.spacedBy(metrics.s(7.dp, min = 4.dp)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onBack,
                    color = BarkSurface,
                    shape = RoundedCornerShape(metrics.corner(8.dp)),
                    border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .heightIn(min = tabH)
                        .widthIn(min = tabH)
                        .testTag("battle_skill_picker_back")
                        .semantics { contentDescription = "Voltar" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = ParchmentWhite,
                            modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)),
                        )
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(4.dp, min = 2.dp)),
                ) {
                    BattleSkillTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Surface(
                            onClick = { onChangeTab(tab) },
                            color = if (selected) tab.accent.copy(alpha = 0.24f) else ObsidianVoid.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(metrics.corner(8.dp)),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) tab.accent else MistOutline.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = tabH)
                                .testTag("battle_skill_tab_${tab.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = metrics.s(4.dp, min = 2.dp))) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        fontSize = metrics.sp(10.5f, min = 7.5f, max = 11.5f),
                                    ),
                                    color = if (selected) tab.accent else AshMuted,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        isRafahTurn && isSp -> "Rafah · Machado Esmeralda / Garras (SP)"
                        isRafahTurn -> "Rafah · Magias ${activeTab.label}"
                        isLinaTurn && isSp -> "Lina · Tesoura Gigante (SP)"
                        isLinaTurn -> "Lina · Magias ${activeTab.label}"
                        isSp -> "Técnicas de Arma"
                        else -> "Magias ${activeTab.label}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = metrics.sp(9.5f, min = 7.0f, max = 10.5f)),
                    color = when {
                        isRafahTurn -> Color(0xFF6AFFB8)
                        isLinaTurn -> Color(0xFFFFA8B8)
                        else -> AshMuted
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (infiniteMpSp) "∞ $resLabel" else "$pool $resLabel",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (infiniteMpSp) StealthEmerald else activeTab.accent,
                    maxLines = 1,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
            ) {
                tabSkills.forEachIndexed { idx, skill ->
                    val skillIsSp = skill.resource == SkillResource.SP
                    val skillPool = if (skillIsSp) activeStats.fury else activeStats.mp
                    val skillResLabel = if (skillIsSp) "SP" else "MP"
                    val unlocked = RpgCatalog.isSkillUnlocked(skill, activeStats)
                    val affordable = unlocked && (infiniteMpSp || skillPool >= skill.cost)
                    val isFocused = focusedSkillIdx == idx
                    val stars = activeStats.starsOf(skill)
                    val isArea = RpgCatalog.isAreaSkill(skill)
                    val isSelf = RpgCatalog.isSelfSkill(skill)
                    val cancelReady = skillIsSp && skill.canCancel && enemyCharging && affordable

                    val borderCol = when {
                        isFocused -> GamepadFocusCyan
                        !unlocked -> MistOutline.copy(alpha = 0.25f)
                        cancelReady -> BloodBright
                        affordable -> activeTab.accent.copy(alpha = 0.65f)
                        else -> MistOutline.copy(alpha = 0.35f)
                    }
                    val bgColor = when {
                        !unlocked -> ObsidianVoid.copy(alpha = 0.45f)
                        affordable -> BarkSurface.copy(alpha = 0.96f)
                        else -> ObsidianVoid.copy(alpha = 0.62f)
                    }
                    val skillShape = RoundedCornerShape(metrics.corner(10.dp))

                    Surface(
                        onClick = { if (affordable) onPickSkill(skill) },
                        enabled = affordable,
                        color = bgColor,
                        shape = skillShape,
                        border = BorderStroke(
                            width = if (isFocused) 2.2.dp else if (cancelReady) 1.6.dp else 1.dp,
                            color = borderCol,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = metrics.buttonHeight)
                            .alpha(if (unlocked) 1f else 0.72f)
                            .gamepadFocusHighlight(isFocused, skillShape, GamepadFocusCyan, scaleWhenFocused = 1.015f)
                            .testTag("battle_skill_${skill.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = metrics.s(10.dp, min = 6.dp),
                                vertical = metrics.s(6.dp, min = 3.dp),
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(metrics.s(8.dp, min = 4.dp)),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(metrics.s(2.dp, min = 1.dp)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
                                ) {
                                    if (!unlocked) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Bloqueada",
                                            tint = AshMuted.copy(alpha = 0.7f),
                                            modifier = Modifier.size(metrics.s(13.dp, min = 9.dp)),
                                        )
                                    } else {
                                        skill.requiredWeapon?.let { wpn ->
                                            WeaponRequirementIcon(
                                                weapon = wpn,
                                                size = metrics.s(13.dp, min = 9.dp),
                                                tint = if (affordable) AmberGold else AshMuted.copy(alpha = 0.45f),
                                            )
                                        }
                                        skill.elements.forEach { el ->
                                            ElementSymbolIcon(
                                                element = el,
                                                size = metrics.s(12.dp, min = 8.dp),
                                                tint = Color(el.colorHex).copy(alpha = if (affordable) 1f else 0.45f),
                                            )
                                        }
                                    }
                                    Text(
                                        text = skill.name,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            !unlocked -> AshMuted.copy(alpha = 0.75f)
                                            affordable -> ParchmentWhite
                                            else -> AshMuted.copy(alpha = 0.65f)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isArea) {
                                        TargetTagPill("ÁREA", if (unlocked) Color(0xFFFF9B54) else AshMuted.copy(alpha = 0.55f))
                                    } else if (skill.id == "lina_3" || skill.id == "lina_4") {
                                        TargetTagPill("GRUPO", if (unlocked) StealthEmerald else AshMuted.copy(alpha = 0.55f))
                                    } else if (isSelf) {
                                        TargetTagPill("BUFF", if (unlocked) StealthEmerald else AshMuted.copy(alpha = 0.55f))
                                    }
                                }

                                if (!unlocked) {
                                    Text(
                                        text = RpgCatalog.unlockRequirementText(skill, activeStats),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = metrics.sp(9.5f, min = 7.0f, max = 10.5f)),
                                        color = Color(0xFFE09F6B).copy(alpha = 0.85f),
                                        maxLines = 2,
                                    )
                                } else {
                                    val subFont = metrics.sp(9.0f, min = 6.8f, max = 10.0f)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                            repeat(RpgCatalog.MAX_STARS) { sIdx ->
                                                Icon(
                                                    imageVector = if (sIdx < stars) Icons.Default.Star else Icons.Default.StarBorder,
                                                    contentDescription = null,
                                                    tint = if (sIdx < stars) AmberGlow else AshMuted.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(metrics.s(10.dp, min = 7.dp)),
                                                )
                                            }
                                        }
                                        when {
                                            cancelReady -> Text("CANCEL!", style = MaterialTheme.typography.labelSmall.copy(fontSize = subFont, fontWeight = FontWeight.Bold), color = BloodBright)
                                            isSp && skill.canCancel -> Text("Cancela", style = MaterialTheme.typography.labelSmall.copy(fontSize = subFont), color = EmberCrimson)
                                            skill.id == "lina_3" -> Text("+35% ATQ Grupo", style = MaterialTheme.typography.labelSmall.copy(fontSize = subFont, fontWeight = FontWeight.Bold), color = StealthEmerald)
                                            skill.id == "lina_4" -> Text("Cura 20% Grupo", style = MaterialTheme.typography.labelSmall.copy(fontSize = subFont, fontWeight = FontWeight.Bold), color = StealthEmerald)
                                            skill.buffType != null -> {
                                                val bText = when (skill.buffType) {
                                                    BuffType.ATK_UP -> "+ATQ"
                                                    BuffType.DEF_UP -> "+DEF"
                                                    BuffType.SPD_UP -> "+VEL"
                                                    BuffType.HEAL -> "Cura +${skill.healHp}"
                                                }
                                                Text(bText, style = MaterialTheme.typography.labelSmall.copy(fontSize = subFont, fontWeight = FontWeight.Bold), color = StealthEmerald)
                                            }
                                            skill.healHp > 0 -> Text("+${skill.healHp} PV", style = MaterialTheme.typography.labelSmall.copy(fontSize = subFont), color = StealthEmerald)
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "${skill.cost} $skillResLabel",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    !unlocked -> AshMuted.copy(alpha = 0.45f)
                                    affordable -> if (isLinaTurn || isRafahTurn) {
                                        if (skillIsSp) AmberGold else ManaSlateBlue
                                    } else activeTab.accent
                                    else -> BloodBright.copy(alpha = 0.72f)
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TargetSelectionBanner(
    actionLabel: String,
    isArea: Boolean,
    targetName: String,
    livingCount: Int,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalGameUiMetrics.current
    val accent = if (isArea) BloodBright else Color(0xFF56E2FF)
    val btnH = metrics.buttonHeight
    Surface(
        color = IronDark.copy(alpha = 0.92f),
        shape = RoundedCornerShape(metrics.corner(12.dp)),
        border = BorderStroke(1.5.dp, accent),
        shadowElevation = 10.dp,
        modifier = modifier.testTag("battle_target_confirm_bar"),
    ) {
        if (metrics.isUltraNarrowW) {
            Column(
                modifier = Modifier.padding(
                    horizontal = metrics.s(10.dp, min = 6.dp),
                    vertical = metrics.s(6.dp, min = 4.dp),
                ),
                verticalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (isArea) "Todos ($livingCount)" else targetName, style = MaterialTheme.typography.labelSmall, color = ParchmentWhite.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp))) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(metrics.corner(10.dp)),
                        border = BorderStroke(1.dp, MistOutline),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).heightIn(min = btnH).testTag("battle_target_cancel_button"),
                    ) {
                        Text("Voltar", style = MaterialTheme.typography.labelMedium, color = ParchmentWhite, maxLines = 1)
                    }
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(metrics.corner(10.dp)),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = IronDark),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).heightIn(min = btnH).testTag("battle_target_confirm_button"),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(metrics.s(15.dp, min = 11.dp)))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (isArea) "Lançar" else "Atacar", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(
                    horizontal = metrics.s(12.dp, min = 7.dp),
                    vertical = metrics.s(7.dp, min = 4.dp),
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.s(10.dp, min = 5.dp)),
            ) {
                Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isArea) "Todos ($livingCount)" else targetName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentWhite.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(metrics.corner(10.dp)),
                    border = BorderStroke(1.dp, MistOutline),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = metrics.s(12.dp, min = 7.dp), vertical = 2.dp),
                    modifier = Modifier.heightIn(min = btnH).testTag("battle_target_cancel_button"),
                ) {
                    Text("Voltar", style = MaterialTheme.typography.labelMedium, color = ParchmentWhite, maxLines = 1)
                }
                Button(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(metrics.corner(10.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = IronDark),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = metrics.s(12.dp, min = 7.dp), vertical = 2.dp),
                    modifier = Modifier.heightIn(min = btnH).testTag("battle_target_confirm_button"),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(metrics.s(16.dp, min = 12.dp)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isArea) "Lançar" else "Atacar",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun BattleBuffChipsRow(buffs: BuffState, modifier: Modifier = Modifier) {
    if (!buffs.anyActive) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (buffs.atkTurns > 0) BattleBuffPill("ATQ+${buffs.atkTurns}", Color(0xFFFF7A3D))
        if (buffs.defTurns > 0) BattleBuffPill("DEF+${buffs.defTurns}", AmberGlow)
        if (buffs.spdTurns > 0) BattleBuffPill("VEL+${buffs.spdTurns}", Color(0xFF4BE8B5))
    }
}

@Composable
private fun BattleBuffPill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.22f),
        shape = RoundedCornerShape(3.dp),
        border = BorderStroke(0.7.dp, color.copy(alpha = 0.85f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
        )
    }
}

@Composable
internal fun BattleStatBar(fraction: Float, fill: Color, heightDp: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(StoneSurfaceHigh),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(fill),
        )
    }
}
