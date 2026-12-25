package com.example.game.input

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.example.game.world.BattleAction
import com.example.game.world.InputDeviceMode
import kotlin.math.abs

/**
 * High-level controller navigation & shortcut events routed to whichever screen/modal is active.
 */
enum class GamepadNavEvent {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    CONFIRM,
    BACK,
    START,
    TAB_PREV,
    TAB_NEXT,
    ALT_X,
    ALT_Y,
    OPEN_BAG,
    OPEN_EQUIP,
    TRIGGER_L,
    TRIGGER_R,
    THUMBR,
}

/**
 * Thread-safe unified input state aggregator supporting Touch, Keyboard, and USB/Bluetooth Gamepads.
 * Supports:
 * - Analog Left Stick + D-pad/HAT for movement in Explore and edge/repeat navigation in Menus.
 * - Analog Right Stick (Z/RX yaw + RZ/RY pitch) and L1/R1 for camera rotation in Explore.
 * - Analog Triggers (L2/R2, BRAKE/GAS) with hysteresis edge detection.
 * - Full button mapping for A (confirm/action), B (back/cancel/flee), X/Y (shortcuts),
 *   START/SELECT/MENU (pause/menu), L1/R1 (tabs/targets), and R3 (camera recenter / auto-battle).
 */
class GameInputController(
    private val onPrimaryAction: () -> Unit,
    private val onBattleAction: (BattleAction) -> Unit,
    private val onTogglePause: () -> Unit,
    private val onInputModeChanged: (InputDeviceMode, Boolean) -> Unit,
    private val onNavEvent: (GamepadNavEvent) -> Unit = {},
    private val isUiNavActive: () -> Boolean = { false },
    private val onCameraRecenter: () -> Unit = {},
    private val onOpenBag: () -> Unit = {},
    private val onOpenEquip: () -> Unit = {},
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    @Volatile var touchMoveX = 0f
    @Volatile var touchMoveY = 0f
    @Volatile var touchCamDelta = 0f

    @Volatile private var keyUp = false
    @Volatile private var keyDown = false
    @Volatile private var keyLeft = false
    @Volatile private var keyRight = false
    @Volatile private var keyCamLeft = false
    @Volatile private var keyCamRight = false

    @Volatile private var joyMoveX = 0f
    @Volatile private var joyMoveY = 0f
    @Volatile private var joyCamX = 0f
    @Volatile private var joyCamY = 0f
    @Volatile private var hatX = 0f
    @Volatile private var hatY = 0f
    @Volatile private var joyCamLeftBtn = false
    @Volatile private var joyCamRightBtn = false
    @Volatile private var sprintHeld = false

    // Hysteresis latch state for analog triggers & directional menu navigation
    @Volatile private var triggerLHeld = false
    @Volatile private var triggerRHeld = false
    @Volatile private var lastNavDir: GamepadNavEvent? = null
    @Volatile private var lastNavDirEmitMs: Long = 0L
    @Volatile private var navDirRepeatCount: Int = 0

    @Volatile var lastMode: InputDeviceMode = InputDeviceMode.TOUCH
    @Volatile var joystickConnected: Boolean = false

    private val deadzone = 0.16f
    private val navThreshold = 0.56f
    private val navReleaseThreshold = 0.34f
    private val triggerPressThreshold = 0.55f
    private val triggerReleaseThreshold = 0.35f
    private val navInitialRepeatMs = 310L
    private val navRepeatIntervalMs = 145L

    fun refreshConnectedJoysticks() {
        val hasJoy = InputDevice.getDeviceIds().any { id ->
            val dev = InputDevice.getDevice(id) ?: return@any false
            val src = dev.sources
            ((src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) &&
                !dev.isVirtual
        }
        if (hasJoy != joystickConnected) {
            joystickConnected = hasJoy
            onInputModeChanged(lastMode, joystickConnected)
        }
    }

    private fun markMode(mode: InputDeviceMode) {
        if (lastMode != mode) {
            lastMode = mode
            onInputModeChanged(mode, joystickConnected)
        }
    }

    fun setTouchStick(x: Float, y: Float) {
        touchMoveX = x.coerceIn(-1f, 1f)
        touchMoveY = y.coerceIn(-1f, 1f)
        if (abs(x) > 0.05f || abs(y) > 0.05f) markMode(InputDeviceMode.TOUCH)
    }

    fun addTouchCameraDrag(deltaYawRad: Float) {
        touchCamDelta += deltaYawRad
        markMode(InputDeviceMode.TOUCH)
    }

    fun consumeTouchCameraDelta(): Float {
        val d = touchCamDelta
        touchCamDelta = 0f
        return d
    }

    fun getMoveX(): Float {
        val kb = (if (keyRight) 1f else 0f) - (if (keyLeft) 1f else 0f)
        return (touchMoveX + kb + joyMoveX + hatX).coerceIn(-1f, 1f)
    }

    fun getMoveForward(): Float {
        val kb = (if (keyUp) 1f else 0f) - (if (keyDown) 1f else 0f)
        return (-touchMoveY + kb - joyMoveY - hatY).coerceIn(-1f, 1f)
    }

    fun getCameraTurnRate(): Float {
        val kb = (if (keyCamRight) 1f else 0f) - (if (keyCamLeft) 1f else 0f)
        val btn = (if (joyCamRightBtn) 1f else 0f) - (if (joyCamLeftBtn) 1f else 0f)
        return (kb + btn + joyCamX).coerceIn(-1f, 1f)
    }

    fun getCameraPitchRate(): Float = joyCamY.coerceIn(-1f, 1f)

    fun isSprintHeld(): Boolean = sprintHeld

    /**
     * Call periodically while a menu/modal is active so holding the left stick,
     * HAT D-pad, or D-pad keys smoothly repeats navigation events.
     */
    fun tickNavRepeat(nowMs: Long = clockMs()) {
        val dir = lastNavDir ?: return
        if (!isUiNavActive()) {
            lastNavDir = null
            navDirRepeatCount = 0
            return
        }
        val wait = if (navDirRepeatCount == 0) navInitialRepeatMs else navRepeatIntervalMs
        if (nowMs - lastNavDirEmitMs >= wait) {
            lastNavDirEmitMs = nowMs
            navDirRepeatCount++
            onNavEvent(dir)
        }
    }

    private fun updateHeldNavDirection(dir: GamepadNavEvent?) {
        if (dir == null) {
            lastNavDir = null
            navDirRepeatCount = 0
            return
        }
        if (dir != lastNavDir) {
            lastNavDir = dir
            navDirRepeatCount = 0
            lastNavDirEmitMs = clockMs()
            onNavEvent(dir)
        }
    }

    fun handleKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            return false
        }
        val isGamepad = (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (isGamepad) {
            joystickConnected = true
            markMode(InputDeviceMode.GAMEPAD)
        } else {
            markMode(InputDeviceMode.KEYBOARD)
        }

        val uiActive = isUiNavActive()

        // Allow held D-pad/arrow repeats inside menus while blocking spam in explore/battle
        if (event.repeatCount > 0) {
            if (uiActive) {
                val navRepeatDir = when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> GamepadNavEvent.UP
                    KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> GamepadNavEvent.DOWN
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> GamepadNavEvent.LEFT
                    KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> GamepadNavEvent.RIGHT
                    else -> null
                }
                if (navRepeatDir != null) {
                    tickNavRepeat()
                    return true
                }
            }
            return keyCode in handledKeys
        }

        return when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> {
                if (uiActive) {
                    updateHeldNavDirection(GamepadNavEvent.UP)
                } else {
                    keyUp = true
                }
                true
            }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (uiActive) {
                    updateHeldNavDirection(GamepadNavEvent.DOWN)
                } else {
                    keyDown = true
                }
                true
            }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> {
                if (uiActive) {
                    updateHeldNavDirection(GamepadNavEvent.LEFT)
                } else {
                    keyLeft = true
                }
                true
            }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (uiActive) {
                    updateHeldNavDirection(GamepadNavEvent.RIGHT)
                } else {
                    keyRight = true
                }
                true
            }
            KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_J -> {
                if (uiActive) onNavEvent(GamepadNavEvent.TAB_PREV) else keyCamLeft = true
                true
            }
            KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_L -> {
                if (uiActive) onNavEvent(GamepadNavEvent.TAB_NEXT) else keyCamRight = true
                true
            }
            KeyEvent.KEYCODE_BUTTON_L1 -> {
                if (uiActive) onNavEvent(GamepadNavEvent.TAB_PREV) else joyCamLeftBtn = true
                true
            }
            KeyEvent.KEYCODE_BUTTON_R1 -> {
                if (uiActive) onNavEvent(GamepadNavEvent.TAB_NEXT) else joyCamRightBtn = true
                true
            }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER -> {
                if (uiActive) onNavEvent(GamepadNavEvent.CONFIRM) else onPrimaryAction()
                true
            }
            KeyEvent.KEYCODE_1 -> { onBattleAction(BattleAction.COMBO); true }
            KeyEvent.KEYCODE_2 -> { onBattleAction(BattleAction.CRITICAL); true }
            KeyEvent.KEYCODE_BUTTON_X -> {
                if (uiActive) {
                    onNavEvent(GamepadNavEvent.OPEN_BAG)
                } else {
                    onOpenBag()
                }
                true
            }
            KeyEvent.KEYCODE_3 -> { onBattleAction(BattleAction.SPECIAL); true }
            KeyEvent.KEYCODE_BUTTON_Y -> {
                if (uiActive) {
                    onNavEvent(GamepadNavEvent.OPEN_EQUIP)
                } else {
                    onOpenEquip()
                }
                true
            }
            KeyEvent.KEYCODE_4 -> { onBattleAction(BattleAction.MAGIC); true }
            KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_BUTTON_L2 -> {
                if (uiActive) onNavEvent(GamepadNavEvent.TRIGGER_L) else onBattleAction(BattleAction.GUARD)
                true
            }
            KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_BUTTON_R2 -> {
                if (uiActive) onNavEvent(GamepadNavEvent.TRIGGER_R) else onBattleAction(BattleAction.POTION)
                true
            }
            KeyEvent.KEYCODE_7 -> { onBattleAction(BattleAction.FLEE); true }
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
                sprintHeld = true
                true
            }
            KeyEvent.KEYCODE_BUTTON_B -> {
                if (uiActive) {
                    onNavEvent(GamepadNavEvent.BACK)
                } else {
                    sprintHeld = true
                }
                true
            }
            KeyEvent.KEYCODE_ESCAPE -> {
                if (uiActive) onNavEvent(GamepadNavEvent.BACK) else onTogglePause()
                true
            }
            KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_SELECT,
            KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BUTTON_MODE -> {
                if (uiActive) onNavEvent(GamepadNavEvent.START) else onTogglePause()
                true
            }
            KeyEvent.KEYCODE_BUTTON_THUMBR -> {
                if (uiActive) onNavEvent(GamepadNavEvent.THUMBR) else onCameraRecenter()
                true
            }
            KeyEvent.KEYCODE_BUTTON_THUMBL -> {
                if (!uiActive) onCameraRecenter()
                true
            }
            else -> false
        }
    }

    fun handleKeyUp(keyCode: Int): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> {
            keyUp = false
            if (lastNavDir == GamepadNavEvent.UP) updateHeldNavDirection(null)
            true
        }
        KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
            keyDown = false
            if (lastNavDir == GamepadNavEvent.DOWN) updateHeldNavDirection(null)
            true
        }
        KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> {
            keyLeft = false
            if (lastNavDir == GamepadNavEvent.LEFT) updateHeldNavDirection(null)
            true
        }
        KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
            keyRight = false
            if (lastNavDir == GamepadNavEvent.RIGHT) updateHeldNavDirection(null)
            true
        }
        KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_J -> { keyCamLeft = false; true }
        KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_L -> { keyCamRight = false; true }
        KeyEvent.KEYCODE_BUTTON_L1 -> { joyCamLeftBtn = false; true }
        KeyEvent.KEYCODE_BUTTON_R1 -> { joyCamRightBtn = false; true }
        KeyEvent.KEYCODE_BUTTON_B -> { sprintHeld = false; true }
        KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> { sprintHeld = false; true }
        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_X,
        KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_BUTTON_R2,
        KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_MENU,
        KeyEvent.KEYCODE_BUTTON_THUMBR, KeyEvent.KEYCODE_BUTTON_THUMBL, KeyEvent.KEYCODE_DPAD_CENTER -> true
        else -> false
    }

    fun handleGenericMotion(event: MotionEvent): Boolean {
        val isJoystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_CLASS_JOYSTICK) == InputDevice.SOURCE_CLASS_JOYSTICK
        if (!isJoystick || event.action != MotionEvent.ACTION_MOVE) return false

        joystickConnected = true
        markMode(InputDeviceMode.GAMEPAD)

        val rawX = event.getAxisValue(MotionEvent.AXIS_X)
        val rawY = event.getAxisValue(MotionEvent.AXIS_Y)
        val rawHatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val rawHatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)

        joyMoveX = applyDeadzone(rawX)
        joyMoveY = applyDeadzone(rawY)
        hatX = applyDeadzone(rawHatX)
        hatY = applyDeadzone(rawHatY)

        val rawZ = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_Z))
        val rawRx = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_RX))
        joyCamX = if (abs(rawZ) > abs(rawRx)) rawZ else rawRx

        val rawRz = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_RZ))
        val rawRy = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_RY))
        joyCamY = if (abs(rawRz) > abs(rawRy)) rawRz else rawRy

        // Analog trigger edge detection (L2/BRAKE and R2/GAS)
        val lTrig = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE),
        )
        val rTrig = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS),
        )
        val uiActive = isUiNavActive()
        if (!triggerLHeld && lTrig >= triggerPressThreshold) {
            triggerLHeld = true
            if (uiActive) onNavEvent(GamepadNavEvent.TRIGGER_L) else onBattleAction(BattleAction.GUARD)
        } else if (triggerLHeld && lTrig <= triggerReleaseThreshold) {
            triggerLHeld = false
        }
        if (!triggerRHeld && rTrig >= triggerPressThreshold) {
            triggerRHeld = true
            if (uiActive) onNavEvent(GamepadNavEvent.TRIGGER_R) else onBattleAction(BattleAction.POTION)
        } else if (triggerRHeld && rTrig <= triggerReleaseThreshold) {
            triggerRHeld = false
        }

        // Edge-triggered directional navigation when a menu/modal/battle wheel is active
        if (uiActive) {
            val navX = if (abs(rawHatX) > abs(rawX)) rawHatX else rawX
            val navY = if (abs(rawHatY) > abs(rawY)) rawHatY else rawY
            val currentDir = resolveAxisNavDirection(navX, navY)
            when {
                currentDir != null -> updateHeldNavDirection(currentDir)
                abs(navX) < navReleaseThreshold && abs(navY) < navReleaseThreshold -> updateHeldNavDirection(null)
            }
        } else if (lastNavDir != null) {
            updateHeldNavDirection(null)
        }

        return true
    }

    internal fun resolveAxisNavDirection(axisX: Float, axisY: Float): GamepadNavEvent? {
        val ax = abs(axisX)
        val ay = abs(axisY)
        if (ax < navThreshold && ay < navThreshold) return null
        return if (ax >= ay) {
            if (axisX > 0f) GamepadNavEvent.RIGHT else GamepadNavEvent.LEFT
        } else {
            if (axisY > 0f) GamepadNavEvent.DOWN else GamepadNavEvent.UP
        }
    }

    fun clearTransient() {
        touchMoveX = 0f
        touchMoveY = 0f
        touchCamDelta = 0f
        keyUp = false; keyDown = false; keyLeft = false; keyRight = false
        keyCamLeft = false; keyCamRight = false
        joyMoveX = 0f; joyMoveY = 0f; joyCamX = 0f; joyCamY = 0f; hatX = 0f; hatY = 0f
        joyCamLeftBtn = false; joyCamRightBtn = false
        sprintHeld = false
        triggerLHeld = false; triggerRHeld = false
        lastNavDir = null; navDirRepeatCount = 0
    }

    internal fun applyDeadzone(value: Float): Float =
        if (abs(value) < deadzone) 0f else ((value - (if (value > 0) deadzone else -deadzone)) / (1f - deadzone)).coerceIn(-1f, 1f)

    companion object {
        private val handledKeys = setOf(
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_D,
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_L,
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_BUTTON_R2,
            KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_MENU,
            KeyEvent.KEYCODE_BUTTON_THUMBR, KeyEvent.KEYCODE_BUTTON_THUMBL, KeyEvent.KEYCODE_DPAD_CENTER,
        )
    }
}
