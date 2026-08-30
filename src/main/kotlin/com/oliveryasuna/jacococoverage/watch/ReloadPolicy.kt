package com.oliveryasuna.jacococoverage.watch

import com.oliveryasuna.jacococoverage.coverage.ReloadTrigger

/**
 * The timing and behaviour knobs of one watch session, resolved from settings once at start.
 *
 * Snapshotting them means a session behaves consistently for its whole life instead of picking up a half
 * edited settings page mid reload.
 */
data class ReloadPolicy(
    val debounceMillis: Long,
    val pollIntervalMillis: Long,
    val settleDelayMillis: Long,
    val maxSettleAttempts: Int,
    val activateToolWindowAutomatically: Boolean,
    val notifyOnAutomaticReload: Boolean,
) {

    init {
        require(debounceMillis >= 0) { "debounceMillis must not be negative" }
        require(maxSettleAttempts > 0) { "maxSettleAttempts must be positive" }
    }

    fun shouldActivateToolWindow(trigger: ReloadTrigger): Boolean =
        activateToolWindowAutomatically || trigger.userInitiated

    fun shouldNotify(trigger: ReloadTrigger): Boolean = notifyOnAutomaticReload || trigger.userInitiated

    companion object {

        /** How long the file has to hold still before it is considered finished. */
        const val DEFAULT_SETTLE_DELAY_MILLIS: Long = 150L

        /** Gives up after this many tries so a continuously written file cannot stall the loop. */
        const val DEFAULT_MAX_SETTLE_ATTEMPTS: Int = 10
    }
}
