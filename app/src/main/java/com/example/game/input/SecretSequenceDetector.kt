package com.example.game.input

/**
 * Detects the secret volume-button combination (- + - - + -) using a rolling buffer
 * and sliding timeout window so testers can unlock the Debug menu without hijacking
 * normal system volume adjustments.
 */
class SecretSequenceDetector(
    private val pattern: List<Press> = DEFAULT_PATTERN,
    private val timeoutMs: Long = 3500L,
    private val clockMs: () -> Long = { android.os.SystemClock.elapsedRealtime() },
) {
    enum class Press { DOWN, UP }

    private val history = ArrayDeque<Press>()
    private var lastPressMs: Long = 0L

    fun onVolumePress(press: Press): Boolean {
        val now = clockMs()
        if (lastPressMs != 0L && now - lastPressMs > timeoutMs) {
            history.clear()
        }
        lastPressMs = now
        history.addLast(press)
        while (history.size > pattern.size) {
            history.removeFirst()
        }
        if (history.size == pattern.size && history.toList() == pattern) {
            history.clear()
            return true
        }
        return false
    }

    fun reset() {
        history.clear()
        lastPressMs = 0L
    }

    companion object {
        // - + - - + -
        val DEFAULT_PATTERN: List<Press> = listOf(
            Press.DOWN,
            Press.UP,
            Press.DOWN,
            Press.DOWN,
            Press.UP,
            Press.DOWN,
        )
    }
}
