package com.dalmuina.fraseafrase

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.dalmuina.fraseafrase.core.domain.purchases.EntitlementRepository
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Reconciles the entitlements every time the screen comes to the foreground: on launch and on each return from the
 * background (ADR-0034).
 */
class RefreshEntitlementsOnStart @Inject constructor(
    private val repository: EntitlementRepository,
) : DefaultLifecycleObserver {

    override fun onStart(owner: LifecycleOwner) {
        owner.lifecycleScope.launch { repository.refresh() }
    }
}
