package com.financas.app.core.security

object SessionLockPolicy {
    const val BACKGROUND_LOCK_TIMEOUT_MS = 30_000L
    const val EXTERNAL_FLOW_GRACE_MS = 120_000L
    const val EXTERNAL_FLOW_ARM_WINDOW_MS = 10_000L
    const val CONFIG_CHANGE_WINDOW_MS = 5_000L
    val ALLOWED_TIMEOUTS_MS = listOf(0L, 30_000L, 60_000L, 300_000L)

    fun normalizeTimeout(timeoutMs: Long): Long =
        if (timeoutMs in ALLOWED_TIMEOUTS_MS) timeoutMs else BACKGROUND_LOCK_TIMEOUT_MS

    fun shouldLock(
        elapsedBackgroundMs: Long,
        biometricsEnabled: Boolean,
        timeoutMs: Long = BACKGROUND_LOCK_TIMEOUT_MS,
        externalFlowExpected: Boolean = false
    ): Boolean {
        if (!biometricsEnabled) return false
        if (elapsedBackgroundMs < 0L) return true
        if (externalFlowExpected) return elapsedBackgroundMs > maxOf(timeoutMs, EXTERNAL_FLOW_GRACE_MS)
        return timeoutMs == 0L || elapsedBackgroundMs > timeoutMs
    }
}

class SessionBackgroundClock {
    var lastBackgroundAtMs: Long = 0L

    @Volatile
    private var externalFlowArmedAtMs: Long = 0L

    @Volatile
    var pausedForExternalFlow: Boolean = false

    fun armExternalFlow(nowMs: Long) {
        externalFlowArmedAtMs = nowMs
    }

    fun onActivityPaused(nowMs: Long) {
        val armedAt = externalFlowArmedAtMs
        externalFlowArmedAtMs = 0L
        pausedForExternalFlow = armedAt > 0L && (nowMs - armedAt) in 0L..SessionLockPolicy.EXTERNAL_FLOW_ARM_WINDOW_MS
        lastBackgroundAtMs = nowMs
    }

    @Volatile
    private var unlockedConfigChangeAtMs: Long = 0L

    fun onUnlockedConfigurationChange(nowMs: Long) {
        unlockedConfigChangeAtMs = nowMs
    }

    fun consumeUnlockedConfigurationChange(nowMs: Long): Boolean {
        val at = unlockedConfigChangeAtMs
        unlockedConfigChangeAtMs = 0L
        return at > 0L && (nowMs - at) in 0L..SessionLockPolicy.CONFIG_CHANGE_WINDOW_MS
    }

    fun consumePausedForExternalFlow(): Boolean {
        val wasExternal = pausedForExternalFlow
        pausedForExternalFlow = false
        externalFlowArmedAtMs = 0L
        return wasExternal
    }
}
