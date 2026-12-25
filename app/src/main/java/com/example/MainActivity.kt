package com.example

import android.content.Context
import android.graphics.PixelFormat
import android.hardware.input.InputManager
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.game.input.SecretSequenceDetector
import com.example.game.world.GamePhase
import com.example.ui.GameScreen
import com.example.ui.GameViewModel
import com.example.ui.theme.LaminaNegraTheme

class MainActivity : ComponentActivity(), InputManager.InputDeviceListener {
    private val viewModel: GameViewModel by viewModels()
    private var glSurfaceView: GLSurfaceView? = null
    private lateinit var inputManager: InputManager
    private val secretDetector = SecretSequenceDetector()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        inputManager = getSystemService(Context.INPUT_SERVICE) as InputManager
        viewModel.attachSaveStore(applicationContext)
        viewModel.attachSettingsStore(applicationContext)
        viewModel.attachAudioEngine(applicationContext)
        viewModel.refreshJoysticks()

        setContent {
            LaminaNegraTheme {
                BackHandler {
                    if (viewModel.exitDialogOpen.value) {
                        viewModel.dismissExitDialog()
                        return@BackHandler
                    }
                    if (viewModel.optionsMenuOpen.value) {
                        viewModel.closeOptions()
                        return@BackHandler
                    }
                    if (viewModel.savePickerMode.value != null) {
                        viewModel.closeSavePicker()
                        return@BackHandler
                    }
                    if (viewModel.debugMenuOpen.value) {
                        viewModel.closeDebugMenu()
                        return@BackHandler
                    }
                    if (viewModel.hudState.value.shopState != null) {
                        viewModel.closeShop()
                        return@BackHandler
                    }
                    if (viewModel.hudState.value.innState != null) {
                        viewModel.closeInn()
                        return@BackHandler
                    }
                    val hud = viewModel.hudState.value
                    val phase = hud.phase
                    if (phase == GamePhase.CUTSCENE && hud.dialogueCanDismiss) {
                        viewModel.advanceDialogue()
                        return@BackHandler
                    }
                    if (phase == GamePhase.PAUSED) {
                        viewModel.togglePause()
                    } else {
                        viewModel.requestExitDialog()
                    }
                }
                GameScreen(
                    viewModel = viewModel,
                    glSurfaceContent = { OpenGlViewport() },
                    onExitApp = { finish() },
                )
            }
        }
    }

    @Composable
    private fun OpenGlViewport() {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                GLSurfaceView(context).apply {
                    holder.setFormat(PixelFormat.OPAQUE)
                    setEGLContextClientVersion(3)
                    preserveEGLContextOnPause = true
                    setRenderer(viewModel.renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    isFocusable = true
                    isFocusableInTouchMode = true
                    requestFocus()
                    glSurfaceView = this
                    var isUsingFixedSize = false
                    var lastFixedW = 0
                    var lastFixedH = 0
                    var currentScale = 1.0f
                    fun applyRenderScale(scale: Float, vw: Int, vh: Int) {
                        if (vw <= 0 || vh <= 0) return
                        if (scale >= 0.99f) {
                            if (isUsingFixedSize) {
                                holder.setSizeFromLayout()
                                isUsingFixedSize = false
                                lastFixedW = 0
                                lastFixedH = 0
                            }
                        } else {
                            val isPortraitView = vh > vw
                            val minW = if (isPortraitView) 180 else 320
                            val minH = if (isPortraitView) 320 else 180
                            val targetW = ((vw * scale).toInt().coerceAtLeast(minW) and 1.inv()).coerceAtLeast(minW)
                            val targetH = ((vh * scale).toInt().coerceAtLeast(minH) and 1.inv()).coerceAtLeast(minH)
                            if (!isUsingFixedSize || targetW != lastFixedW || targetH != lastFixedH) {
                                holder.setFixedSize(targetW, targetH)
                                isUsingFixedSize = true
                                lastFixedW = targetW
                                lastFixedH = targetH
                            }
                        }
                    }
                    addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                        val newW = right - left
                        val newH = bottom - top
                        val oldW = oldRight - oldLeft
                        val oldH = oldBottom - oldTop
                        if ((newW != oldW || newH != oldH) && newW > 0 && newH > 0) {
                            post { applyRenderScale(currentScale, newW, newH) }
                        }
                    }
                    viewModel.renderer.attachLoadingProgressCallback { progress, ready ->
                        viewModel.onRendererLoadingProgress(progress, ready)
                    }
                    viewModel.renderer.attachRenderScaleCallback { scale ->
                        currentScale = scale
                        post { applyRenderScale(scale, width, height) }
                    }
                }
            },
        )
    }

    override fun onResume() {
        super.onResume()
        inputManager.registerInputDeviceListener(this, null)
        viewModel.refreshJoysticks()
        viewModel.onAppResumed()
        viewModel.onResumeAudio()
        glSurfaceView?.onResume()
    }

    override fun onPause() {
        super.onPause()
        inputManager.unregisterInputDeviceListener(this)
        viewModel.clearInputs()
        viewModel.persistAutoResumeOnBackground()
        viewModel.onPauseAudio()
        glSurfaceView?.onPause()
    }

    override fun onStop() {
        super.onStop()
        viewModel.persistAutoResumeOnBackground()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.repeatCount == 0) {
            val volPress = when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN -> SecretSequenceDetector.Press.DOWN
                KeyEvent.KEYCODE_VOLUME_UP -> SecretSequenceDetector.Press.UP
                else -> null
            }
            if (volPress != null && secretDetector.onVolumePress(volPress)) {
                val unlocked = viewModel.onSecretDebugCodeEntered()
                window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                Toast.makeText(
                    this,
                    if (unlocked) "Modo Debug ativado" else "Modo Debug oculto",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
        if (viewModel.inputController.handleKeyDown(keyCode, event)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (viewModel.inputController.handleKeyUp(keyCode)) return true
        return super.onKeyUp(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (viewModel.inputController.handleGenericMotion(event)) return true
        return super.onGenericMotionEvent(event)
    }

    override fun onInputDeviceAdded(deviceId: Int) = viewModel.refreshJoysticks()
    override fun onInputDeviceRemoved(deviceId: Int) = viewModel.refreshJoysticks()
    override fun onInputDeviceChanged(deviceId: Int) = viewModel.refreshJoysticks()
}
