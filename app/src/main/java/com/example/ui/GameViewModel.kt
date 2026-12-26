package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.game.audio.GameAudioEngine
import com.example.game.engine.ForestRpgRenderer
import com.example.game.input.GameInputController
import com.example.game.input.GamepadNavEvent
import com.example.game.world.BattleAction
import com.example.game.world.GamePhase
import com.example.game.world.GameSaveStore
import com.example.game.world.GameSettings
import com.example.game.world.GameSettingsStore
import com.example.game.world.GraphicsPreset
import com.example.game.world.HudSnapshot
import com.example.game.world.InputDeviceMode
import com.example.game.world.SaveSlotSummary
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class MenuTabRequest {
    SKILLS,
    BAG,
    EQUIP,
}

class GameViewModel : ViewModel() {
    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    private val _debugUnlocked = MutableStateFlow(false)
    val debugUnlocked: StateFlow<Boolean> = _debugUnlocked.asStateFlow()

    private val _debugMenuOpen = MutableStateFlow(false)
    val debugMenuOpen: StateFlow<Boolean> = _debugMenuOpen.asStateFlow()

    private val _saveSlots = MutableStateFlow<List<SaveSlotSummary>>(emptyList())
    val saveSlots: StateFlow<List<SaveSlotSummary>> = _saveSlots.asStateFlow()

    private val _savePickerMode = MutableStateFlow<SavePickerMode?>(null)
    val savePickerMode: StateFlow<SavePickerMode?> = _savePickerMode.asStateFlow()

    private val _optionsMenuOpen = MutableStateFlow(false)
    val optionsMenuOpen: StateFlow<Boolean> = _optionsMenuOpen.asStateFlow()

    private val _exitDialogOpen = MutableStateFlow(false)
    val exitDialogOpen: StateFlow<Boolean> = _exitDialogOpen.asStateFlow()

    private val _settings = MutableStateFlow(GameSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _menuReady = MutableStateFlow(false)
    val menuReady: StateFlow<Boolean> = _menuReady.asStateFlow()

    private val _rendererLoadProgress = MutableStateFlow(0f)
    val rendererLoadProgress: StateFlow<Float> = _rendererLoadProgress.asStateFlow()

    private val _rendererAssetsReady = MutableStateFlow(false)
    val rendererAssetsReady: StateFlow<Boolean> = _rendererAssetsReady.asStateFlow()

    private var saveStore: GameSaveStore? = null
    private var settingsStore: GameSettingsStore? = null
    private var recoveryCheckedOnStart = false
    private var cleanExitRequested = false

    private val _gamepadEvents = MutableSharedFlow<GamepadNavEvent>(extraBufferCapacity = 32)
    val gamepadEvents: SharedFlow<GamepadNavEvent> = _gamepadEvents.asSharedFlow()

    private val _requestedMenuTab = MutableStateFlow<MenuTabRequest?>(null)
    val requestedMenuTab: StateFlow<MenuTabRequest?> = _requestedMenuTab.asStateFlow()

    val inputController: GameInputController = GameInputController(
        onPrimaryAction = { renderer.enqueuePrimaryAction() },
        onBattleAction = { action -> renderer.enqueueBattleAction(action) },
        onTogglePause = { renderer.enqueueTogglePause() },
        onInputModeChanged = { mode, joyConnected ->
            _hudState.update { it.copy(inputMode = mode, joystickConnected = joyConnected) }
        },
        onNavEvent = { event ->
            _gamepadEvents.tryEmit(event)
        },
        isUiNavActive = { isUiNavActive() },
        onCameraRecenter = { renderer.enqueueRecenterCamera() },
        onOpenBag = { openMenuAt(MenuTabRequest.BAG) },
        onOpenEquip = { openMenuAt(MenuTabRequest.EQUIP) },
    )

    fun openMenuAt(tab: MenuTabRequest) {
        val phase = _hudState.value.phase
        if (phase == GamePhase.EXPLORE || phase == GamePhase.PAUSED) {
            _requestedMenuTab.value = tab
            if (phase == GamePhase.EXPLORE) {
                renderer.enqueueTogglePause()
            }
        }
    }

    fun consumeRequestedMenuTab() {
        _requestedMenuTab.value = null
    }

    fun isUiNavActive(): Boolean =
        _exitDialogOpen.value ||
            _optionsMenuOpen.value ||
            _savePickerMode.value != null ||
            _debugMenuOpen.value ||
            _hudState.value.shopState != null ||
            _hudState.value.innState != null ||
            _hudState.value.phase != GamePhase.EXPLORE

    val renderer: ForestRpgRenderer = ForestRpgRenderer(
        input = inputController,
        onHudUpdate = { snapshot -> _hudState.value = snapshot },
    ).also { r ->
        r.attachSaveCallbacks(
            onRequestPicker = {
                refreshSaveSlots()
                _savePickerMode.value = SavePickerMode.SAVE
            },
            onSlotsChanged = { refreshSaveSlots() },
        )
    }

    private var audioEngine: GameAudioEngine? = null

    fun attachSaveStore(context: android.content.Context) {
        val store = saveStore ?: GameSaveStore(context.applicationContext).also { saveStore = it }
        renderer.attachSaveStore(store)
        refreshSaveSlots()
        if (!recoveryCheckedOnStart) {
            recoveryCheckedOnStart = true
            if (store.hasPendingAutoResume()) {
                renderer.enqueueRestoreAutoResume()
            }
        }
    }

    fun onAppResumed() {
        cleanExitRequested = false
    }

    fun persistAutoResumeOnBackground() {
        if (cleanExitRequested) return
        val store = saveStore ?: return
        val snap = renderer.getRecoverySnapshot() ?: return
        store.saveAutoResume(snap)
    }

    fun requestExitDialog() {
        _exitDialogOpen.value = true
    }

    fun dismissExitDialog() {
        _exitDialogOpen.value = false
    }

    fun confirmExitApp() {
        cleanExitRequested = true
        _exitDialogOpen.value = false
        saveStore?.markCleanExit()
    }

    fun refreshSaveSlots() {
        val store = saveStore ?: return
        _saveSlots.value = store.listSlotSummaries()
    }

    fun openSavePicker() {
        audioEngine?.playUiSelect()
        refreshSaveSlots()
        _savePickerMode.value = SavePickerMode.SAVE
    }

    fun openLoadPicker() {
        audioEngine?.playUiSelect()
        refreshSaveSlots()
        _savePickerMode.value = SavePickerMode.LOAD
    }

    fun closeSavePicker() {
        audioEngine?.playUiSelect()
        _savePickerMode.value = null
    }

    fun saveToSlot(slot: Int) {
        renderer.enqueueSaveToSlot(slot)
        _savePickerMode.value = null
    }

    fun loadFromSlot(slot: Int) {
        renderer.enqueueLoadFromSlot(slot)
        _savePickerMode.value = null
    }

    fun deleteSaveSlot(slot: Int) {
        saveStore?.deleteSlot(slot)
        refreshSaveSlots()
        renderer.enqueueDeleteSaveSlot(slot)
    }

    fun attachSettingsStore(context: android.content.Context) {
        val store = GameSettingsStore(context.applicationContext)
        settingsStore = store
        val loaded = store.load()
        _settings.value = loaded
        applySettingsToSubsystems(loaded)
    }

    private fun applySettingsToSubsystems(s: GameSettings) {
        renderer.enqueueApplySettings(s)
        audioEngine?.setMasterMuted(s.masterMuted)
        audioEngine?.setMusicVolume(s.musicVolume)
        audioEngine?.setSfxVolume(s.sfxVolume)
    }

    fun updateSettings(newSettings: GameSettings) {
        _settings.value = newSettings
        settingsStore?.save(newSettings)
        applySettingsToSubsystems(newSettings)
    }

    fun applyGraphicsPreset(preset: GraphicsPreset) {
        updateSettings(_settings.value.withPreset(preset))
    }

    fun openOptions() {
        audioEngine?.playUiSelect()
        _optionsMenuOpen.value = true
    }

    fun closeOptions() {
        audioEngine?.playUiSelect()
        _optionsMenuOpen.value = false
    }

    fun playUiSelect() {
        audioEngine?.playUiSelect()
    }

    fun markMenuReady() {
        _menuReady.value = true
    }

    fun onRendererLoadingProgress(progress: Float, ready: Boolean) {
        _rendererLoadProgress.value = progress.coerceIn(0f, 1f)
        if (ready) {
            _rendererAssetsReady.value = true
        }
    }

    fun attachAudioEngine(context: android.content.Context) {
        if (audioEngine == null) {
            val engine = GameAudioEngine(context.applicationContext)
            audioEngine = engine
            val s = _settings.value
            engine.setMasterMuted(s.masterMuted)
            engine.setMusicVolume(s.musicVolume)
            engine.setSfxVolume(s.sfxVolume)
            renderer.attachAudioEngine(engine)
        }
    }

    fun onPauseAudio() { audioEngine?.onPause() }
    fun onResumeAudio() { audioEngine?.onResume() }

    /**
     * Triggered when the secret volume-button sequence (- + - - + -) is entered.
     * Unlocks and opens the Debug panel on first entry; hides and locks it on second entry.
     */
    fun onSecretDebugCodeEntered(): Boolean {
        val next = !_debugUnlocked.value
        _debugUnlocked.value = next
        _debugMenuOpen.value = next
        audioEngine?.playUiSelect()
        return next
    }

    fun openDebugMenu() {
        if (_debugUnlocked.value) _debugMenuOpen.value = true
    }

    fun closeDebugMenu() {
        _debugMenuOpen.value = false
    }

    fun hideDebugButton() {
        _debugMenuOpen.value = false
        _debugUnlocked.value = false
    }

    fun debugSelectStage(stage: com.example.game.world.DebugStage) = renderer.enqueueDebugSelectStage(stage)
    fun debugTeleport(target: com.example.game.world.DebugTeleport) = renderer.enqueueDebugTeleport(target)
    fun debugKillAllMonsters() = renderer.enqueueDebugKillAllMonsters()
    fun debugRespawnMonsters() = renderer.enqueueDebugRespawnMonsters()
    fun debugGrantAllDrops() = renderer.enqueueDebugGrantAllDrops()
    fun debugMaxLevelSkills() = renderer.enqueueDebugMaxLevelSkills()
    fun debugLevelUp10() = renderer.enqueueDebugLevelUp(10)
    fun debugMonsterLevelUp10() = renderer.enqueueDebugMonsterLevelUp(10)
    fun debugResetMonsterLevel() = renderer.enqueueDebugResetMonsterLevel()
    fun debugToggleInfiniteMpSp() = renderer.enqueueDebugToggleInfiniteMpSp()
    fun debugRestoreAll() = renderer.enqueueDebugRestoreAll()
    fun debugOpenDoor() = renderer.enqueueDebugOpenDoor()
    fun debugWinBattle() = renderer.enqueueDebugWinBattle()
    fun debugSetFieldLeader(actor: com.example.game.world.PartyActor) = renderer.enqueueDebugSetFieldLeader(actor)

    fun startGame() {
        cleanExitRequested = false
        saveStore?.clearAutoResume()
        renderer.enqueueStart()
    }

    fun startStory() {
        cleanExitRequested = false
        saveStore?.clearAutoResume()
        renderer.enqueueStartStory()
    }

    fun skipOpeningCutscene() = renderer.enqueueSkipOpening()

    fun continueSavedGame() = openLoadPicker()

    fun enterGrotto() = renderer.enqueueEnterGrotto()

    fun restartGame() {
        cleanExitRequested = false
        saveStore?.clearAutoResume()
        renderer.enqueueRestart()
    }

    fun togglePause() = renderer.enqueueTogglePause()

    fun primaryAction() = renderer.enqueuePrimaryAction()

    fun selectBattleAction(action: BattleAction) = renderer.enqueueBattleAction(action)

    fun selectBattleSkill(skillId: String) = renderer.enqueueBattleSkill(skillId)

    fun selectBattleTarget(slotId: Int) = renderer.enqueueSelectBattleTarget(slotId)

    fun cycleBattleTarget(delta: Int) = renderer.enqueueCycleBattleTarget(delta)

    fun confirmBattleVictory() = renderer.enqueueConfirmVictory()

    fun toggleAutoBattle() = renderer.enqueueToggleAutoBattle()

    fun setTouchStick(x: Float, y: Float) = inputController.setTouchStick(x, y)

    fun addTouchCameraDrag(deltaRad: Float) = inputController.addTouchCameraDrag(deltaRad)

    fun nudgeCamera(deltaRad: Float) = renderer.enqueueCameraNudge(deltaRad)

    fun onExploreTap(normX: Float, normY: Float) = renderer.enqueueTapWorld(normX, normY)

    fun dismissDoorThreshold() = renderer.enqueueDismissDoorOverlay()

    fun useConsumable(itemId: String) = renderer.enqueueUseConsumable(itemId)

    fun useSkillInMenu(skillId: String) = renderer.enqueueUseSkillInMenu(skillId)

    fun equipGear(slot: com.example.game.world.EquipSlot, itemId: String?) = renderer.enqueueEquipGear(slot, itemId)

    fun shopBuyItem(offerId: String) = renderer.enqueueShopBuy(offerId)

    fun shopSellEquip(equipId: String) = renderer.enqueueShopSellEquip(equipId)

    fun shopSellDrop(dropId: String) = renderer.enqueueShopSellDrop(dropId)

    fun closeShop() = renderer.enqueueCloseShop()

    fun confirmInnRest() = renderer.enqueueConfirmInnRest()

    fun closeInn() = renderer.enqueueCloseInn()

    fun advanceDialogue() = renderer.enqueueAdvanceDialogue()

    fun refreshJoysticks() = inputController.refreshConnectedJoysticks()

    fun clearInputs() = inputController.clearTransient()

    override fun onCleared() {
        super.onCleared()
        audioEngine?.release()
        renderer.release()
    }
}
