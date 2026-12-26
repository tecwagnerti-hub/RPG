package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.input.GamepadNavEvent
import com.example.game.world.BattleAction
import com.example.game.world.BattleFlowState
import com.example.game.world.GroundDropHudTag
import com.example.game.world.BattleHudInfo
import com.example.game.world.BattleTransitionPhase
import com.example.game.world.BuffState
import com.example.game.world.BuffType
import com.example.game.world.GamePhase
import com.example.game.world.HudSnapshot
import com.example.game.world.IP_COM_POINT
import com.example.game.world.InitiativeType
import com.example.game.world.InputDeviceMode
import com.example.game.world.PartyActor
import com.example.game.world.PlayerStats
import com.example.game.world.RpgCatalog
import com.example.game.world.SkillDef
import com.example.game.world.SkillResource
import com.example.game.world.StickSize
import com.example.game.world.WorldZone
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    glSurfaceContent: @Composable () -> Unit,
    onExitApp: () -> Unit = {},
) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val menuReady by viewModel.menuReady.collectAsStateWithLifecycle()
    val rendererLoadProgress by viewModel.rendererLoadProgress.collectAsStateWithLifecycle()
    val rendererAssetsReady by viewModel.rendererAssetsReady.collectAsStateWithLifecycle()
    val optionsMenuOpen by viewModel.optionsMenuOpen.collectAsStateWithLifecycle()
    val exitDialogOpen by viewModel.exitDialogOpen.collectAsStateWithLifecycle()
    val debugUnlocked by viewModel.debugUnlocked.collectAsStateWithLifecycle()
    val debugMenuOpen by viewModel.debugMenuOpen.collectAsStateWithLifecycle()
    val saveSlots by viewModel.saveSlots.collectAsStateWithLifecycle()
    val savePickerMode by viewModel.savePickerMode.collectAsStateWithLifecycle()
    val requestedMenuTab by viewModel.requestedMenuTab.collectAsStateWithLifecycle()
    val showGamepadHints = hud.joystickConnected || hud.inputMode == InputDeviceMode.GAMEPAD
    val baseLayerHasFocus = !exitDialogOpen && !optionsMenuOpen && savePickerMode == null && !(debugUnlocked && debugMenuOpen)

    // Periodic tick drives smooth hold-repeat when holding Left Stick / D-pad in menus
    LaunchedEffect(hud.phase, optionsMenuOpen, savePickerMode, debugMenuOpen) {
        if (optionsMenuOpen || savePickerMode != null || debugMenuOpen || hud.phase != GamePhase.EXPLORE) {
            while (true) {
                viewModel.inputController.tickNavRepeat()
                delay(55L)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        val metrics = remember(maxWidth, maxHeight) {
            GameUiMetrics.fromConstraints(maxWidth, maxHeight)
        }
        val scaledTypography = rememberScaledTypography(metrics)
        CompositionLocalProvider(LocalGameUiMetrics provides metrics) {
            MaterialTheme(
                colorScheme = MaterialTheme.colorScheme,
                shapes = MaterialTheme.shapes,
                typography = scaledTypography,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
        val blurRadius = (hud.battleBlurFactor.coerceIn(0f, 1f) * 16f).dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (hud.battleBlurFactor > 0.02f) Modifier.blur(blurRadius) else Modifier),
        ) {
            glSurfaceContent()
        }

        // Swipe camera drag + direct tap-to-collect layer during exploration
        if (hud.phase == GamePhase.EXPLORE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            if (size.width > 0 && size.height > 0) {
                                viewModel.onExploreTap(
                                    (offset.x / size.width.toFloat()).coerceIn(0f, 1f),
                                    (offset.y / size.height.toFloat()).coerceIn(0f, 1f),
                                )
                            }
                        }
                    }
                    .pointerInput(settings.cameraSensitivity, settings.invertCameraX) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val sign = if (settings.invertCameraX) 1f else -1f
                            viewModel.addTouchCameraDrag(sign * dragAmount.x * 0.0058f * settings.cameraSensitivity)
                        }
                    },
            )
        }

        // Flashback warm sepia tint + vignette during beach opening flashback
        if (hud.storyFlashbackSepia > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF5D4322).copy(alpha = hud.storyFlashbackSepia * 0.44f))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                ObsidianVoid.copy(alpha = hud.storyFlashbackSepia * 0.62f),
                            ),
                        ),
                    ),
            )
        }

        // Red vignette damage flash
        if (hud.damageFlashAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, BloodBright.copy(alpha = hud.damageFlashAlpha * 0.65f)),
                        ),
                    ),
            )
        }

        when (hud.phase) {
            GamePhase.TITLE -> TitleMenuFlow(
                hud = hud,
                menuReady = menuReady,
                rendererProgress = rendererLoadProgress,
                rendererReady = rendererAssetsReady,
                gamepadEvents = viewModel.gamepadEvents,
                navEnabled = baseLayerHasFocus && menuReady,
                onMenuReady = viewModel::markMenuReady,
                onStartStory = viewModel::startStory,
                onOpenSaves = viewModel::openLoadPicker,
                onOpenOptions = viewModel::openOptions,
                onPlaySelect = viewModel::playUiSelect,
            )
            GamePhase.EXPLORE -> ExploreHudOverlay(
                hud = hud,
                stickSize = settings.stickSize,
                showFps = settings.showFps,
                onStickChange = viewModel::setTouchStick,
                onCameraNudge = viewModel::nudgeCamera,
                onPrimaryAction = viewModel::primaryAction,
                onTapDrop = viewModel::onExploreTap,
                onPause = viewModel::togglePause,
            )
            GamePhase.CUTSCENE -> {
                if (hud.isOpeningCutscene) {
                    OpeningStoryOverlay(
                        hud = hud,
                        gamepadEvents = viewModel.gamepadEvents,
                        navEnabled = baseLayerHasFocus,
                        showGamepadHints = showGamepadHints,
                        onSkip = viewModel::skipOpeningCutscene,
                    )
                } else {
                    CutsceneOverlay(
                        hud = hud,
                        gamepadEvents = viewModel.gamepadEvents,
                        navEnabled = baseLayerHasFocus,
                        showGamepadHints = showGamepadHints,
                        onDismissDialogue = viewModel::advanceDialogue,
                        onContinueExploring = viewModel::dismissDoorThreshold,
                        onEnterGrotto = viewModel::enterGrotto,
                        onRestart = viewModel::restartGame,
                    )
                }
            }
            GamePhase.BATTLE_INTRO, GamePhase.BATTLE -> {
                val victoryRes = hud.battle?.victoryResult
                if (hud.battle?.flowState == BattleFlowState.OUTCOME_WIN && victoryRes != null) {
                    BattleVictoryOverlay(
                        result = victoryRes,
                        gamepadEvents = viewModel.gamepadEvents,
                        navEnabled = baseLayerHasFocus,
                        showGamepadHints = showGamepadHints,
                        onContinue = viewModel::confirmBattleVictory,
                    )
                } else {
                    GrandiaBattleOverlay(
                        hud = hud,
                        gamepadEvents = viewModel.gamepadEvents,
                        navEnabled = baseLayerHasFocus,
                        showGamepadHints = showGamepadHints,
                        onAction = viewModel::selectBattleAction,
                        onSkill = viewModel::selectBattleSkill,
                        onSelectTarget = viewModel::selectBattleTarget,
                        onCycleTarget = viewModel::cycleBattleTarget,
                        onToggleAuto = viewModel::toggleAutoBattle,
                        onPause = viewModel::togglePause,
                        onPlaySelect = viewModel::playUiSelect,
                    )
                }
            }
            GamePhase.PAUSED -> GameMenuOverlay(
                hud = hud,
                gamepadEvents = viewModel.gamepadEvents,
                navEnabled = baseLayerHasFocus,
                initialTab = requestedMenuTab,
                onInitialTabConsumed = viewModel::consumeRequestedMenuTab,
                onResume = viewModel::togglePause,
                onRestart = viewModel::restartGame,
                onUseConsumable = viewModel::useConsumable,
                onUseSkill = viewModel::useSkillInMenu,
                onEquipGear = viewModel::equipGear,
                onOpenSaveSlots = viewModel::openSavePicker,
                onOpenOptions = viewModel::openOptions,
                onPlaySelect = viewModel::playUiSelect,
            )
            GamePhase.VICTORY -> EndOverlay(
                victory = true,
                level = hud.stats.level,
                gamepadEvents = viewModel.gamepadEvents,
                navEnabled = baseLayerHasFocus,
                showGamepadHints = showGamepadHints,
                onRestart = viewModel::restartGame,
            )
            GamePhase.DEFEAT -> EndOverlay(
                victory = false,
                level = hud.stats.level,
                gamepadEvents = viewModel.gamepadEvents,
                navEnabled = baseLayerHasFocus,
                showGamepadHints = showGamepadHints,
                onRestart = viewModel::restartGame,
            )
        }

        // Functional Town Shops & Inns
        hud.shopState?.let { shop ->
            ShopOverlay(
                shop = shop,
                hud = hud,
                onBuy = viewModel::shopBuyItem,
                onSellEquip = viewModel::shopSellEquip,
                onSellDrop = viewModel::shopSellDrop,
                onClose = viewModel::closeShop,
            )
        }
        hud.innState?.let { inn ->
            InnOverlay(
                inn = inn,
                coins = hud.stats.coins,
                onConfirmRest = viewModel::confirmInnRest,
                onClose = viewModel::closeInn,
            )
        }

        // Opening story fade-to-black curtain
        if (hud.storyFadeAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = hud.storyFadeAlpha.coerceIn(0f, 1f))),
            )
        }

        // Optional lightweight FPS indicator
        if (settings.showFps && hud.phase != GamePhase.TITLE) {
            Surface(
                color = ObsidianVoid.copy(alpha = 0.68f),
                shape = RoundedCornerShape(metrics.corner(6.dp)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = metrics.s(6.dp, min = 2.dp)),
            ) {
                Text(
                    text = "${hud.fpsEstimate} FPS • ${(settings.renderScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = StealthEmerald,
                    maxLines = 1,
                    modifier = Modifier.padding(
                        horizontal = metrics.s(8.dp, min = 4.dp),
                        vertical = metrics.s(2.dp, min = 1.dp),
                    ),
                )
            }
        }

        // Marvel vs Capcom style Super Flash freeze-frame cut-in overlay
        hud.superCutIn?.let { cutIn ->
            SuperCutInOverlay(cutIn = cutIn)
        }

        // Cinematic Freeze -> Blur -> Shatter/Dissolve transition overlay
        if (hud.battleTransitionPhase != BattleTransitionPhase.NONE || hud.battleTransitionAlpha > 0.01f) {
            BattleShatterTransitionOverlay(
                phase = hud.battleTransitionPhase,
                alpha = hud.battleTransitionAlpha.coerceIn(0f, 1f),
                blurFactor = hud.battleBlurFactor.coerceIn(0f, 1f),
                shatterProgress = hud.battleShatterProgress.coerceIn(0f, 1.4f),
                label = hud.battleTransitionLabel,
            )
        }

        // 3-Slot Save / Load Picker Overlay
        val activePicker = savePickerMode
        if (activePicker != null) {
            SaveSlotsDialog(
                mode = activePicker,
                slots = saveSlots,
                gamepadEvents = if (!optionsMenuOpen) viewModel.gamepadEvents else null,
                showGamepadHints = showGamepadHints,
                onSelectSlot = { slot ->
                    if (activePicker == SavePickerMode.SAVE) viewModel.saveToSlot(slot)
                    else viewModel.loadFromSlot(slot)
                },
                onDeleteSlot = viewModel::deleteSaveSlot,
                onDismiss = viewModel::closeSavePicker,
            )
        }

        // Dedicated Options Screen (accessible from Main Menu or Paused Menu)
        AnimatedVisibility(
            visible = optionsMenuOpen,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(200)),
        ) {
            OptionsScreen(
                settings = settings,
                gamepadEvents = viewModel.gamepadEvents,
                showGamepadHints = showGamepadHints,
                onUpdateSettings = viewModel::updateSettings,
                onSelectPreset = viewModel::applyGraphicsPreset,
                onDismiss = viewModel::closeOptions,
            )
        }

        // Secret Debug floating button & overlay (unlocked via Volume - + - - + -)
        if (debugUnlocked && !debugMenuOpen) {
            SecretDebugFab(
                phase = hud.phase,
                onClick = viewModel::openDebugMenu,
            )
        }
        if (debugUnlocked && debugMenuOpen) {
            LaunchedEffect(viewModel.gamepadEvents) {
                viewModel.gamepadEvents.collect { ev ->
                    if (ev == GamepadNavEvent.BACK || ev == GamepadNavEvent.START) {
                        viewModel.closeDebugMenu()
                    }
                }
            }
            DebugMenuOverlay(
                hud = hud,
                onSelectStage = viewModel::debugSelectStage,
                onTeleport = viewModel::debugTeleport,
                onKillAllMonsters = viewModel::debugKillAllMonsters,
                onRespawnMonsters = viewModel::debugRespawnMonsters,
                onWinBattle = viewModel::debugWinBattle,
                onGrantAllDrops = viewModel::debugGrantAllDrops,
                onMaxLevelSkills = viewModel::debugMaxLevelSkills,
                onLevelUp10 = viewModel::debugLevelUp10,
                onMonsterLevelUp10 = viewModel::debugMonsterLevelUp10,
                onResetMonsterLevel = viewModel::debugResetMonsterLevel,
                onToggleInfiniteMpSp = viewModel::debugToggleInfiniteMpSp,
                onRestoreAll = viewModel::debugRestoreAll,
                onOpenDoor = viewModel::debugOpenDoor,
                onSelectFieldLeader = viewModel::debugSetFieldLeader,
                onHideDebug = viewModel::hideDebugButton,
                onClose = viewModel::closeDebugMenu,
            )
        }

        // System Back Exit Confirmation Dialog
        AnimatedVisibility(
            visible = exitDialogOpen,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
        ) {
            ExitConfirmationDialog(
                inActiveGame = hud.phase != GamePhase.TITLE && hud.phase != GamePhase.VICTORY && hud.phase != GamePhase.DEFEAT,
                gamepadEvents = viewModel.gamepadEvents,
                onCancel = viewModel::dismissExitDialog,
                onConfirmExit = {
                    viewModel.confirmExitApp()
                    onExitApp()
                },
            )
        }
                }
            }
        }
    }
}

@Composable
private fun ExitConfirmationDialog(
    inActiveGame: Boolean,
    gamepadEvents: SharedFlow<GamepadNavEvent>,
    onCancel: () -> Unit,
    onConfirmExit: () -> Unit,
) {
    var selectedExit by remember { mutableStateOf(false) }

    LaunchedEffect(gamepadEvents) {
        gamepadEvents.collect { ev ->
            when (ev) {
                GamepadNavEvent.LEFT, GamepadNavEvent.RIGHT, GamepadNavEvent.UP, GamepadNavEvent.DOWN -> selectedExit = !selectedExit
                GamepadNavEvent.CONFIRM -> if (selectedExit) onConfirmExit() else onCancel()
                GamepadNavEvent.BACK -> onCancel()
                else -> {}
            }
        }
    }

    val metrics = LocalGameUiMetrics.current
    val corner = metrics.corner(16.dp)
    val btnCorner = metrics.corner(10.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.72f))
            .clickable(onClick = onCancel),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = IronDark.copy(alpha = 0.96f),
            shape = RoundedCornerShape(corner),
            border = androidx.compose.foundation.BorderStroke(1.25.dp, AmberGlow.copy(alpha = 0.75f)),
            modifier = Modifier
                .padding(horizontal = metrics.padH, vertical = metrics.padV)
                .widthIn(max = 380.dp)
                .fillMaxWidth(if (metrics.isUltraNarrowW || metrics.isPortrait) 0.94f else 0.86f)
                .clickable(enabled = false, onClick = {}),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = metrics.s(24.dp, min = 12.dp),
                        vertical = metrics.s(22.dp, min = 11.dp),
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(metrics.s(12.dp, min = 6.dp)),
            ) {
                Text(
                    text = "Fechar o jogo?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = AmberGlow,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (inActiveGame) {
                        "Deseja realmente fechar o jogo? Todo progresso que não foi salvo em um slot poderá ser perdido."
                    } else {
                        "Deseja realmente fechar o jogo?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE6E1D6),
                    textAlign = TextAlign.Center,
                )
                if (metrics.isUltraCompact && metrics.isPortrait) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = metrics.s(4.dp, min = 2.dp)),
                        verticalArrangement = Arrangement.spacedBy(metrics.gap),
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = metrics.s(12.dp, min = 6.dp), vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = metrics.buttonHeight)
                                .testTag("exit_dialog_cancel"),
                            shape = RoundedCornerShape(btnCorner),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (!selectedExit) 1.6.dp else 1.dp,
                                color = if (!selectedExit) AmberGlow else Color(0xFF7D786C),
                            ),
                        ) {
                            Text("Continuar", color = Color(0xFFF3EFE6), fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        Button(
                            onClick = onConfirmExit,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = metrics.s(12.dp, min = 6.dp), vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = metrics.buttonHeight)
                                .testTag("exit_dialog_confirm"),
                            shape = RoundedCornerShape(btnCorner),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF9E2A2B),
                                contentColor = Color.White,
                            ),
                        ) {
                            Text("Fechar", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = metrics.s(6.dp, min = 2.dp)),
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(12.dp, min = 6.dp)),
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = metrics.s(10.dp, min = 4.dp), vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = metrics.buttonHeight)
                                .testTag("exit_dialog_cancel"),
                            shape = RoundedCornerShape(btnCorner),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (!selectedExit) 1.6.dp else 1.dp,
                                color = if (!selectedExit) AmberGlow else Color(0xFF7D786C),
                            ),
                        ) {
                            Text("Continuar", color = Color(0xFFF3EFE6), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = onConfirmExit,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = metrics.s(10.dp, min = 4.dp), vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = metrics.buttonHeight)
                                .testTag("exit_dialog_confirm"),
                            shape = RoundedCornerShape(btnCorner),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF9E2A2B),
                                contentColor = Color.White,
                            ),
                        ) {
                            Text("Fechar", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleShatterTransitionOverlay(
    phase: BattleTransitionPhase,
    alpha: Float,
    blurFactor: Float,
    shatterProgress: Float,
    label: String,
) {
    val accent = when {
        label.contains("DRÍADE", ignoreCase = true) -> Color(0xFFA6F24B)
        label.contains("BATALHA", ignoreCase = true) -> BloodBright
        label.contains("GRUTA", ignoreCase = true) -> Color(0xFFC084FC)
        else -> AmberGlow
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Frosted haze tint complements hardware blur (and provides visible blur feel on API < 31)
        if (blurFactor > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ObsidianVoid.copy(alpha = blurFactor * 0.42f),
                                Color(0xFF0A0D12).copy(alpha = blurFactor * 0.78f),
                            ),
                        ),
                    ),
            )
        }

        // Fracturing glass/screen shards bursting outward & dissolving away
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            val rings = 2
            val sectors = 12
            val explode = shatterProgress.coerceIn(0f, 1.35f)
            val shardAlpha = when (phase) {
                BattleTransitionPhase.FREEZE -> (0.28f + shatterProgress * 2.2f).coerceIn(0f, 0.72f)
                BattleTransitionPhase.BLUR_SHATTER -> (0.94f - (explode - 0.1f) * 0.25f).coerceIn(0.28f, 0.96f)
                BattleTransitionPhase.REVEAL -> ((1.35f - explode) / 0.50f).coerceIn(0f, 1f) * 0.72f
                BattleTransitionPhase.NONE -> 0f
            }

            // Sharp central flash crack during hitstop FREEZE
            if (phase == BattleTransitionPhase.FREEZE || (phase == BattleTransitionPhase.BLUR_SHATTER && explode < 0.35f)) {
                val crackA = if (phase == BattleTransitionPhase.FREEZE) 0.92f else (1f - explode / 0.35f) * 0.75f
                for (i in 0 until 8) {
                    val ang = i * (Math.PI * 2.0 / 8.0) + (if (i % 2 == 0) 0.14 else -0.18)
                    val len = (w.coerceAtLeast(h)) * (0.22f + (i % 3) * 0.14f) * (0.55f + explode * 1.4f)
                    val ex = cx + (cos(ang) * len).toFloat()
                    val ey = cy + (sin(ang) * len).toFloat()
                    drawLine(
                        color = Color.White.copy(alpha = crackA * 0.9f),
                        start = Offset(cx, cy),
                        end = Offset(ex, ey),
                        strokeWidth = if (i % 2 == 0) 3.5f else 2f,
                    )
                }
            }

            // Faceted shatter shards radiating from center
            for (r in 0 until rings) {
                val rIn = if (r == 0) 0f else 0.34f
                val rOut = if (r == 0) 0.36f else 0.86f
                for (s in 0 until sectors) {
                    val idx = r * sectors + s
                    val a0 = (s.toFloat() / sectors) * (Math.PI.toFloat() * 2f) + r * 0.18f
                    val a1 = ((s + 1).toFloat() / sectors) * (Math.PI.toFloat() * 2f) + r * 0.18f
                    val midA = (a0 + a1) * 0.5f
                    val jitter = ((idx * 37) % 11 - 5) * 0.025f

                    val p0x = cx + cos(a0) * w * rIn
                    val p0y = cy + sin(a0) * h * rIn
                    val p1x = cx + cos(a1) * w * rIn
                    val p1y = cy + sin(a1) * h * rIn
                    val p2x = cx + cos(a1 + jitter) * w * (rOut + 0.08f)
                    val p2y = cy + sin(a1 + jitter) * h * (rOut + 0.08f)
                    val p3x = cx + cos(a0 - jitter) * w * (rOut + 0.05f)
                    val p3y = cy + sin(a0 - jitter) * h * (rOut + 0.05f)

                    val pivotX = (p0x + p1x + p2x + p3x) * 0.25f
                    val pivotY = (p0y + p1y + p2y + p3y) * 0.25f

                    val driftScale = size.minDimension * if (r == 0) 0.42f else 0.64f
                    val driftDist = (explode * explode) * driftScale * (0.75f + (idx % 4) * 0.14f)
                    val dx = cos(midA) * driftDist
                    val dy = sin(midA) * driftDist + explode * explode * (size.minDimension * 0.12f)
                    val rotDeg = explode * (if (idx % 2 == 0) 1f else -1f) * (22f + (idx % 5) * 9f)
                    val scale = (1f - explode * 0.34f).coerceIn(0.45f, 1.0f)

                    val path = Path().apply {
                        moveTo(p0x, p0y)
                        if (r > 0) lineTo(p1x, p1y)
                        lineTo(p2x, p2y)
                        lineTo(p3x, p3y)
                        close()
                    }

                    val shade = if (idx % 3 == 0) Color(0xFF141820) else if (idx % 3 == 1) Color(0xFF0A0D12) else Color(0xFF1B1F29)
                    withTransform({
                        translate(left = dx, top = dy)
                        scale(scaleX = scale, scaleY = scale, pivot = Offset(pivotX, pivotY))
                        rotate(degrees = rotDeg, pivot = Offset(pivotX, pivotY))
                    }) {
                        drawPath(path = path, color = shade.copy(alpha = shardAlpha))
                        drawPath(
                            path = path,
                            color = (if (phase == BattleTransitionPhase.FREEZE) Color.White else accent)
                                .copy(alpha = shardAlpha * 0.65f),
                            style = Stroke(width = if (phase == BattleTransitionPhase.FREEZE) 2.5f else 1.6f),
                        )
                    }
                }
            }
        }

        val metrics = LocalGameUiMetrics.current
        if (label.isNotEmpty() && alpha > 0.22f) {
            Surface(
                color = ObsidianVoid.copy(alpha = 0.88f * alpha),
                shape = RoundedCornerShape(metrics.corner(4.dp)),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, accent.copy(alpha = alpha)),
                modifier = Modifier.padding(horizontal = metrics.padH),
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        letterSpacing = (4f * metrics.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accent.copy(alpha = alpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        horizontal = metrics.s(32.dp, min = 14.dp),
                        vertical = metrics.s(10.dp, min = 5.dp),
                    ),
                )
            }
        }
    }
}

@Composable
private fun TitleOverlay(
    inputMode: InputDeviceMode,
    joystickConnected: Boolean,
    hasSavedGame: Boolean,
    onStart: () -> Unit,
    onContinue: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        ObsidianVoid.copy(alpha = 0.78f),
                        ObsidianVoid.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 32.dp, vertical = 20.dp),
    ) {
        // Active input badges at top-right
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ControlBadge(Icons.Default.TouchApp, "Touch", inputMode == InputDeviceMode.TOUCH)
            ControlBadge(Icons.Default.Keyboard, "Teclado", inputMode == InputDeviceMode.KEYBOARD)
            ControlBadge(Icons.Default.SportsEsports, if (joystickConnected) "USB Ativo" else "USB", joystickConnected || inputMode == InputDeviceMode.GAMEPAD)
        }

        // Landscape left-aligned cinematic title card leaving hero showcase unobstructed on right/center!
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 360.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name).uppercase(),
                style = MaterialTheme.typography.displayLarge,
                color = ParchmentWhite,
            )
            Text(
                text = stringResource(R.string.title_subtitle).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = AmberGold,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberGold,
                    contentColor = IronDark,
                ),
                modifier = Modifier
                    .width(248.dp)
                    .height(50.dp)
                    .testTag("start_game_button"),
            ) {
                Text(
                    text = stringResource(R.string.btn_play).uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                )
            }
            if (hasSavedGame) {
                OutlinedButton(
                    onClick = onContinue,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFF52F2FF)),
                    modifier = Modifier
                        .width(248.dp)
                        .height(48.dp)
                        .testTag("continue_game_button"),
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = Color(0xFF52F2FF), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CONTINUAR",
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                        color = Color(0xFF52F2FF),
                    )
                }
            }
            Text(
                text = stringResource(R.string.controls_summary),
                style = MaterialTheme.typography.bodySmall,
                color = AshMuted,
            )
        }
    }
}

private fun dropVisualForKind(kindName: String): Pair<ImageVector, Color> = when (kindName) {
    "ICE_GLAND" -> Icons.Default.AcUnit to Color(0xFF63F0FF)
    "WEAPON" -> Icons.Default.AutoAwesome to Color(0xFFFFD84D)
    "POTION" -> Icons.Default.LocalDrink to Color(0xFF45E693)
    "ETHER" -> Icons.Default.LocalDrink to Color(0xFF4CB8FF)
    "SHADOW_FANG" -> Icons.Default.Pets to Color(0xFFC084FC)
    "GLACIAL_CLAW" -> Icons.Default.AcUnit to Color(0xFF8BE9FD)
    "SPECTRAL_SHARD" -> Icons.Default.Diamond to Color(0xFFA78BFA)
    "ASH_PLATE" -> Icons.Default.Shield to Color(0xFFFF9B54)
    "HEART" -> Icons.Default.Favorite to Color(0xFFA6F24B)
    "KEY" -> Icons.Default.Key to Color(0xFFFFD166)
    "COIN" -> Icons.Default.MonetizationOn to Color(0xFFFFD84D)
    else -> Icons.Default.Star to Color(0xFFFFD84D)
}

private fun dropVisualForPrompt(prompt: String): Pair<ImageVector, Color> = when {
    prompt.contains("Glândula") -> dropVisualForKind("ICE_GLAND")
    prompt.contains("Lâmina") || prompt.contains("Espada") -> dropVisualForKind("WEAPON")
    prompt.contains("Presa") -> dropVisualForKind("SHADOW_FANG")
    prompt.contains("Garra") -> dropVisualForKind("GLACIAL_CLAW")
    prompt.contains("Fragmento") -> dropVisualForKind("SPECTRAL_SHARD")
    prompt.contains("Placa") -> dropVisualForKind("ASH_PLATE")
    prompt.contains("Coração") -> dropVisualForKind("HEART")
    prompt.contains("Chave") -> dropVisualForKind("KEY")
    prompt.contains("Éter") -> dropVisualForKind("ETHER")
    prompt.contains("Elixir") -> dropVisualForKind("POTION")
    prompt.contains("moedas") -> dropVisualForKind("COIN")
    else -> Icons.Default.AutoAwesome to Color(0xFFFFD84D)
}

@Composable
private fun ExploreHudOverlay(
    hud: HudSnapshot,
    stickSize: StickSize = StickSize.MEDIUM,
    showFps: Boolean = false,
    onStickChange: (Float, Float) -> Unit,
    onCameraNudge: (Float) -> Unit,
    onPrimaryAction: () -> Unit,
    onTapDrop: (Float, Float) -> Unit,
    onPause: () -> Unit,
) {
    val metrics = LocalGameUiMetrics.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val screenWPx = with(density) { maxWidth.toPx() }
        val screenHPx = with(density) { maxHeight.toPx() }
        val tagMinW = metrics.s(96.dp, min = 54.dp, max = 128.dp)
        val tagMinH = metrics.buttonHeight

        // Floating tappable 3D-projected drop badges (full-viewport coordinates match OpenGL projection!)
        hud.groundDropTags.forEach { tag ->
            val (dropIcon, dropColor) = dropVisualForKind(tag.kindName)
            val centerXPx = (tag.normX * screenWPx).toInt()
            val centerYPx = (tag.normY * screenHPx).toInt()
            val halfW = with(density) { (tagMinW / 2f).roundToPx() }
            val halfH = with(density) { (tagMinH / 2f).roundToPx() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(centerXPx - halfW, centerYPx - halfH) }
                    .widthIn(min = tagMinW)
                    .heightIn(min = tagMinH)
                    .testTag("ground_drop_tag_${tag.id}")
                    .semantics { contentDescription = "Coletar ${tag.label}" }
                    .clickable { onTapDrop(tag.normX, tag.normY) },
            ) {
                Surface(
                    color = IronDark.copy(alpha = if (tag.isHighlight) 0.92f else 0.80f),
                    shape = RoundedCornerShape(metrics.corner(16.dp)),
                    border = androidx.compose.foundation.BorderStroke(
                        if (tag.isHighlight) 1.5.dp else 1.dp,
                        dropColor.copy(alpha = if (tag.isHighlight) 0.95f else 0.72f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = metrics.s(9.dp, min = 5.dp),
                            vertical = metrics.s(4.dp, min = 2.dp),
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
                    ) {
                        Icon(
                            imageVector = dropIcon,
                            contentDescription = null,
                            tint = dropColor,
                            modifier = Modifier.size(metrics.s(14.dp, min = 10.dp)),
                        )
                        if (tag.label.isNotEmpty()) {
                            Text(
                                text = tag.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (tag.isHighlight) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = ParchmentWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        val isUltraNarrow = metrics.width < 340.dp
        val hudPadH = metrics.padH
        val hudPadV = metrics.padV
        val stickRadius = metrics.stickOuterRadius(stickSize)
        val camBtnSize = metrics.iconButtonSize
        val camIconSize = metrics.s(20.dp, min = 13.dp, max = 24.dp)

        val zoneInfo: Pair<String, Color>? = when (hud.worldZone) {
            WorldZone.BEACH -> "Praia do Penhasco" to Color(0xFFEBD08A)
            WorldZone.WORLD_MAP -> "Mapa Mundial (Costa)" to AmberGlow
            WorldZone.HIGHLAND_WORLD_MAP -> "Planalto das Montanhas Altas" to Color(0xFF7DD3FC)
            WorldZone.VILLAGE -> "Vila de Cinzabruna" to Color(0xFF9BE5A5)
            WorldZone.MOUNTAIN_CITY -> "Cidadela de Alta Pedra" to Color(0xFFFFD166)
            WorldZone.INTERIOR -> hud.interiorTitle.ifBlank { "Interior" } to Color(0xFFFFCB77)
            WorldZone.TEST_ROOM -> "Sala de Testes (Debug)" to Color(0xFFC084FC)
            WorldZone.CAVERN -> {
                val chestTxt = if (hud.cavernChestsTotalCount > 0) " · Baús ${hud.cavernChestsOpenedCount}/${hud.cavernChestsTotalCount}" else ""
                val puzTxt = if (hud.cavernPuzzlesTotal > 0) " · Runas ${hud.cavernPuzzlesSolved}/${hud.cavernPuzzlesTotal}" else ""
                "Caverna · A${hud.cavernFloor}$chestTxt$puzTxt" to Color(0xFF5CE6F5)
            }
            else -> null
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = hudPadH, vertical = hudPadV),
        ) {
            // Top bar: cleanly adapts to portrait and ultra-narrow floating windows
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    color = IronDark.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(metrics.corner(6.dp)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MistOutline.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = metrics.s(8.dp, min = 5.dp),
                            vertical = metrics.s(4.dp, min = 2.dp),
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(4.dp, min = 2.dp)),
                    ) {
                        Icon(
                            imageVector = when (hud.inputMode) {
                                InputDeviceMode.TOUCH -> Icons.Default.TouchApp
                                InputDeviceMode.KEYBOARD -> Icons.Default.Keyboard
                                InputDeviceMode.GAMEPAD -> Icons.Default.Gamepad
                            },
                            contentDescription = stringResource(R.string.cd_controls_hint),
                            tint = AmberGold,
                            modifier = Modifier.size(metrics.s(14.dp, min = 10.dp)),
                        )
                        if (!isUltraNarrow) {
                            Text(
                                text = when (hud.inputMode) {
                                    InputDeviceMode.TOUCH -> "Touch"
                                    InputDeviceMode.KEYBOARD -> "Teclado"
                                    InputDeviceMode.GAMEPAD -> "USB"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentWhite,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(start = metrics.gap),
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp)),
                    verticalAlignment = Alignment.Top,
                ) {
                    if (zoneInfo != null) {
                        val (zoneLabel, zoneAccent) = zoneInfo
                        Surface(
                            color = IronDark.copy(alpha = 0.80f),
                            shape = RoundedCornerShape(metrics.corner(10.dp)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, zoneAccent.copy(alpha = 0.72f)),
                            modifier = Modifier.weight(1f, fill = false),
                        ) {
                            Text(
                                text = zoneLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = zoneAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    horizontal = metrics.s(10.dp, min = 5.dp),
                                    vertical = metrics.s(7.dp, min = 4.dp),
                                ),
                            )
                        }
                    }
                    if (!isUltraNarrow) {
                        ObjectiveCompass(angleRad = hud.compassAngleRad, sizeDp = metrics.compassSize)
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
                    ) {
                        Surface(
                            color = IronDark.copy(alpha = 0.80f),
                            shape = RoundedCornerShape(metrics.corner(10.dp)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.65f)),
                        ) {
                            IconButton(
                                onClick = onPause,
                                modifier = Modifier
                                    .size(camBtnSize)
                                    .testTag("pause_button"),
                            ) {
                                Icon(
                                    Icons.Default.Menu,
                                    contentDescription = "Abrir menu",
                                    tint = AmberGlow,
                                    modifier = Modifier.size(camIconSize),
                                )
                            }
                        }
                        if (isUltraNarrow) {
                            ObjectiveCompass(angleRad = hud.compassAngleRad, sizeDp = metrics.compassSize)
                        }
                    }
                }
            }

            // Stealth, save & drop banners positioned cleanly below the top bar
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (metrics.isPortrait) metrics.s(48.dp, min = 26.dp) else metrics.s(10.dp, min = 4.dp))
                    .widthIn(max = (metrics.width * 0.88f).coerceAtLeast(140.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(metrics.s(5.dp, min = 3.dp)),
            ) {
                AnimatedVisibility(
                    visible = hud.saveBannerText.isNotEmpty(),
                    enter = fadeIn() + scaleIn(spring()),
                    exit = fadeOut(),
                ) {
                    val crystal = Color(0xFF52F2FF)
                    Surface(
                        color = IronDark.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(metrics.corner(20.dp)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, crystal),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = metrics.s(14.dp, min = 8.dp),
                                vertical = metrics.s(6.dp, min = 3.dp),
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = crystal, modifier = Modifier.size(metrics.s(16.dp, min = 11.dp)))
                            Text(hud.saveBannerText, style = MaterialTheme.typography.labelMedium, color = crystal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                AnimatedVisibility(
                    visible = hud.dropBannerText.isNotEmpty(),
                    enter = fadeIn() + scaleIn(spring()),
                    exit = fadeOut(),
                ) {
                    val frost = Color(0xFF63F0FF)
                    Surface(
                        color = IronDark.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(metrics.corner(20.dp)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, frost),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = metrics.s(14.dp, min = 8.dp),
                                vertical = metrics.s(6.dp, min = 3.dp),
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
                        ) {
                            Icon(Icons.Default.AcUnit, contentDescription = null, tint = frost, modifier = Modifier.size(metrics.s(16.dp, min = 11.dp)))
                            Text(hud.dropBannerText, style = MaterialTheme.typography.labelMedium, color = frost, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                AnimatedVisibility(
                    visible = hud.stealthHint.isNotEmpty(),
                    enter = fadeIn() + scaleIn(spring()),
                    exit = fadeOut(),
                ) {
                    val accent = if (hud.stealthHintPositive) StealthEmerald else BloodBright
                    Surface(
                        color = IronDark.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(metrics.corner(20.dp)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, accent),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = metrics.s(14.dp, min = 8.dp),
                                vertical = metrics.s(6.dp, min = 3.dp),
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
                        ) {
                            Icon(
                                imageVector = if (hud.stealthHintPositive) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(metrics.s(16.dp, min = 11.dp)),
                            )
                            Text(hud.stealthHint, style = MaterialTheme.typography.labelMedium, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            val usingGamepad = hud.joystickConnected || hud.inputMode == InputDeviceMode.GAMEPAD
            val prompt = hud.interactPrompt
            val dropPair = if (prompt.startsWith("Coletar")) dropVisualForPrompt(prompt) else null
            val btnColor = when {
                dropPair != null -> dropPair.second
                prompt == "Salvar e Restaurar" -> Color(0xFF52F2FF)
                prompt == "Abrir Baú" -> AmberGlow
                prompt == "Entregar Glândula" -> Color(0xFF63F0FF)
                prompt == "Abrir Porta" -> AmberGlow
                prompt == "Falar" -> ParchmentWhite
                hud.canAmbushNow -> StealthEmerald
                else -> AmberGold
            }
            val btnIcon = when {
                dropPair != null -> dropPair.first
                prompt == "Salvar e Restaurar" -> Icons.Default.Save
                prompt == "Abrir Baú" -> Icons.Default.Inventory2
                prompt == "Entregar Glândula" -> Icons.Default.AcUnit
                prompt == "Abrir Porta" -> Icons.Default.MeetingRoom
                prompt == "Falar" -> Icons.Default.ChatBubbleOutline
                else -> Icons.Default.Bolt
            }
            val btnLabel = when {
                prompt.isNotEmpty() -> prompt
                hud.canAmbushNow -> "Emboscada"
                hud.worldZone == WorldZone.GROTTO || hud.worldZone == WorldZone.WORLD_MAP || hud.worldZone == WorldZone.HIGHLAND_WORLD_MAP -> "Examinar"
                else -> "Atacar"
            }

            if (usingGamepad) {
                if (prompt.isNotEmpty() || hud.canAmbushNow) {
                    Surface(
                        onClick = onPrimaryAction,
                        color = IronDark.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(metrics.corner(20.dp)),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, btnColor.copy(alpha = 0.88f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = metrics.s(14.dp, min = 6.dp))
                            .heightIn(min = metrics.buttonHeight)
                            .testTag("explore_strike_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = metrics.s(16.dp, min = 9.dp),
                                vertical = metrics.s(10.dp, min = 4.dp),
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(metrics.s(7.dp, min = 4.dp)),
                        ) {
                            Icon(btnIcon, contentDescription = btnLabel, tint = btnColor, modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)))
                            Text(btnLabel, style = MaterialTheme.typography.labelLarge, color = ParchmentWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                // Touch / Keyboard HUD: ergonomic stacked right controls in portrait/narrow windows
                val stackRightControls = metrics.isPortrait || metrics.width < 460.dp
                val maxActionW = if (stackRightControls) {
                    (metrics.width - stickRadius * 2 - hudPadH * 2 - 12.dp).coerceIn(72.dp, 180.dp)
                } else {
                    (metrics.width * 0.28f).coerceIn(92.dp, 220.dp)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = metrics.s(4.dp, min = 2.dp)),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    VirtualThumbstick(
                        onChange = onStickChange,
                        outerRadiusDp = stickRadius,
                    )

                    if (stackRightControls) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(metrics.s(7.dp, min = 4.dp)),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp))) {
                                Surface(
                                    color = IronDark.copy(alpha = 0.72f),
                                    shape = CircleShape,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MistOutline),
                                ) {
                                    IconButton(
                                        onClick = { onCameraNudge(0.55f) },
                                        modifier = Modifier.size(camBtnSize).testTag("cam_left_button"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = stringResource(R.string.cd_camera_turn), tint = ParchmentWhite, modifier = Modifier.size(camIconSize))
                                    }
                                }
                                Surface(
                                    color = IronDark.copy(alpha = 0.72f),
                                    shape = CircleShape,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MistOutline),
                                ) {
                                    IconButton(
                                        onClick = { onCameraNudge(-0.55f) },
                                        modifier = Modifier.size(camBtnSize).testTag("cam_right_button"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = stringResource(R.string.cd_camera_turn), tint = ParchmentWhite, modifier = Modifier.size(camIconSize))
                                    }
                                }
                            }
                            Button(
                                onClick = onPrimaryAction,
                                shape = RoundedCornerShape(metrics.buttonHeight / 2f),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = metrics.s(14.dp, min = 8.dp),
                                    vertical = metrics.s(6.dp, min = 2.dp),
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = btnColor,
                                    contentColor = IronDark,
                                ),
                                modifier = Modifier
                                    .height(metrics.buttonHeight)
                                    .widthIn(min = metrics.s(76.dp, min = 56.dp), max = maxActionW)
                                    .testTag("explore_strike_button"),
                            ) {
                                Icon(btnIcon, contentDescription = stringResource(R.string.cd_attack), modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)))
                                Spacer(modifier = Modifier.width(metrics.s(4.dp, min = 2.dp)))
                                Text(btnLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(metrics.s(8.dp, min = 4.dp)),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Surface(
                                color = IronDark.copy(alpha = 0.72f),
                                shape = CircleShape,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MistOutline),
                            ) {
                                IconButton(
                                    onClick = { onCameraNudge(0.55f) },
                                    modifier = Modifier.size(camBtnSize).testTag("cam_left_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = stringResource(R.string.cd_camera_turn), tint = ParchmentWhite, modifier = Modifier.size(camIconSize))
                                }
                            }
                            Surface(
                                color = IronDark.copy(alpha = 0.72f),
                                shape = CircleShape,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MistOutline),
                            ) {
                                IconButton(
                                    onClick = { onCameraNudge(-0.55f) },
                                    modifier = Modifier.size(camBtnSize).testTag("cam_right_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = stringResource(R.string.cd_camera_turn), tint = ParchmentWhite, modifier = Modifier.size(camIconSize))
                                }
                            }
                            Button(
                                onClick = onPrimaryAction,
                                shape = RoundedCornerShape(metrics.buttonHeight / 2f),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = metrics.s(18.dp, min = 9.dp),
                                    vertical = metrics.s(8.dp, min = 2.dp),
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = btnColor,
                                    contentColor = IronDark,
                                ),
                                modifier = Modifier
                                    .height(metrics.buttonHeight)
                                    .widthIn(max = maxActionW)
                                    .testTag("explore_strike_button"),
                            ) {
                                Icon(btnIcon, contentDescription = stringResource(R.string.cd_attack), modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)))
                                Spacer(modifier = Modifier.width(metrics.s(6.dp, min = 3.dp)))
                                Text(btnLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed class PendingBattleCmd {
    data class Basic(val action: BattleAction, val label: String) : PendingBattleCmd()
    data class Skill(val skill: SkillDef) : PendingBattleCmd()
}

/**
 * Grandia Xtreme-inspired Battle Overlay:
 * - Top-left: Metallic gold party HP/SP strip with hero portrait + empty slots for future allies
 * - Top-right: Discreet Auto-Battle toggle + Pause
 * - Center-right: Floating 3D vertical-elliptical icon command ring (Atacar, Crítico, Habilidades, Guarda, Mochila, Fugir)
 * - Expandable Skill Window with tabs (SP | MP 1 | MP 2 | MP 3) & visible locked requirements
 * - Post-action target selection (highlighting ALL enemies clearly for AoE skills)
 * - Bottom-left: Enemy HP plates lined up horizontally left-to-right
 * - Bottom-right: Iconic circular Grandia Xtreme IP Gauge wheel (WAIT blue arc -> COM arm -> ACT orange/red arc)
 */
@Composable
private fun GrandiaBattleOverlay(
    hud: HudSnapshot,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    navEnabled: Boolean = true,
    showGamepadHints: Boolean = false,
    onAction: (BattleAction) -> Unit,
    onSkill: (String) -> Unit,
    onSelectTarget: (Int) -> Unit,
    onCycleTarget: (Int) -> Unit = {},
    onToggleAuto: () -> Unit,
    onPause: () -> Unit,
    onPlaySelect: () -> Unit = {},
) {
    val battle = hud.battle ?: return
    val showCommands = battle.flowState == BattleFlowState.PLAYER_COMMAND && !hud.autoBattleEnabled
    val enemyCharging = battle.enemies.any { it.alive && it.ip.inActZone } || battle.enemyIp.inActZone

    var cmdStep by remember { mutableStateOf(BattleCmdStep.RING) }
    var ringIndex by remember { mutableIntStateOf(0) }
    var activeSkillTab by remember { mutableStateOf(BattleSkillTab.SP) }
    var focusedSkillIdx by remember { mutableIntStateOf(0) }
    var pendingCmd by remember { mutableStateOf<PendingBattleCmd?>(null) }

    val isLinaTurn = battle.activeCommandActor == PartyActor.LINA
    val isRafahTurn = battle.activeCommandActor == PartyActor.RAFAH
    val linaStats = remember(
        hud.linaHp, hud.linaMaxHp, hud.linaSp, hud.linaMaxSp, hud.linaMp, hud.linaMaxMp,
        hud.linaLevel, hud.linaSpProgress, hud.linaElementMastery, hud.linaMpDirectProgress,
    ) { hud.linaAsPlayerStats() }
    val rafahStats = remember(
        hud.rafahHp, hud.rafahMaxHp, hud.rafahSp, hud.rafahMaxSp, hud.rafahMp, hud.rafahMaxMp,
        hud.rafahLevel, hud.rafahSpProgress, hud.rafahElementMastery, hud.rafahMpDirectProgress,
    ) { hud.rafahAsPlayerStats() }
    val activeStats = when {
        isRafahTurn -> rafahStats
        isLinaTurn -> linaStats
        else -> hud.stats
    }

    LaunchedEffect(showCommands, battle.activeCommandActor) {
        cmdStep = BattleCmdStep.RING
        pendingCmd = null
        focusedSkillIdx = 0
    }

    val unlockedSp = remember(activeStats.level, activeStats.spSkillProgress, isLinaTurn, isRafahTurn) {
        val list = when {
            isRafahTurn -> RpgCatalog.rafahSkills
            isLinaTurn -> RpgCatalog.linaSkills
            else -> RpgCatalog.spSkills
        }
        list.filter { RpgCatalog.isSkillUnlocked(it, activeStats) }
    }
    val unlockedMp = remember(activeStats.elementMastery, activeStats.mpDirectProgress) {
        RpgCatalog.mpSkills.filter { RpgCatalog.isSkillUnlocked(it, activeStats) }
    }
    val canAffordAnySp = hud.debugInfiniteMpSp || unlockedSp.any { activeStats.fury >= it.cost }
    val canAffordAnyMp = hud.debugInfiniteMpSp || unlockedMp.any { activeStats.mp >= it.cost }

    val tabSkills = remember(activeSkillTab, isLinaTurn, isRafahTurn) {
        when (activeSkillTab) {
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

    fun executePending(cmd: PendingBattleCmd) {
        pendingCmd = null
        cmdStep = BattleCmdStep.RING
        when (cmd) {
            is PendingBattleCmd.Basic -> onAction(cmd.action)
            is PendingBattleCmd.Skill -> onSkill(cmd.skill.id)
        }
    }

    fun pickRingOption(option: BattleCarouselOption) {
        when (option) {
            BattleCarouselOption.ATTACK -> {
                onPlaySelect()
                pendingCmd = PendingBattleCmd.Basic(BattleAction.COMBO, "Atacar")
                cmdStep = BattleCmdStep.SELECT_TARGET
            }
            BattleCarouselOption.CRITICAL -> {
                onPlaySelect()
                pendingCmd = PendingBattleCmd.Basic(BattleAction.CRITICAL, "Crítico")
                cmdStep = BattleCmdStep.SELECT_TARGET
            }
            BattleCarouselOption.SKILLS -> {
                onPlaySelect()
                focusedSkillIdx = 0
                cmdStep = BattleCmdStep.SKILLS
            }
            BattleCarouselOption.GUARD -> onAction(BattleAction.GUARD)
            BattleCarouselOption.BAG -> if (hud.stats.potions > 0) onAction(BattleAction.POTION)
            BattleCarouselOption.FLEE -> onAction(BattleAction.FLEE)
        }
    }

    fun pickSkill(skill: SkillDef) {
        val unlocked = RpgCatalog.isSkillUnlocked(skill, activeStats)
        val pool = if (skill.resource == SkillResource.SP) activeStats.fury else activeStats.mp
        val affordable = unlocked && (hud.debugInfiniteMpSp || pool >= skill.cost)
        if (!affordable) return
        if (RpgCatalog.isSelfSkill(skill)) {
            cmdStep = BattleCmdStep.RING
            pendingCmd = null
            onSkill(skill.id)
        } else {
            pendingCmd = PendingBattleCmd.Skill(skill)
            cmdStep = BattleCmdStep.SELECT_TARGET
        }
    }

    val pendingIsArea = when (val c = pendingCmd) {
        is PendingBattleCmd.Skill -> RpgCatalog.isAreaSkill(c.skill)
        else -> false
    }
    val pendingLabel = when (val c = pendingCmd) {
        is PendingBattleCmd.Basic -> c.label
        is PendingBattleCmd.Skill -> c.skill.name
        null -> ""
    }
    val livingEnemies = battle.enemies.filter { it.alive }
    val selectedEnemyObj = battle.enemies.firstOrNull { it.slotId == battle.selectedEnemySlotId && it.alive }
        ?: livingEnemies.firstOrNull()
    val selectedEnemyName = selectedEnemyObj?.let { "${it.name} (Nv.${it.level})" } ?: battle.enemyName

    var ringFlipSeq by remember { mutableIntStateOf(0) }
    var ringFlipDir by remember { mutableIntStateOf(1) }
    val rotateRingQueue: (Int) -> Unit = { dir ->
        val ringCount = BattleCarouselOption.entries.size
        val halfTurn = ringCount / 2
        ringIndex = ((ringIndex + dir * halfTurn) % ringCount + ringCount) % ringCount
        ringFlipDir = if (dir >= 0) 1 else -1
        ringFlipSeq++
        onPlaySelect()
    }

    LaunchedEffect(
        gamepadEvents, navEnabled, showCommands, cmdStep, ringIndex, activeSkillTab,
        focusedSkillIdx, tabSkills, pendingCmd, hud.stats.potions, hud.stats.fury, hud.stats.mp,
        hud.linaSp, hud.linaMp, isLinaTurn,
        hud.rafahSp, hud.rafahMp, isRafahTurn,
        hud.debugInfiniteMpSp, hud.stats.level, hud.stats.elementMastery,
    ) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        val ringCount = BattleCarouselOption.entries.size
        val tabCount = BattleSkillTab.entries.size
        gamepadEvents.collect { ev ->
            when (ev) {
                GamepadNavEvent.START, GamepadNavEvent.THUMBR -> onToggleAuto()
                GamepadNavEvent.OPEN_BAG -> {
                    if (showCommands && hud.stats.potions > 0) {
                        cmdStep = BattleCmdStep.RING
                        pendingCmd = null
                        onAction(BattleAction.POTION)
                    }
                }
                else -> {
                    if (!showCommands) {
                        if (ev == GamepadNavEvent.TAB_PREV || ev == GamepadNavEvent.LEFT) onCycleTarget(-1)
                        else if (ev == GamepadNavEvent.TAB_NEXT || ev == GamepadNavEvent.RIGHT) onCycleTarget(1)
                        return@collect
                    }
                    when (cmdStep) {
                        BattleCmdStep.RING -> when (ev) {
                            GamepadNavEvent.UP -> {
                                ringIndex = (ringIndex + ringCount - 1) % ringCount
                                onPlaySelect()
                            }
                            GamepadNavEvent.DOWN -> {
                                ringIndex = (ringIndex + 1) % ringCount
                                onPlaySelect()
                            }
                            GamepadNavEvent.LEFT -> rotateRingQueue(-1)
                            GamepadNavEvent.RIGHT -> rotateRingQueue(1)
                            GamepadNavEvent.CONFIRM -> pickRingOption(BattleCarouselOption.entries[ringIndex])
                            GamepadNavEvent.BACK -> onAction(BattleAction.FLEE)
                            GamepadNavEvent.TAB_PREV -> onCycleTarget(-1)
                            GamepadNavEvent.TAB_NEXT -> onCycleTarget(1)
                            else -> Unit
                        }
                        BattleCmdStep.SKILLS -> when (ev) {
                            GamepadNavEvent.UP -> if (tabSkills.isNotEmpty()) {
                                focusedSkillIdx = (focusedSkillIdx + tabSkills.size - 1) % tabSkills.size
                                onPlaySelect()
                            }
                            GamepadNavEvent.DOWN -> if (tabSkills.isNotEmpty()) {
                                focusedSkillIdx = (focusedSkillIdx + 1) % tabSkills.size
                                onPlaySelect()
                            }
                            GamepadNavEvent.TAB_PREV, GamepadNavEvent.LEFT -> {
                                activeSkillTab = BattleSkillTab.entries[(activeSkillTab.ordinal + tabCount - 1) % tabCount]
                                focusedSkillIdx = 0
                                onPlaySelect()
                            }
                            GamepadNavEvent.TAB_NEXT, GamepadNavEvent.RIGHT -> {
                                activeSkillTab = BattleSkillTab.entries[(activeSkillTab.ordinal + 1) % tabCount]
                                focusedSkillIdx = 0
                                onPlaySelect()
                            }
                            GamepadNavEvent.CONFIRM -> tabSkills.getOrNull(focusedSkillIdx)?.let(::pickSkill)
                            GamepadNavEvent.BACK -> {
                                onPlaySelect()
                                cmdStep = BattleCmdStep.RING
                            }
                            else -> Unit
                        }
                        BattleCmdStep.SELECT_TARGET -> when (ev) {
                            GamepadNavEvent.LEFT, GamepadNavEvent.UP, GamepadNavEvent.TAB_PREV -> {
                                if (!pendingIsArea) onCycleTarget(-1)
                            }
                            GamepadNavEvent.RIGHT, GamepadNavEvent.DOWN, GamepadNavEvent.TAB_NEXT -> {
                                if (!pendingIsArea) onCycleTarget(1)
                            }
                            GamepadNavEvent.CONFIRM -> pendingCmd?.let(::executePending)
                            GamepadNavEvent.BACK -> {
                                onPlaySelect()
                                cmdStep = if (pendingCmd is PendingBattleCmd.Skill) BattleCmdStep.SKILLS else BattleCmdStep.RING
                                pendingCmd = null
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }

    val metrics = LocalGameUiMetrics.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val isPortrait = metrics.isPortrait
        val isCompactW = metrics.width < 660.dp
        val isVeryNarrow = metrics.width < 460.dp
        val isShortH = metrics.isShortH
        val padH = metrics.padH
        val padV = metrics.padV
        val usableW = (maxWidth - padH * 2).coerceAtLeast(180.dp)

        // In portrait, give the party strip a full-width top row with Auto tucked neatly beneath/corner
        val autoReserve = if (isPortrait) 0.dp else metrics.s(96.dp, min = 58.dp, max = 104.dp)
        val partyAvailW = (usableW - autoReserve).coerceAtLeast(130.dp)

        // Dynamically size command ring & IP wheel so they NEVER overlap on narrow/windowed/portrait screens
        val baseIpScale = metrics.ipWheelScale
        val baseRingScale = metrics.cmdRingScale
        val portraitDockScale = if (isPortrait) {
            val neededBase = 282f + 168f + 10f
            (usableW.value / neededBase).coerceIn(0.44f, 0.90f)
        } else 1f
        val ipScale = if (isPortrait) {
            minOf(baseIpScale, portraitDockScale * 1.06f).coerceIn(0.44f, 0.94f)
        } else baseIpScale
        val ringScale = if (isPortrait) {
            minOf(baseRingScale, portraitDockScale * 0.98f).coerceIn(0.44f, 0.92f)
        } else baseRingScale

        val reservedWheelEnd = if (isPortrait) 0.dp else (168.dp * ipScale) + metrics.s(6.dp, min = 2.dp)
        val partyApproxH = metrics.s(60.dp, min = 34.dp, max = 64.dp)
        val bannerTop = partyApproxH + if (isPortrait) metrics.s(30.dp, min = 22.dp) else metrics.s(6.dp, min = 2.dp)
        val skillMaxW = (usableW - 4.dp).coerceAtMost(if (isPortrait) 480.dp else 420.dp)
        val skillMaxH = (maxHeight * if (isPortrait) 0.44f else if (isShortH) 0.56f else 0.62f).coerceIn(112.dp, 290.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV),
        ) {
            // TOP: Party HP/SP strip + Auto toggle
            if (isPortrait) {
                Column(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    verticalArrangement = Arrangement.spacedBy(metrics.s(4.dp, min = 2.dp)),
                ) {
                    GrandiaXtremePartyStrip(
                        hud = hud,
                        availableWidthDp = usableW,
                        compact = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        CompactTopRightBattleControls(
                            autoMode = hud.autoBattleMode,
                            onToggleAuto = onToggleAuto,
                        )
                    }
                }
            } else {
                GrandiaXtremePartyStrip(
                    hud = hud,
                    availableWidthDp = partyAvailW,
                    compact = isCompactW,
                    modifier = Modifier.align(Alignment.TopStart),
                )
                CompactTopRightBattleControls(
                    autoMode = hud.autoBattleMode,
                    onToggleAuto = onToggleAuto,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }

            // UPPER-CENTER: Compact action / combo / damage pop-ins
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(metrics.s(2.dp, min = 1.dp)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = bannerTop, start = metrics.s(6.dp, min = 2.dp), end = metrics.s(6.dp, min = 2.dp)),
            ) {
                AnimatedVisibility(visible = battle.bannerText.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                    val bannerAccent = when {
                        battle.cancelFlashText == "CANCEL!" -> BloodBright
                        battle.initiative == InitiativeType.BACKSTAB_PLAYER && battle.turnCount == 1 -> StealthEmerald
                        battle.initiative == InitiativeType.AMBUSH_ENEMY && battle.turnCount == 1 -> BloodBright
                        enemyCharging -> BloodBright
                        else -> AmberGold
                    }
                    Text(
                        text = battle.bannerText,
                        style = (if (isCompactW || isPortrait) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (0.6f * metrics.fontScale).sp,
                        ),
                        color = bannerAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(8.dp, min = 4.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedVisibility(visible = battle.cancelFlashText.isNotEmpty(), enter = scaleIn(spring()) + fadeIn(), exit = fadeOut()) {
                        val flashColor = when {
                            battle.cancelFlashText.contains("CANCEL") -> BloodBright
                            battle.cancelFlashText.contains("ESQUIVA") -> Color(0xFF34F5B1)
                            battle.cancelFlashText.contains("ERROU") -> Color(0xFFFFB84D)
                            battle.cancelFlashText.contains("FRAQUEZA") -> Color(0xFF72EFDD)
                            battle.cancelFlashText.contains("RESISTE") -> AshMuted
                            else -> AmberGlow
                        }
                        Text(
                            text = battle.cancelFlashText,
                            style = (if (isCompactW || isPortrait) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall).copy(
                                fontStyle = FontStyle.Italic,
                                letterSpacing = (1.2f * metrics.fontScale).sp,
                            ),
                            color = flashColor,
                            maxLines = 1,
                        )
                    }
                    AnimatedVisibility(visible = battle.lastDamageText.isNotEmpty(), enter = scaleIn(spring()) + fadeIn(), exit = fadeOut()) {
                        val dmgCol = when {
                            battle.lastDamageText.contains("ESQUIVA") -> Color(0xFF34F5B1)
                            battle.lastDamageText.contains("ERROU") -> Color(0xFFFFB84D)
                            battle.lastDamageToEnemy -> AmberGlow
                            battle.lastDamageText.startsWith("+") -> StealthEmerald
                            else -> BloodBright
                        }
                        Text(
                            text = battle.lastDamageText,
                            style = (if (isCompactW || isPortrait) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall).copy(fontStyle = FontStyle.Italic),
                            color = dmgCol,
                            maxLines = 1,
                        )
                    }
                    AnimatedVisibility(visible = battle.comboCount >= 2, enter = scaleIn(spring()) + fadeIn(), exit = fadeOut()) {
                        Text(
                            text = "${battle.comboCount} HITS · ${battle.comboDamage}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (0.8f * metrics.fontScale).sp,
                            ),
                            color = AmberGlow,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (isPortrait) {
                // PORTRAIT BOTTOM DOCK: leaves the entire middle 3D battlefield unobstructed!
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(
                        visible = showCommands && cmdStep == BattleCmdStep.SKILLS,
                        enter = scaleIn(spring()) + fadeIn(),
                        exit = fadeOut(),
                    ) {
                        ExpandableBattleSkillPanel(
                            stats = hud.stats,
                            infiniteMpSp = hud.debugInfiniteMpSp,
                            enemyCharging = enemyCharging,
                            activeTab = activeSkillTab,
                            focusedSkillIdx = if (showGamepadHints) focusedSkillIdx else -1,
                            onChangeTab = {
                                if (activeSkillTab != it) onPlaySelect()
                                activeSkillTab = it
                                focusedSkillIdx = 0
                            },
                            onPickSkill = ::pickSkill,
                            onBack = {
                                onPlaySelect()
                                cmdStep = BattleCmdStep.RING
                            },
                            isLinaTurn = isLinaTurn,
                            linaStats = linaStats,
                            isRafahTurn = isRafahTurn,
                            rafahStats = rafahStats,
                            maxPanelWidthDp = skillMaxW,
                            maxPanelHeightDp = skillMaxH,
                            compactPanel = true,
                        )
                    }

                    AnimatedVisibility(
                        visible = showCommands && cmdStep == BattleCmdStep.SELECT_TARGET && pendingCmd != null,
                        enter = scaleIn(spring()) + fadeIn(),
                        exit = fadeOut(),
                    ) {
                        TargetSelectionBanner(
                            actionLabel = pendingLabel,
                            isArea = pendingIsArea,
                            targetName = selectedEnemyName,
                            livingCount = livingEnemies.size,
                            onConfirm = { pendingCmd?.let(::executePending) },
                            onCancel = {
                                cmdStep = if (pendingCmd is PendingBattleCmd.Skill) BattleCmdStep.SKILLS else BattleCmdStep.RING
                                pendingCmd = null
                            },
                        )
                    }

                    EnemyBottomRowPanel(
                        battle = battle,
                        selectingTarget = showCommands && cmdStep == BattleCmdStep.SELECT_TARGET,
                        isAreaTarget = pendingIsArea,
                        onEnemyTap = { slotId ->
                            if (showCommands && cmdStep == BattleCmdStep.SELECT_TARGET) {
                                val cmd = pendingCmd
                                if (cmd != null) {
                                    if (pendingIsArea || battle.selectedEnemySlotId == slotId) {
                                        onSelectTarget(slotId)
                                        executePending(cmd)
                                    } else {
                                        onSelectTarget(slotId)
                                    }
                                }
                            } else {
                                onSelectTarget(slotId)
                            }
                        },
                        reservedEndPadding = 0.dp,
                        compact = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (showCommands && cmdStep == BattleCmdStep.RING) Arrangement.SpaceBetween else Arrangement.End,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        AnimatedVisibility(
                            visible = showCommands && cmdStep == BattleCmdStep.RING,
                            enter = scaleIn(spring()) + fadeIn(),
                            exit = fadeOut(),
                        ) {
                            GrandiaXtremeCommandRing(
                                selectedIndex = ringIndex,
                                potions = hud.stats.potions,
                                canAffordAnySp = canAffordAnySp,
                                canAffordAnyMp = canAffordAnyMp,
                                enemyCharging = enemyCharging,
                                queueFlipSeq = ringFlipSeq,
                                queueFlipDir = ringFlipDir,
                                onRotateQueue = rotateRingQueue,
                                onChangeIndex = {
                                    if (ringIndex != it) onPlaySelect()
                                    ringIndex = it
                                },
                                onConfirm = ::pickRingOption,
                                ringScale = ringScale,
                            )
                        }

                        GrandiaXtremeIpWheel(
                            battle = battle,
                            wheelScale = ipScale,
                        )
                    }
                }
            } else {
                // LANDSCAPE / FLOATING WINDOW LAYOUT: classic Grandia Xtreme corners scaled smoothly
                AnimatedVisibility(
                    visible = showCommands && cmdStep == BattleCmdStep.RING,
                    enter = scaleIn(spring()) + fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = metrics.s(12.dp, min = 2.dp), top = metrics.s(18.dp, min = 6.dp)),
                ) {
                    GrandiaXtremeCommandRing(
                        selectedIndex = ringIndex,
                        potions = hud.stats.potions,
                        canAffordAnySp = canAffordAnySp,
                        canAffordAnyMp = canAffordAnyMp,
                        enemyCharging = enemyCharging,
                        queueFlipSeq = ringFlipSeq,
                        queueFlipDir = ringFlipDir,
                        onRotateQueue = rotateRingQueue,
                        onChangeIndex = {
                            if (ringIndex != it) onPlaySelect()
                            ringIndex = it
                        },
                        onConfirm = ::pickRingOption,
                        ringScale = ringScale,
                    )
                }

                AnimatedVisibility(
                    visible = showCommands && cmdStep == BattleCmdStep.SKILLS,
                    enter = scaleIn(spring()) + fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = metrics.s(16.dp, min = 4.dp)),
                ) {
                    ExpandableBattleSkillPanel(
                        stats = hud.stats,
                        infiniteMpSp = hud.debugInfiniteMpSp,
                        enemyCharging = enemyCharging,
                        activeTab = activeSkillTab,
                        focusedSkillIdx = if (showGamepadHints) focusedSkillIdx else -1,
                        onChangeTab = {
                            if (activeSkillTab != it) onPlaySelect()
                            activeSkillTab = it
                            focusedSkillIdx = 0
                        },
                        onPickSkill = ::pickSkill,
                        onBack = {
                            onPlaySelect()
                            cmdStep = BattleCmdStep.RING
                        },
                        isLinaTurn = isLinaTurn,
                        linaStats = linaStats,
                        isRafahTurn = isRafahTurn,
                        rafahStats = rafahStats,
                        maxPanelWidthDp = skillMaxW,
                        maxPanelHeightDp = skillMaxH,
                        compactPanel = isCompactW,
                    )
                }

                AnimatedVisibility(
                    visible = showCommands && cmdStep == BattleCmdStep.SELECT_TARGET && pendingCmd != null,
                    enter = scaleIn(spring()) + fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .navigationBarsPadding()
                        .padding(
                            bottom = metrics.s(62.dp, min = 40.dp),
                            end = if (isVeryNarrow) 0.dp else reservedWheelEnd,
                        ),
                ) {
                    TargetSelectionBanner(
                        actionLabel = pendingLabel,
                        isArea = pendingIsArea,
                        targetName = selectedEnemyName,
                        livingCount = livingEnemies.size,
                        onConfirm = { pendingCmd?.let(::executePending) },
                        onCancel = {
                            cmdStep = if (pendingCmd is PendingBattleCmd.Skill) BattleCmdStep.SKILLS else BattleCmdStep.RING
                            pendingCmd = null
                        },
                    )
                }

                EnemyBottomRowPanel(
                    battle = battle,
                    selectingTarget = showCommands && cmdStep == BattleCmdStep.SELECT_TARGET,
                    isAreaTarget = pendingIsArea,
                    onEnemyTap = { slotId ->
                        if (showCommands && cmdStep == BattleCmdStep.SELECT_TARGET) {
                            val cmd = pendingCmd
                            if (cmd != null) {
                                if (pendingIsArea || battle.selectedEnemySlotId == slotId) {
                                    onSelectTarget(slotId)
                                    executePending(cmd)
                                } else {
                                    onSelectTarget(slotId)
                                }
                            }
                        } else {
                            onSelectTarget(slotId)
                        }
                    },
                    reservedEndPadding = reservedWheelEnd,
                    compact = isCompactW,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 2.dp),
                )

                GrandiaXtremeIpWheel(
                    battle = battle,
                    wheelScale = ipScale,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding(),
                )
            }
        }
    }
}

/**
 * Signature Grandia II Circular Command Wheel (Combo / Crítico / Téc. SP / Magia MP / Guarda / Elixir / Recuar).
 */
@Composable
private fun GrandiaCommandWheel(
    potions: Int,
    canAffordAnySp: Boolean,
    canAffordAnyMp: Boolean,
    spCancelReady: Boolean,
    enemyCharging: Boolean,
    focusedIndex: Int = -1,
    onAction: (BattleAction) -> Unit,
) {
    val wheelSize = 248.dp
    val orbitRadius = 90.dp
    val nodes = listOf(
        Triple(BattleAction.COMBO, Icons.Default.Bolt, "1/A"),
        Triple(BattleAction.CRITICAL, Icons.Default.FlashOn, if (enemyCharging) "CANCEL!" else "2/X"),
        Triple(BattleAction.SPECIAL, Icons.Default.Whatshot, if (spCancelReady) "CANCEL!" else "SP • 3/Y"),
        Triple(BattleAction.MAGIC, Icons.Default.AutoAwesome, "MP • 4"),
        Triple(BattleAction.GUARD, Icons.Default.Shield, "5/L2"),
        Triple(BattleAction.POTION, Icons.Default.LocalHospital, "x$potions • 6"),
        Triple(BattleAction.FLEE, Icons.AutoMirrored.Filled.DirectionsRun, "7/B"),
    )

    val wheelSpin = rememberInfiniteTransition(label = "grandia_3d_wheel")
    val ringAngle by wheelSpin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_angle",
    )

    Box(
        modifier = Modifier
            .size(wheelSize)
            .graphicsLayer {
                // Subtle Grandia II HD 3D perspective dish tilt
                cameraDistance = 14f * density
                rotationX = 18f
            },
        contentAlignment = Alignment.Center,
    ) {
        // Rotating metallic 3D orbital bezel ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.372f
            val rInner = size.minDimension * 0.285f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x88151D1B), IronDark.copy(alpha = 0.55f), Color.Transparent),
                    radius = r * 1.18f,
                ),
                radius = r * 1.12f,
            )
            drawCircle(color = AmberGold.copy(alpha = 0.25f), radius = rInner, style = Stroke(width = 1.5.dp.toPx()))
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(AmberGold.copy(alpha = 0.9f), Color(0xFFFFF1B8), AmberGold.copy(alpha = 0.35f), AmberGold.copy(alpha = 0.9f)),
                ),
                radius = r,
                style = Stroke(width = 3.dp.toPx()),
            )
            // Orbiting specular ticks
            for (i in 0 until 12) {
                val a = Math.toRadians(ringAngle + i * 30.0)
                val x1 = center.x + (cos(a) * (r - 5.dp.toPx())).toFloat()
                val y1 = center.y + (sin(a) * (r - 5.dp.toPx())).toFloat()
                val x2 = center.x + (cos(a) * (r + 5.dp.toPx())).toFloat()
                val y2 = center.y + (sin(a) * (r + 5.dp.toPx())).toFloat()
                drawLine(AmberGlow.copy(alpha = 0.55f), Offset(x1, y1), Offset(x2, y2), strokeWidth = 1.6.dp.toPx())
            }
        }

        // Elevated 3D center COM hub medallion
        Surface(
            color = IronDark.copy(alpha = 0.94f),
            shape = CircleShape,
            shadowElevation = 10.dp,
            border = androidx.compose.foundation.BorderStroke(2.dp, if (enemyCharging) BloodBright else AmberGold),
            modifier = Modifier
                .size(54.dp)
                .graphicsLayer { rotationX = -14f },
        ) {
            Box(
                modifier = Modifier.background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF2B271F), IronDark),
                    ),
                ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (enemyCharging) "ACT!" else "COM",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = if (enemyCharging) BloodBright else AmberGlow,
                )
            }
        }

        // 7 radial 3D-tilted action medallions spaced evenly around the ring
        val stepDeg = 360.0 / nodes.size
        nodes.forEachIndexed { idx, (action, icon, badge) ->
            val angleRad = Math.toRadians(-90.0 + idx * stepDeg)
            val enabled = when (action) {
                BattleAction.SPECIAL -> canAffordAnySp
                BattleAction.MAGIC -> canAffordAnyMp
                BattleAction.POTION -> potions > 0
                else -> true
            }
            val highlightCancel = (action == BattleAction.CRITICAL && enemyCharging) ||
                (action == BattleAction.SPECIAL && spCancelReady && enabled)
            val accent = when {
                highlightCancel -> BloodBright
                action == BattleAction.COMBO -> AmberGold
                action == BattleAction.CRITICAL -> Color(0xFFFF7A3D)
                action == BattleAction.SPECIAL -> AmberGlow
                action == BattleAction.MAGIC -> ManaSlateBlue
                action == BattleAction.GUARD -> Color(0xFF7FA6C9)
                action == BattleAction.POTION -> StealthEmerald
                else -> AshMuted
            }
            WheelNodeButton(
                label = action.displayName,
                badge = badge,
                icon = icon,
                enabled = enabled,
                focused = focusedIndex == idx,
                accent = accent,
                tag = "battle_${action.name.lowercase()}_button",
                offsetX = (cos(angleRad) * orbitRadius.value).dp,
                offsetY = (sin(angleRad) * orbitRadius.value).dp,
                onClick = { onAction(action) },
            )
        }
    }
}

@Composable
private fun BattleSkillPickerPanel(
    resource: SkillResource,
    skills: List<SkillDef>,
    stats: PlayerStats,
    enemyCharging: Boolean,
    infiniteMpSp: Boolean = false,
    focusedSkillIndex: Int = -1,
    onSelectSkill: (String) -> Unit,
    onBack: () -> Unit,
) {
    val isSp = resource == SkillResource.SP
    val accent = if (isSp) AmberGold else ManaSlateBlue
    val pool = if (isSp) stats.fury else stats.mp
    val resLabel = if (isSp) "SP" else "MP"
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    LaunchedEffect(focusedSkillIndex) {
        if (focusedSkillIndex >= 0) {
            val rowPx = with(density) { 56.dp.roundToPx() }
            scrollState.animateScrollTo((focusedSkillIndex * rowPx - rowPx).coerceAtLeast(0))
        }
    }

    Surface(
        color = IronDark.copy(alpha = 0.94f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.2.dp, accent.copy(alpha = 0.85f)),
        modifier = Modifier
            .width(304.dp)
            .heightIn(max = 228.dp)
            .testTag("battle_skill_picker_${resource.name.lowercase()}"),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onBack,
                    color = BarkSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MistOutline.copy(alpha = 0.7f)),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("battle_skill_picker_back"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = ParchmentWhite,
                            modifier = Modifier.size(16.dp),
                        )
                        Text("Voltar", style = MaterialTheme.typography.labelMedium, color = ParchmentWhite)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isSp) "Técnicas SP" else "Magias MP",
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                    )
                    Text(
                        text = when {
                            infiniteMpSp && isSp -> "∞ $resLabel • Reduz WAIT/ACT"
                            infiniteMpSp -> "∞ $resLabel • Sem atraso"
                            isSp -> "$pool $resLabel • Reduz WAIT/ACT"
                            else -> "$pool $resLabel • Sem atraso"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (infiniteMpSp) StealthEmerald else AshMuted,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                skills.forEachIndexed { idx, skill ->
                    val affordable = infiniteMpSp || pool >= skill.cost
                    val isFocused = focusedSkillIndex == idx
                    val stars = stats.starsOf(skill)
                    val cancelReady = isSp && skill.canCancel && enemyCharging && affordable
                    val rowBorder = when {
                        isFocused -> GamepadFocusCyan
                        cancelReady -> BloodBright
                        affordable -> accent.copy(alpha = 0.65f)
                        else -> MistOutline.copy(alpha = 0.30f)
                    }
                    Surface(
                        onClick = { if (affordable) onSelectSkill(skill.id) },
                        enabled = affordable,
                        color = if (affordable) BarkSurface.copy(alpha = 0.96f) else ObsidianVoid.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(if (isFocused) 2.2.dp else if (cancelReady) 1.6.dp else 1.dp, rowBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .gamepadFocusHighlight(isFocused, RoundedCornerShape(10.dp), GamepadFocusCyan, scaleWhenFocused = 1.02f)
                            .testTag("battle_skill_${skill.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    skill.requiredWeapon?.let { wpn ->
                                        WeaponRequirementIcon(
                                            weapon = wpn,
                                            size = 14.dp,
                                            tint = if (affordable) AmberGold else AshMuted.copy(alpha = 0.45f),
                                        )
                                    }
                                    if (!isSp) {
                                        Text(
                                            text = "G${skill.grade}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                            color = ManaSlateBlue,
                                        )
                                    }
                                    skill.elements.forEach { el ->
                                        ElementSymbolIcon(
                                            element = el,
                                            size = 13.dp,
                                            tint = Color(el.colorHex).copy(alpha = if (affordable) 1f else 0.4f),
                                        )
                                    }
                                    Text(
                                        text = skill.name,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (affordable) ParchmentWhite else AshMuted.copy(alpha = 0.45f),
                                        maxLines = 1,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                        repeat(RpgCatalog.MAX_STARS) { idx ->
                                            Icon(
                                                imageVector = if (idx < stars) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = null,
                                                tint = if (idx < stars) AmberGlow else AshMuted.copy(alpha = 0.4f),
                                                modifier = Modifier.size(10.dp),
                                            )
                                        }
                                    }
                                    if (cancelReady) {
                                        Text("CANCEL!", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = BloodBright)
                                    } else if (stars >= RpgCatalog.MAX_STARS && isSp) {
                                        Text("INST.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = StealthEmerald)
                                    } else if (stars >= RpgCatalog.MAX_STARS && !isSp) {
                                        Text("QUASE INST.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = StealthEmerald)
                                    } else if (isSp && skill.canCancel) {
                                        Text("Cancela", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = EmberCrimson)
                                    } else if (skill.buffType != null) {
                                        val (bText, bCol) = when (skill.buffType) {
                                            BuffType.ATK_UP -> "+ATQ (3t)" to Color(0xFFFF7A3D)
                                            BuffType.DEF_UP -> "+DEF (3t)" to AmberGlow
                                            BuffType.SPD_UP -> "+VEL (3t)" to Color(0xFF4BE8B5)
                                            BuffType.HEAL -> "Cura PV" to StealthEmerald
                                        }
                                        Text(bText, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = bCol)
                                    } else if (skill.healHp > 0) {
                                        Text("+${skill.healHp} PV", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = StealthEmerald)
                                    } else if (!isSp && skill.comboLabel != null) {
                                        Text(skill.comboLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = AshMuted)
                                    }
                                }
                            }
                            Text(
                                text = "${skill.cost} $resLabel",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (affordable) accent else AshMuted.copy(alpha = 0.45f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WheelNodeButton(
    label: String,
    badge: String,
    icon: ImageVector,
    enabled: Boolean,
    focused: Boolean = false,
    accent: Color,
    tag: String,
    offsetX: Dp,
    offsetY: Dp,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (focused) Color(0xFF1A3136) else if (enabled) BarkSurface.copy(alpha = 0.96f) else IronDark.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
        shadowElevation = if (focused) 12.dp else if (enabled) 7.dp else 0.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = if (focused) 2.5.dp else if (badge == "CANCEL!") 2.dp else 1.3.dp,
            color = if (focused) GamepadFocusCyan else if (enabled) accent else MistOutline.copy(alpha = 0.35f),
        ),
        modifier = Modifier
            .offset { IntOffset(offsetX.roundToPx(), offsetY.roundToPx()) }
            .size(width = 68.dp, height = 50.dp)
            .graphicsLayer {
                rotationX = -15f
                cameraDistance = 12f * density
                val sc = if (focused) 1.12f else 1f
                scaleX = sc
                scaleY = sc
            }
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (enabled) listOf(accent.copy(alpha = 0.22f), Color.Transparent)
                        else listOf(Color.Transparent, Color.Transparent),
                    ),
                )
                .padding(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(icon, contentDescription = label, tint = if (enabled) accent else AshMuted.copy(alpha = 0.4f), modifier = Modifier.size(13.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.5.sp),
                    color = if (enabled) ParchmentWhite else AshMuted.copy(alpha = 0.4f),
                    maxLines = 1,
                )
            }
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = if (badge == "CANCEL!") BloodBright else AshMuted.copy(alpha = if (enabled) 0.9f else 0.35f),
                maxLines = 1,
            )
        }
    }
}

/**
 * Iconic Grandia II Horizontal IP Gauge (WAIT -> COM -> ACT) with real-time sliding emblems!
 */
@Composable
private fun GrandiaIpGauge(
    battle: BattleHudInfo,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = IronDark.copy(alpha = 0.88f),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.68f)),
        modifier = modifier.height(56.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("WAIT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = AshMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val chargingEnemy = battle.enemies.firstOrNull { it.alive && it.ip.inActZone }
                    if (battle.isTimelineFrozen) {
                        Text("⏸ PARADO", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = Color(0xFF5CE6F5), maxLines = 1)
                    } else if (chargingEnemy != null) {
                        Text("⚠ ${chargingEnemy.name} — CANCEL!", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = BloodBright, maxLines = 1)
                    } else if (battle.enemyIp.inActZone) {
                        Text("⚠ CANCEL!", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = BloodBright, maxLines = 1)
                    } else if (battle.heroIp.queuedLabel.isNotEmpty() && battle.heroIp.inActZone) {
                        Text("⚡ ${battle.heroIp.queuedLabel}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = AmberGlow, maxLines = 1)
                    }
                    Text("COM", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = AmberGold)
                    Text("ACT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = BloodBright)
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                val trackWidth = maxWidth
                val freezeDim = if (battle.isTimelineFrozen) 0.45f else 1.0f
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val trackY = size.height * 0.50f
                    val trackH = 8.dp.toPx()
                    val comX = size.width * (IP_COM_POINT / 100f)

                    drawRoundRect(
                        color = StoneSurfaceHigh.copy(alpha = freezeDim),
                        topLeft = Offset(0f, trackY - trackH / 2f),
                        size = Size(comX, trackH),
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(AmberGold.copy(alpha = 0.72f * freezeDim), BloodBright.copy(alpha = 0.88f * freezeDim)),
                            startX = comX,
                            endX = size.width,
                        ),
                        topLeft = Offset(comX, trackY - trackH / 2f),
                        size = Size(size.width - comX, trackH),
                    )
                    drawLine(
                        color = AmberGlow,
                        start = Offset(comX, 1.dp.toPx()),
                        end = Offset(comX, size.height - 1.dp.toPx()),
                        strokeWidth = 1.8.dp.toPx(),
                    )
                    drawLine(
                        color = ParchmentWhite,
                        start = Offset(size.width - 2.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width - 2.dp.toPx(), size.height - 1.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                    )
                }

                val livingHud = battle.enemies.filter { it.alive }
                livingHud.forEachIndexed { idx, foe ->
                    val isSelected = foe.slotId == battle.selectedEnemySlotId
                    val eFrac = (foe.ip.ipProgress / 100f).coerceIn(0.03f, 0.97f)
                    val pSize = if (isSelected) 22.dp else 19.dp
                    val eBorder = when {
                        foe.ip.stalled -> Color(0xFF7BE8C7)
                        foe.ip.inActZone -> BloodBright
                        isSelected -> AmberGlow
                        else -> EmberCrimson
                    }
                    val xDp = (trackWidth * eFrac - pSize / 2f).coerceIn(0.dp, (trackWidth - pSize).coerceAtLeast(0.dp))
                    IpPortraitBadge(
                        isHero = false,
                        archetype = foe.archetype,
                        borderColor = eBorder,
                        isActive = isSelected || foe.ip.inActZone,
                        size = pSize,
                        contentDesc = foe.name,
                        modifier = Modifier.offset(x = xDp, y = 12.dp + (2.dp * (idx % 2))),
                    )
                }

                val hFrac = (battle.heroIp.ipProgress / 100f).coerceIn(0.03f, 0.97f)
                val hSize = 22.dp
                val hBorder = if (battle.heroIp.inActZone) AmberGlow else ParchmentWhite
                val hxDp = (trackWidth * hFrac - hSize / 2f).coerceIn(0.dp, (trackWidth - hSize).coerceAtLeast(0.dp))
                IpPortraitBadge(
                    isHero = true,
                    borderColor = hBorder,
                    isActive = battle.heroIp.inActZone,
                    size = hSize,
                    contentDesc = "Kael",
                    modifier = Modifier.offset(x = hxDp, y = 0.dp),
                )
            }
        }
    }
}

@Composable
private fun BuffChipsRow(buffs: BuffState, modifier: Modifier = Modifier) {
    if (!buffs.anyActive) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (buffs.atkTurns > 0) {
            BuffPill(label = "ATQ+ ${buffs.atkTurns}t", color = Color(0xFFFF7A3D))
        }
        if (buffs.defTurns > 0) {
            BuffPill(label = "DEF+ ${buffs.defTurns}t", color = AmberGlow)
        }
        if (buffs.spdTurns > 0) {
            BuffPill(label = "VEL+ ${buffs.spdTurns}t", color = Color(0xFF4BE8B5))
        }
    }
}

@Composable
private fun BuffPill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.20f),
        shape = RoundedCornerShape(4.dp),
        border = androidx.compose.foundation.BorderStroke(0.8.dp, color.copy(alpha = 0.85f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun HeroCompactPanel(
    hud: HudSnapshot,
    modifier: Modifier = Modifier,
) {
    val hpFrac = (hud.stats.hp.toFloat() / hud.stats.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val furyFrac = (hud.stats.fury.toFloat() / hud.stats.maxFury.coerceAtLeast(1)).coerceIn(0f, 1f)
    val mpFrac = (hud.stats.mp.toFloat() / hud.stats.maxMp.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        color = IronDark.copy(alpha = 0.84f),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MistOutline.copy(alpha = 0.85f)),
        modifier = modifier.widthIn(min = 186.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Kael Nv.${hud.stats.level}", style = MaterialTheme.typography.titleSmall, color = ParchmentWhite)
                Text("${hud.stats.hp}/${hud.stats.maxHp}", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
            }
            StatBar(fraction = hpFrac, fill = EmberCrimson, heightDp = 6)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("SP", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                StatBar(fraction = if (hud.debugInfiniteMpSp) 1f else furyFrac, fill = AmberGold, heightDp = 4, modifier = Modifier.weight(1f))
                Text(if (hud.debugInfiniteMpSp) "∞" else "${hud.stats.fury}", style = MaterialTheme.typography.labelSmall, color = if (hud.debugInfiniteMpSp) StealthEmerald else AshMuted)
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("MP", style = MaterialTheme.typography.labelSmall, color = ManaSlateBlue)
                StatBar(fraction = if (hud.debugInfiniteMpSp) 1f else mpFrac, fill = ManaSlateBlue, heightDp = 4, modifier = Modifier.weight(1f))
                Text(if (hud.debugInfiniteMpSp) "∞" else "${hud.stats.mp}", style = MaterialTheme.typography.labelSmall, color = if (hud.debugInfiniteMpSp) StealthEmerald else AshMuted)
            }
            hud.battle?.let { BuffChipsRow(buffs = it.heroBuffs) }
        }
    }
}

@Composable
private fun EnemyGroupPanel(
    battle: BattleHudInfo,
    onSelectTarget: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val group = battle.enemies
    if (group.size <= 1) {
        EnemyStatusCard(battle = battle, modifier = modifier)
        return
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        group.forEach { foe ->
            val selected = foe.slotId == battle.selectedEnemySlotId && foe.alive
            val hpFrac = if (!foe.alive) 0f else if (foe.hpKnown) (foe.hp.toFloat() / foe.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) else 1f
            val hpText = when {
                !foe.alive -> "Abatido"
                foe.hpKnown -> "${foe.hp}/${foe.maxHp}"
                else -> "???/???"
            }
            val elemColor = Color(foe.element.colorHex)
            val weakColor = Color(foe.weakness.colorHex)
            val borderCol = when {
                !foe.alive -> MistOutline.copy(alpha = 0.25f)
                foe.ip.inActZone -> BloodBright
                selected -> AmberGlow
                else -> MistOutline.copy(alpha = 0.48f)
            }
            val bgAlpha = if (!foe.alive) 0.40f else if (selected) 0.92f else 0.72f
            Surface(
                onClick = { if (foe.alive) onSelectTarget(foe.slotId) },
                enabled = foe.alive,
                color = IronDark.copy(alpha = bgAlpha),
                shape = RoundedCornerShape(9.dp),
                border = androidx.compose.foundation.BorderStroke(if (selected || foe.ip.inActZone) 1.6.dp else 1.dp, borderCol),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("battle_target_slot_${foe.slotId}")
                    .semantics { contentDescription = "Alvo ${foe.name}, $hpText" },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (selected) {
                                Text("▸", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGlow)
                            }
                            Text(
                                text = if (foe.isBossCore) "${foe.name} ★" else foe.name,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                color = if (foe.alive) ParchmentWhite else AshMuted.copy(alpha = 0.55f),
                                maxLines = 1,
                            )
                        }
                        if (foe.stunTurns > 0 && foe.alive) {
                            Text("ATORDOADO!", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = Color(0xFFFFD84D))
                        } else if (foe.isMissStunned && foe.alive) {
                            Text("EXPOSTO!", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = Color(0xFFFFB84D))
                        } else if (foe.ip.inActZone && foe.alive) {
                            Text("ACT!", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = BloodBright)
                        } else {
                            Text(
                                text = hpText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = when {
                                    !foe.alive -> AshMuted.copy(alpha = 0.45f)
                                    foe.hpKnown -> BloodBright
                                    else -> AshMuted
                                },
                            )
                        }
                    }
                    StatBar(
                        fraction = hpFrac,
                        fill = when {
                            !foe.alive -> StoneSurfaceHigh
                            foe.isBossCore -> Color(0xFFA6F24B)
                            foe.hpKnown -> BloodBright
                            else -> Color(0xFF3A3F4B)
                        },
                        heightDp = 5,
                    )
                    if (foe.alive && foe.buffs.anyActive) {
                        BuffChipsRow(buffs = foe.buffs)
                    }
                    if (selected) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                ElementSymbolIcon(element = foe.element, size = 13.dp)
                                Text(foe.element.displayName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = elemColor)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Fraq:", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = AshMuted)
                                ElementSymbolIcon(element = foe.weakness, size = 13.dp)
                                Text(foe.weakness.displayName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = weakColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnemyStatusCard(
    battle: BattleHudInfo,
    modifier: Modifier = Modifier,
) {
    val hpKnown = battle.enemyHpKnown
    val hpFrac = if (hpKnown) (battle.enemyHp.toFloat() / battle.enemyMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f) else 1f
    val hpText = if (hpKnown) "${battle.enemyHp}/${battle.enemyMaxHp}" else "???/???"
    val elemColor = Color(battle.enemyElement.colorHex)
    val weakColor = Color(battle.enemyWeakness.colorHex)
    Surface(
        color = IronDark.copy(alpha = 0.88f),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (battle.enemyIp.inActZone) elemColor else EmberCrimson.copy(alpha = 0.65f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(battle.enemyName, style = MaterialTheme.typography.titleMedium, color = ParchmentWhite, maxLines = 1)
                Text(
                    text = hpText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (hpKnown) BloodBright else AshMuted,
                )
            }
            StatBar(
                fraction = hpFrac,
                fill = if (hpKnown) BloodBright else Color(0xFF3A3F4B),
                heightDp = 7,
            )
            battle.enemies.firstOrNull { it.slotId == battle.selectedEnemySlotId }?.let {
                if (it.buffs.anyActive) BuffChipsRow(buffs = it.buffs)
            }
            // Compact elemental affinity & weakness badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ElementSymbolIcon(element = battle.enemyElement, size = 16.dp)
                    Text(
                        text = battle.enemyElement.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = elemColor,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Fraqueza:",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = AshMuted,
                    )
                    ElementSymbolIcon(element = battle.enemyWeakness, size = 16.dp)
                    Text(
                        text = battle.enemyWeakness.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = weakColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBar(fraction: Float, fill: Color, heightDp: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(StoneSurfaceHigh),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(fill),
        )
    }
}

@Composable
private fun VirtualThumbstick(
    onChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    outerRadiusDp: Dp = 54.dp,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(outerRadiusDp * 2)
            .clip(CircleShape)
            .background(IronDark.copy(alpha = 0.50f))
            .border(1.5.dp, MistOutline.copy(alpha = 0.78f), CircleShape)
            .pointerInput(Unit) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.width * 0.36f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()

                    fun updateKnob(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                        val clamped = if (dist > maxR) delta * (maxR / dist) else delta
                        knobOffset = clamped
                        // Subtle smooth response curve (quadratic near center for gentle walking, crisp sprint at edge)
                        val nx = clamped.x / maxR
                        val ny = clamped.y / maxR
                        onChange(nx, ny)
                    }

                    updateKnob(down.position)
                    do {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull { it.id == down.id }
                        if (pointer != null && pointer.pressed) {
                            pointer.consume()
                            updateKnob(pointer.position)
                        } else {
                            break
                        }
                    } while (true)

                    knobOffset = Offset.Zero
                    onChange(0f, 0f)
                }
            }
            .semantics { contentDescription = "Direcional virtual de movimento" },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val activeMag = (hypot(knobOffset.x.toDouble(), knobOffset.y.toDouble()).toFloat() / (size.width * 0.36f)).coerceIn(0f, 1f)
            // Outer guide ring
            drawCircle(
                color = AmberGold.copy(alpha = 0.14f + activeMag * 0.25f),
                radius = size.minDimension * 0.34f,
                center = c,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            // Inner tether line
            if (activeMag > 0.08f) {
                drawLine(
                    color = AmberGold.copy(alpha = 0.48f),
                    start = c,
                    end = c + knobOffset,
                    strokeWidth = 3.dp.toPx(),
                )
            }
            drawCircle(color = MistOutline.copy(alpha = 0.35f), radius = size.minDimension * 0.13f, center = c)
            drawCircle(color = IronDark.copy(alpha = 0.72f), radius = size.minDimension * 0.21f, center = c + knobOffset)
            drawCircle(color = AmberGold.copy(alpha = 0.78f + activeMag * 0.22f), radius = size.minDimension * 0.17f, center = c + knobOffset)
        }
    }
}

@Composable
private fun BattleVictoryOverlay(
    result: com.example.game.world.BattleVictoryResult,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    navEnabled: Boolean = true,
    showGamepadHints: Boolean = false,
    onContinue: () -> Unit,
) {
    LaunchedEffect(gamepadEvents, navEnabled) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            if (ev == GamepadNavEvent.CONFIRM || ev == GamepadNavEvent.BACK || ev == GamepadNavEvent.START) {
                onContinue()
            }
        }
    }
    val metrics = LocalGameUiMetrics.current
    val isSingleCol = metrics.isPortrait || metrics.width < 520.dp
    val isMaxLevel = result.newLevel >= com.example.game.world.RpgCatalog.MAX_HERO_LEVEL || result.xpToNext <= 0
    val xpFraction = if (isMaxLevel) 1f else (result.xp.toFloat() / result.xpToNext.coerceAtLeast(1)).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isSingleCol) {
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.70f)),
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.Transparent, ObsidianVoid.copy(alpha = 0.62f)),
                    )
                },
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = metrics.padH, vertical = metrics.padV),
    ) {
        Surface(
            color = IronDark.copy(alpha = 0.93f),
            shape = RoundedCornerShape(metrics.corner(14.dp)),
            border = androidx.compose.foundation.BorderStroke(
                width = if (result.leveledUp) 1.5.dp else 1.dp,
                color = if (result.leveledUp) AmberGlow else AmberGold.copy(alpha = 0.72f),
            ),
            modifier = if (isSingleCol) {
                Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(0.96f)
            } else {
                Modifier
                    .align(Alignment.CenterEnd)
                    .widthIn(min = 260.dp, max = 476.dp)
                    .fillMaxWidth(0.58f)
            },
        ) {
            if (isSingleCol) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = metrics.s(14.dp, min = 9.dp),
                            vertical = metrics.s(12.dp, min = 8.dp),
                        ),
                    verticalArrangement = Arrangement.spacedBy(metrics.s(7.dp, min = 4.dp)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "VITÓRIA",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                letterSpacing = (1.6f * metrics.fontScale).sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = AmberGlow,
                        )
                        if (result.leveledUp) {
                            Surface(
                                color = AmberGold.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(metrics.corner(14.dp)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, AmberGlow),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = metrics.s(7.dp, min = 4.dp), vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(metrics.s(12.dp, min = 9.dp)))
                                    Text(
                                        text = "NV ${result.oldLevel}→${result.newLevel}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = AmberGlow,
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = if (result.enemyCount > 1) "${result.enemyName} abatidos" else "${result.enemyName} abatido",
                        style = MaterialTheme.typography.labelSmall,
                        color = AshMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (result.leveledUp) {
                        Surface(
                            color = AmberGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(metrics.corner(6.dp)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.50f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = metrics.s(8.dp, min = 5.dp), vertical = metrics.s(4.dp, min = 2.dp))) {
                                Text(
                                    text = "NÍVEL SUBIU! +${result.maxHpGained} PV · +${result.mpGained} MP",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AmberGlow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (result.unlockedSpSkillName != null) {
                                    Text(
                                        text = "Nova SP: ${result.unlockedSpSkillName}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFF72EFDD),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp))) {
                        VictoryStatChip("Moedas", "+${result.coinsGained}", "Tot ${result.totalCoins}", AmberGlow, Modifier.weight(1f))
                        VictoryStatChip("EXP", "+${result.xpGained}", "Nv ${result.newLevel}", StealthEmerald, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 4.dp))) {
                        VictoryStatChip("SP", if (result.leveledUp) "MÁX" else "+${result.spGained}", "Arma", Color(0xFFFFB74D), Modifier.weight(1f))
                        VictoryStatChip("MP", "+${result.mpGained}", "Magia", Color(0xFF4CC9F0), Modifier.weight(1f))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("EXP", style = MaterialTheme.typography.labelSmall, color = StealthEmerald)
                            Text(
                                text = if (isMaxLevel) "NV. MÁX. (99)" else "${result.xp}/${result.xpToNext}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMaxLevel) AmberGlow else ParchmentWhite,
                            )
                        }
                        StatBar(fraction = xpFraction, fill = StealthEmerald, heightDp = 6)
                    }
                    if (result.dropsGained.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("DROPS", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp), color = AshMuted)
                            result.dropsGained.take(3).forEach { dropName ->
                                val isKey = dropName.contains("Glândula", ignoreCase = true) || dropName.contains("Coração", ignoreCase = true)
                                val dropColor = if (isKey) Color(0xFF63F0FF) else ParchmentWhite
                                Surface(
                                    color = StoneSurfaceHigh.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(metrics.corner(6.dp)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isKey) Color(0xFF63F0FF).copy(alpha = 0.75f) else MistOutline.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = metrics.s(8.dp, min = 5.dp), vertical = metrics.s(4.dp, min = 2.dp)),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(if (isKey) Icons.Default.AcUnit else Icons.Default.AutoAwesome, contentDescription = null, tint = dropColor, modifier = Modifier.size(metrics.s(13.dp, min = 10.dp)))
                                        Text(dropName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isKey) FontWeight.Bold else FontWeight.Normal), color = dropColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = IronDark),
                        shape = RoundedCornerShape(metrics.corner(10.dp)),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(metrics.buttonHeight)
                            .gamepadFocusHighlight(showGamepadHints, RoundedCornerShape(metrics.corner(10.dp)), Color.White, scaleWhenFocused = 1.02f)
                            .testTag("victory_continue_button"),
                    ) {
                        Text("Concluir", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp))
                    }
                }
            } else {
                Row(
                    modifier = Modifier.padding(
                        horizontal = metrics.s(16.dp, min = 9.dp),
                        vertical = metrics.s(12.dp, min = 7.dp),
                    ),
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(14.dp, min = 7.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1.0f),
                        verticalArrangement = Arrangement.spacedBy(metrics.s(7.dp, min = 4.dp)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "VITÓRIA",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    letterSpacing = (1.8f * metrics.fontScale).sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = AmberGlow,
                            )
                            if (result.leveledUp) {
                                Surface(
                                    color = AmberGold.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(metrics.corner(14.dp)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberGlow),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = metrics.s(7.dp, min = 4.dp), vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(metrics.s(12.dp, min = 9.dp)))
                                        Text(
                                            text = "NV ${result.oldLevel}→${result.newLevel}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = AmberGlow,
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = if (result.enemyCount > 1) "${result.enemyName} abatidos" else "${result.enemyName} abatido",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (result.leveledUp) {
                            Surface(
                                color = AmberGold.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(metrics.corner(6.dp)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.50f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = metrics.s(8.dp, min = 5.dp), vertical = metrics.s(4.dp, min = 2.dp))) {
                                    Text(
                                        text = "NÍVEL SUBIU! +${result.maxHpGained} PV · +${result.mpGained} MP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = AmberGlow,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (result.unlockedSpSkillName != null) {
                                        Text(
                                            text = "Nova SP: ${result.unlockedSpSkillName}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color(0xFF72EFDD),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("EXP", style = MaterialTheme.typography.labelSmall, color = StealthEmerald)
                                Text(
                                    text = if (isMaxLevel) "NV. MÁX. (99)" else "${result.xp}/${result.xpToNext}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMaxLevel) AmberGlow else ParchmentWhite,
                                )
                            }
                            StatBar(fraction = xpFraction, fill = StealthEmerald, heightDp = 6)
                        }

                        Button(
                            onClick = onContinue,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = IronDark),
                            shape = RoundedCornerShape(metrics.corner(10.dp)),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(metrics.buttonHeight)
                                .gamepadFocusHighlight(showGamepadHints, RoundedCornerShape(metrics.corner(10.dp)), Color.White, scaleWhenFocused = 1.02f)
                                .testTag("victory_continue_button"),
                        ) {
                            Text(
                                text = "Concluir",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1.05f),
                        verticalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp)),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp))) {
                            VictoryStatChip("Moedas", "+${result.coinsGained}", "Tot ${result.totalCoins}", AmberGlow, Modifier.weight(1f))
                            VictoryStatChip("EXP", "+${result.xpGained}", "Nv ${result.newLevel}", StealthEmerald, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(metrics.s(6.dp, min = 3.dp))) {
                            VictoryStatChip("SP", if (result.leveledUp) "MÁX" else "+${result.spGained}", "Arma", Color(0xFFFFB74D), Modifier.weight(1f))
                            VictoryStatChip("MP", "+${result.mpGained}", "Magia", Color(0xFF4CC9F0), Modifier.weight(1f))
                        }

                        if (result.dropsGained.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "DROPS",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                                    color = AshMuted,
                                )
                                result.dropsGained.take(3).forEach { dropName ->
                                    val isKey = dropName.contains("Glândula", ignoreCase = true) ||
                                        dropName.contains("Coração", ignoreCase = true)
                                    val dropColor = if (isKey) Color(0xFF63F0FF) else ParchmentWhite
                                    Surface(
                                        color = StoneSurfaceHigh.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(metrics.corner(6.dp)),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (isKey) Color(0xFF63F0FF).copy(alpha = 0.75f) else MistOutline.copy(alpha = 0.45f),
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = metrics.s(8.dp, min = 4.dp), vertical = metrics.s(4.dp, min = 2.dp)),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isKey) Icons.Default.AcUnit else Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = dropColor,
                                                modifier = Modifier.size(metrics.s(13.dp, min = 10.dp)),
                                            )
                                            Text(
                                                text = dropName,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isKey) FontWeight.Bold else FontWeight.Normal),
                                                color = dropColor,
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
            }
        }
    }
}

@Composable
private fun VictoryStatChip(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalGameUiMetrics.current
    Surface(
        color = BarkSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(metrics.corner(8.dp)),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.40f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = metrics.s(8.dp, min = 4.dp), vertical = metrics.s(5.dp, min = 3.dp))) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = AshMuted, maxLines = 1)
                Text(text = sub, style = MaterialTheme.typography.labelSmall, color = ParchmentWhite.copy(alpha = 0.65f), maxLines = 1)
            }
            Text(text = value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun EndOverlay(
    victory: Boolean,
    level: Int,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    navEnabled: Boolean = true,
    showGamepadHints: Boolean = false,
    onRestart: () -> Unit,
) {
    LaunchedEffect(gamepadEvents, navEnabled) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            if (ev == GamepadNavEvent.CONFIRM || ev == GamepadNavEvent.START) onRestart()
        }
    }
    val metrics = LocalGameUiMetrics.current
    val accent = if (victory) StealthEmerald else BloodBright
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.72f))
            .padding(metrics.s(24.dp, min = 10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = BarkSurface,
            shape = RoundedCornerShape(metrics.corner(14.dp)),
            border = androidx.compose.foundation.BorderStroke(1.dp, accent),
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(metrics.s(20.dp, min = 12.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(metrics.s(12.dp, min = 6.dp)),
            ) {
                Text(
                    text = stringResource(if (victory) R.string.lab_victory else R.string.battle_defeat),
                    style = MaterialTheme.typography.headlineSmall,
                    color = accent,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (victory) stringResource(R.string.lab_victory_sub) else "Você alcançou o Nível $level na floresta.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentWhite,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = IronDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.buttonHeight)
                        .gamepadFocusHighlight(showGamepadHints, RoundedCornerShape(metrics.buttonHeight / 2f), Color.White, scaleWhenFocused = 1.02f)
                        .testTag("end_restart_button"),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)))
                    Spacer(modifier = Modifier.width(metrics.s(8.dp, min = 4.dp)))
                    Text(stringResource(R.string.btn_restart).uppercase(), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ControlBadge(icon: ImageVector, label: String, active: Boolean) {
    val metrics = LocalGameUiMetrics.current
    Surface(
        color = if (active) AmberGold.copy(alpha = 0.24f) else IronDark.copy(alpha = 0.62f),
        shape = RoundedCornerShape(metrics.corner(16.dp)),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) AmberGold else MistOutline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = metrics.s(8.dp, min = 5.dp), vertical = metrics.s(4.dp, min = 2.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = if (active) AmberGlow else AshMuted, modifier = Modifier.size(metrics.s(12.dp, min = 9.dp)))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) AmberGlow else AshMuted, maxLines = 1)
        }
    }
}

@Composable
private fun OpeningStoryOverlay(
    hud: HudSnapshot,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    navEnabled: Boolean = true,
    showGamepadHints: Boolean = false,
    onSkip: () -> Unit,
) {
    LaunchedEffect(gamepadEvents, navEnabled) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            if (ev == GamepadNavEvent.CONFIRM || ev == GamepadNavEvent.BACK || ev == GamepadNavEvent.START) {
                onSkip()
            }
        }
    }
    val metrics = LocalGameUiMetrics.current
    Box(modifier = Modifier.fillMaxSize()) {
        val barH = (metrics.height * 0.055f).coerceIn(10.dp, 32.dp)
        val bottomBarH = (metrics.height * 0.068f).coerceIn(12.dp, 40.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barH)
                .align(Alignment.TopCenter)
                .background(ObsidianVoid.copy(alpha = 0.90f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bottomBarH)
                .align(Alignment.BottomCenter)
                .background(ObsidianVoid.copy(alpha = 0.90f)),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = metrics.padH, vertical = metrics.padV),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hud.storyCaptionText.isNotEmpty()) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(metrics.corner(10.dp)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f, fill = false).padding(end = metrics.gap),
                ) {
                    Text(
                        text = hud.storyCaptionText.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (1.6f * metrics.fontScale).sp,
                        ),
                        color = AmberGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(
                            horizontal = metrics.s(12.dp, min = 6.dp),
                            vertical = metrics.s(6.dp, min = 3.dp),
                        ),
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Surface(
                onClick = onSkip,
                color = ObsidianVoid.copy(alpha = 0.72f),
                shape = RoundedCornerShape(metrics.buttonHeight / 2f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MistOutline.copy(alpha = 0.65f)),
                modifier = Modifier
                    .heightIn(min = metrics.buttonHeight)
                    .testTag("skip_opening_button"),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = metrics.s(14.dp, min = 8.dp),
                        vertical = metrics.s(8.dp, min = 3.dp),
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Pular", style = MaterialTheme.typography.labelMedium, color = ParchmentWhite, maxLines = 1)
                    Icon(Icons.Default.SkipNext, contentDescription = "Pular introdução", tint = AmberGlow, modifier = Modifier.size(metrics.s(18.dp, min = 13.dp)))
                }
            }
        }

        if (hud.storySubtitleText.isNotEmpty()) {
            Surface(
                color = ObsidianVoid.copy(alpha = 0.76f),
                shape = RoundedCornerShape(metrics.corner(12.dp)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = metrics.s(24.dp, min = 10.dp), vertical = metrics.s(16.dp, min = 8.dp))
                    .heightIn(max = metrics.height * 0.32f),
            ) {
                Text(
                    text = hud.storySubtitleText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontStyle = FontStyle.Italic,
                        letterSpacing = (0.4f * metrics.fontScale).sp,
                    ),
                    color = ParchmentWhite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = metrics.s(18.dp, min = 9.dp),
                            vertical = metrics.s(10.dp, min = 5.dp),
                        ),
                )
            }
        }
    }
}

@Composable
private fun CutsceneOverlay(
    hud: HudSnapshot,
    gamepadEvents: SharedFlow<GamepadNavEvent>? = null,
    navEnabled: Boolean = true,
    showGamepadHints: Boolean = false,
    onDismissDialogue: () -> Unit,
    onContinueExploring: () -> Unit,
    onEnterGrotto: () -> Unit,
    onRestart: () -> Unit,
) {
    val canDismissDialogue = hud.dialogueCanDismiss
    LaunchedEffect(gamepadEvents, navEnabled, canDismissDialogue) {
        if (!navEnabled || gamepadEvents == null) return@LaunchedEffect
        gamepadEvents.collect { ev ->
            if (canDismissDialogue && (ev == GamepadNavEvent.CONFIRM || ev == GamepadNavEvent.START || ev == GamepadNavEvent.BACK)) {
                onDismissDialogue()
            }
        }
    }
    val metrics = LocalGameUiMetrics.current
    Box(modifier = Modifier.fillMaxSize()) {
        val barH = (metrics.height * 0.05f).coerceIn(8.dp, 30.dp)
        val bottomBarH = (metrics.height * 0.06f).coerceIn(10.dp, 34.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barH)
                .align(Alignment.TopCenter)
                .background(ObsidianVoid.copy(alpha = 0.88f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bottomBarH)
                .align(Alignment.BottomCenter)
                .background(ObsidianVoid.copy(alpha = 0.88f)),
        )

        AnimatedVisibility(
            visible = hud.dialogueText.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(
                    horizontal = metrics.s(22.dp, min = 8.dp),
                    vertical = metrics.s(28.dp, min = 10.dp),
                ),
        ) {
            if (hud.dialogueSubtle) {
                Text(
                    text = hud.dialogueText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontStyle = FontStyle.Italic,
                        letterSpacing = (0.9f * metrics.fontScale).sp,
                    ),
                    color = ParchmentWhite.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center,
                )
            } else {
                val canDismiss = hud.dialogueCanDismiss
                val stackDialogue = metrics.isPortrait || metrics.isCompactW
                Surface(
                    color = IronDark.copy(alpha = 0.91f),
                    shape = RoundedCornerShape(metrics.corner(12.dp)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .widthIn(max = if (metrics.isPortrait) 460.dp else 560.dp)
                        .heightIn(max = metrics.height * 0.36f)
                        .fillMaxWidth()
                        .let { base ->
                            if (canDismiss) base.clickable(onClick = onDismissDialogue) else base
                        },
                ) {
                    if (stackDialogue) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    horizontal = metrics.s(14.dp, min = 9.dp),
                                    vertical = metrics.s(11.dp, min = 7.dp),
                                ),
                            verticalArrangement = Arrangement.spacedBy(metrics.s(7.dp, min = 4.dp)),
                        ) {
                            if (hud.dialogueSpeaker.isNotEmpty()) {
                                Text(
                                    text = hud.dialogueSpeaker.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = (1.0f * metrics.fontScale).sp),
                                    color = AmberGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = hud.dialogueText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ParchmentWhite,
                            )
                            if (canDismiss) {
                                Button(
                                    onClick = onDismissDialogue,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                        horizontal = metrics.s(16.dp, min = 10.dp),
                                        vertical = 4.dp,
                                    ),
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = IronDark),
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .height(metrics.buttonHeight)
                                        .gamepadFocusHighlight(showGamepadHints, RoundedCornerShape(metrics.buttonHeight / 2f), Color.White, scaleWhenFocused = 1.02f)
                                        .testTag("dialogue_continue_button"),
                                ) {
                                    Text(if (hud.dialogueHasMore) "Próximo" else "Fechar", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    horizontal = metrics.s(18.dp, min = 10.dp),
                                    vertical = metrics.s(12.dp, min = 7.dp),
                                ),
                            horizontalArrangement = Arrangement.spacedBy(metrics.s(14.dp, min = 8.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(metrics.s(4.dp, min = 2.dp))) {
                                if (hud.dialogueSpeaker.isNotEmpty()) {
                                    Text(
                                        text = hud.dialogueSpeaker.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = (1.0f * metrics.fontScale).sp),
                                        color = AmberGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = hud.dialogueText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ParchmentWhite,
                                )
                            }
                            if (canDismiss) {
                                Button(
                                    onClick = onDismissDialogue,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                        horizontal = metrics.s(16.dp, min = 10.dp),
                                        vertical = 4.dp,
                                    ),
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = IronDark),
                                    modifier = Modifier
                                        .height(metrics.buttonHeight)
                                        .gamepadFocusHighlight(showGamepadHints, RoundedCornerShape(metrics.buttonHeight / 2f), Color.White, scaleWhenFocused = 1.02f)
                                        .testTag("dialogue_continue_button"),
                                ) {
                                    Text(if (hud.dialogueHasMore) "Próximo" else "Fechar", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
