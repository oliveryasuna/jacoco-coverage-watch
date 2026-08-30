package com.oliveryasuna.jacococoverage.settings

import com.intellij.util.xmlb.annotations.XCollection

/**
 * Serialized state of [JacocoWatchSettings].
 *
 * Kept as a plain bean so it round-trips through [com.intellij.util.xmlb.XmlSerializer] without surprises.
 */
class JacocoWatchState {

    /** Whether the watcher is running for this project. */
    var enabled: Boolean = true

    /**
     * Glob patterns, relative to the project base directory, selecting the JaCoCo execution data files to watch.
     *
     * Matched against paths that always use `/` as the separator, so a pattern behaves the same on every OS.
     */
    @get:XCollection(style = XCollection.Style.v2, elementName = "pattern", valueAttributeName = "value")
    var patterns: MutableList<String> = mutableListOf(DEFAULT_PATTERN)

    /**
     * How long to wait after the last observed change before reloading.
     *
     * Build tools touch the file several times while tests run; debouncing collapses that into one reload.
     */
    var debounceMillis: Int = DEFAULT_DEBOUNCE_MILLIS

    /**
     * How often to re-scan the watched directories, in seconds. `0` disables polling.
     *
     * The virtual file system is the primary trigger; polling is the safety net for the (common) case where
     * `build/` is excluded from the project and native file watchers do not report changes under it.
     */
    var pollIntervalSeconds: Int = DEFAULT_POLL_INTERVAL_SECONDS

    /** Whether an automatic reload may pull the Coverage tool window to the front. */
    var activateToolWindow: Boolean = false

    /** Whether a balloon is shown after each successful automatic reload. */
    var notifyOnReload: Boolean = true

    companion object {

        const val DEFAULT_PATTERN: String = "build/jacoco/*.exec"

        const val DEFAULT_DEBOUNCE_MILLIS: Int = 400

        const val DEFAULT_POLL_INTERVAL_SECONDS: Int = 3

        const val MIN_DEBOUNCE_MILLIS: Int = 0

        const val MAX_DEBOUNCE_MILLIS: Int = 60_000

        const val MIN_POLL_INTERVAL_SECONDS: Int = 0

        const val MAX_POLL_INTERVAL_SECONDS: Int = 3_600
    }
}
