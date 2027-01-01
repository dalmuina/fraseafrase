package com.dalmuina.fraseafrase.core.data.purchases

/** Outcome the simulated store applies to every following purchase until another one is set. */
enum class SimulatedOutcome {
    COMPLETE,
    PENDING,
    CANCEL,
    FAIL,
}
