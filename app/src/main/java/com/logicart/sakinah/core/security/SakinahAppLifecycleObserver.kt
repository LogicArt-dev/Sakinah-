package com.logicart.sakinah.core.security

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SakinahAppLifecycleObserver @Inject constructor(
    private val appLockState: AppLockState
) : DefaultLifecycleObserver {

    private var lastPausedAt: Long = 0L

    override fun onStop(owner: LifecycleOwner) {
        lastPausedAt = SystemClock.elapsedRealtime()
    }

    override fun onStart(owner: LifecycleOwner) {
        if (lastPausedAt == 0L) return
        val backgroundDuration = SystemClock.elapsedRealtime() - lastPausedAt
        if (backgroundDuration > LOCK_TIMEOUT_MS) {
            Timber.d("Backgrounded for %dms (> %dms); locking app", backgroundDuration, LOCK_TIMEOUT_MS)
            appLockState.markLocked()
        }
    }

    companion object {
        const val LOCK_TIMEOUT_MS = 30_000L
    }
}
