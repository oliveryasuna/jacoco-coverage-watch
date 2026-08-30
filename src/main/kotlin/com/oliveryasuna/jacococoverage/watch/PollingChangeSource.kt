package com.oliveryasuna.jacococoverage.watch

import com.oliveryasuna.jacococoverage.coverage.ReloadTrigger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Re-scans on a timer and reports when the result stops matching what was last loaded.
 *
 * This is the safety net, not the primary mechanism. Native file watchers deliver nothing for directories the
 * IDE does not watch, for network shares, and for some container mounts, and a build output directory is
 * frequently all three. One listing of a small directory every few seconds is a fair price for working
 * everywhere.
 */
class PollingChangeSource(
    private val coroutineScope: CoroutineScope,
    private val intervalMillis: Long,
    private val probe: ChangeProbe,
) : ChangeSource {

    private var job: Job? = null

    override fun start(scope: WatchScope, sink: ChangeSink) {
        if (intervalMillis <= 0L) {
            return
        }

        job = coroutineScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(intervalMillis)
                if (probe.hasPossiblyChanged()) {
                    sink.onPossibleChange(ReloadTrigger.POLL)
                }
            }
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
    }
}
