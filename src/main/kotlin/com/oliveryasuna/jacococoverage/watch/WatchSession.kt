package com.oliveryasuna.jacococoverage.watch

import com.oliveryasuna.jacococoverage.coverage.ReloadTrigger

/**
 * One run of the watcher: a scope, the sources feeding it, and the coordinator they feed.
 *
 * Sessions are disposable by design. Rather than reconfiguring a live watcher when settings change, the
 * watcher throws the session away and builds a new one, which removes a whole class of half applied state.
 */
class WatchSession(
    val scope: WatchScope,
    private val coordinator: ReloadCoordinator,
    private val sources: List<ChangeSource>,
) {

    fun start() {
        sources.forEach { it.start(scope, coordinator) }

        // Picks up a report that already exists, which is the usual case when reopening a project.
        coordinator.onPossibleChange(ReloadTrigger.STARTUP)
    }

    fun reloadNow() {
        coordinator.reloadNow()
    }

    fun stop() {
        sources.asReversed().forEach(ChangeSource::stop)
        coordinator.cancel()
    }
}
