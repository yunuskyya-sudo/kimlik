package com.example.ui.security

/**
 * Asama 3: Uygulama kilidi arka plan zaman asimi politikasi.
 * - Kilit acikken uygulama 5 dakikadan uzun arka planda kalirsa kilit istenir.
 * - Dosya secici veya paylasim ekranindan donuste (suppressNextLockCheck = true) kilit istenmez.
 */
object AppLockTimeoutPolicy {
    const val LOCK_TIMEOUT_MS: Long = 5 * 60 * 1000L

    @Volatile
    var suppressNextLockCheck: Boolean = false

    fun markExternalFlowLaunching() {
        suppressNextLockCheck = true
    }

    fun consumeExternalFlowSuppression(): Boolean {
        val current = suppressNextLockCheck
        suppressNextLockCheck = false
        return current
    }

    fun shouldLockOnResume(
        lockEnabled: Boolean,
        lastBackgroundedAtMillis: Long,
        nowMillis: Long,
        suppressNextLockCheck: Boolean
    ): Boolean {
        if (!lockEnabled) return false
        if (suppressNextLockCheck) return false
        if (lastBackgroundedAtMillis <= 0L) return false
        return (nowMillis - lastBackgroundedAtMillis) > LOCK_TIMEOUT_MS
    }
}
