package com.oliveryasuna.jacococoverage.watch

import com.oliveryasuna.jacococoverage.coverage.ReloadTrigger
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReloadPolicyTest {

    @Test
    fun aManualReloadAlwaysActivatesAndNotifies() {
        val quiet = policy(activateToolWindowAutomatically = false, notifyOnAutomaticReload = false)

        assertTrue(quiet.shouldActivateToolWindow(ReloadTrigger.MANUAL))
        assertTrue(quiet.shouldNotify(ReloadTrigger.MANUAL))
    }

    @Test
    fun anAutomaticReloadObeysTheSettings() {
        val quiet = policy(activateToolWindowAutomatically = false, notifyOnAutomaticReload = false)

        for (trigger in automaticTriggers()) {
            assertFalse(trigger.name, quiet.shouldActivateToolWindow(trigger))
            assertFalse(trigger.name, quiet.shouldNotify(trigger))
        }

        val loud = policy(activateToolWindowAutomatically = true, notifyOnAutomaticReload = true)

        for (trigger in automaticTriggers()) {
            assertTrue(trigger.name, loud.shouldActivateToolWindow(trigger))
            assertTrue(trigger.name, loud.shouldNotify(trigger))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun aNegativeDebounceIsRejected() {
        policy(debounceMillis = -1L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun aZeroSettleAttemptCountIsRejected() {
        policy(maxSettleAttempts = 0)
    }

    private fun automaticTriggers(): List<ReloadTrigger> = ReloadTrigger.entries.filterNot(ReloadTrigger::userInitiated)

    private fun policy(
        debounceMillis: Long = 400L,
        maxSettleAttempts: Int = ReloadPolicy.DEFAULT_MAX_SETTLE_ATTEMPTS,
        activateToolWindowAutomatically: Boolean = false,
        notifyOnAutomaticReload: Boolean = true,
    ) = ReloadPolicy(
        debounceMillis = debounceMillis,
        pollIntervalMillis = 3_000L,
        settleDelayMillis = ReloadPolicy.DEFAULT_SETTLE_DELAY_MILLIS,
        maxSettleAttempts = maxSettleAttempts,
        activateToolWindowAutomatically = activateToolWindowAutomatically,
        notifyOnAutomaticReload = notifyOnAutomaticReload,
    )
}
