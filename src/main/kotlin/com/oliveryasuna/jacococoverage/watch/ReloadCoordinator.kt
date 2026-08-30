package com.oliveryasuna.jacococoverage.watch

import com.intellij.openapi.diagnostic.thisLogger
import com.oliveryasuna.jacococoverage.coverage.CoverageReloadRequest
import com.oliveryasuna.jacococoverage.coverage.CoverageReloadResult
import com.oliveryasuna.jacococoverage.coverage.ReloadExecutor
import com.oliveryasuna.jacococoverage.coverage.ReloadTrigger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.file.Path

/**
 * Turns a stream of "something may have changed" into at most one reload.
 *
 * Three things happen here, in order:
 *
 * 1. **Debounce.** A build touches the report several times per run. Reacting to the first touch would mean
 *    three or four reloads for one test run.
 * 2. **Settle.** The file has to hold still before it is read, because JaCoCo writes it as the test JVM exits.
 * 3. **Deduplicate.** Both change sources will happily report the same rewrite. Comparing snapshots means the
 *    second one costs a directory listing rather than a full reload.
 */
class ReloadCoordinator(
    private val scope: WatchScope,
    private val coroutineScope: CoroutineScope,
    private val locator: ExecFileLocator,
    private val validator: ExecFileValidator,
    private val policy: ReloadPolicy,
    private val executor: ReloadExecutor,
    private val onResult: (CoverageReloadResult, ReloadTrigger) -> Unit,
) : ChangeSink, ChangeProbe {

    private val jobLock = Any()

    /** Serializes reloads so a poll cannot overlap a file system event mid flight. */
    private val reloadMutex = Mutex()

    @Volatile
    private var lastAttempted: ExecFileSnapshot = ExecFileSnapshot.EMPTY

    private var pendingJob: Job? = null

    override fun onPossibleChange(trigger: ReloadTrigger) {
        schedule(policy.debounceMillis, trigger)
    }

    override fun hasPossiblyChanged(): Boolean {
        if (isReloadPending()) {
            // A reload is already queued and will observe whatever we would have found.
            return false
        }
        return ExecFileSnapshot.of(locator.locate(scope)) != lastAttempted
    }

    /** Reloads without debouncing and without the "nothing changed" shortcut. */
    fun reloadNow() {
        schedule(delayMillis = 0L, trigger = ReloadTrigger.MANUAL)
    }

    fun cancel() {
        synchronized(jobLock) {
            pendingJob?.cancel()
            pendingJob = null
        }
    }

    private fun isReloadPending(): Boolean = synchronized(jobLock) { pendingJob?.isActive == true }

    private fun schedule(delayMillis: Long, trigger: ReloadTrigger) {
        synchronized(jobLock) {
            pendingJob?.cancel()
            pendingJob = coroutineScope.launch(Dispatchers.IO) {
                if (delayMillis > 0L) {
                    delay(delayMillis)
                }
                reloadMutex.withLock { reload(trigger) }
            }
        }
    }

    private suspend fun reload(trigger: ReloadTrigger) {
        val files = locator.locate(scope)
        if (files.isEmpty()) {
            lastAttempted = ExecFileSnapshot.EMPTY
            onResult(CoverageReloadResult.NoMatchingFiles(scope.patternTexts), trigger)
            return
        }

        val settled = awaitSettled(files)
        if (!trigger.userInitiated && settled == lastAttempted) {
            return
        }

        // Recorded before the readability check, so an unparseable file is reported once per change rather
        // than on every poll until the build gets around to finishing it.
        lastAttempted = settled

        val readable = files.filter(validator::isReadable)
        if (readable.isEmpty()) {
            thisLogger().debug("No readable JaCoCo report among ${files.size} matched file(s)")
            onResult(CoverageReloadResult.NotReadable(files), trigger)
            return
        }

        val request = CoverageReloadRequest(readable, trigger, policy.shouldActivateToolWindow(trigger))
        onResult(executor.execute(request), trigger)
    }

    /**
     * Waits for the matched files to stop changing.
     *
     * Gives up after [ReloadPolicy.maxSettleAttempts]; the header check downstream is the real guard against
     * reading a partial file, this just avoids the common case of racing an in progress write.
     */
    private suspend fun awaitSettled(files: List<Path>): ExecFileSnapshot {
        var previous = ExecFileSnapshot.of(files)

        repeat(policy.maxSettleAttempts) {
            delay(policy.settleDelayMillis)

            val current = ExecFileSnapshot.of(files)
            if (current == previous) {
                return current
            }
            previous = current
        }
        return previous
    }
}
