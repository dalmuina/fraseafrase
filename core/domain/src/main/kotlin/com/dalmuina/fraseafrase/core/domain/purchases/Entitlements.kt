package com.dalmuina.fraseafrase.core.domain.purchases

/**
 * The user's entitlements over phrase packs. Each pack is in at most one of the two states.
 * The base block (`0000`) is not listed here: it is always unlocked (ADR-0033).
 */
data class Entitlements(
    val unlocked: Set<PackId>,
    val pending: Set<PackId>,
) {
    init {
        require(unlocked.intersect(pending).isEmpty()) {
            "A pack cannot be unlocked and pending at the same time"
        }
    }

    companion object {
        /** No purchase recorded: no pack unlocked or pending. */
        val NONE = Entitlements(unlocked = emptySet(), pending = emptySet())
    }
}
