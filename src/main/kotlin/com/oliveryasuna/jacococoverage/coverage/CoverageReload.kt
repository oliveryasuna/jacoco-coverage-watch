package com.oliveryasuna.jacococoverage.coverage

import java.nio.file.Path

/**
 * One attempt to make a set of execution data files the active coverage.
 */
data class CoverageReloadRequest(
    val files: List<Path>,
    val trigger: ReloadTrigger,
    val activateToolWindow: Boolean,
) {

    init {
        require(files.isNotEmpty()) { "A reload request needs at least one file" }
    }
}

/**
 * How a reload attempt ended.
 *
 * Modelled as a closed set rather than a boolean so the notifier can decide what deserves a balloon without
 * the reload path knowing anything about the UI.
 */
sealed interface CoverageReloadResult {

    /** Coverage is now showing the given files. */
    data class Loaded(val files: List<Path>) : CoverageReloadResult

    /** Nothing matched the configured patterns. */
    data class NoMatchingFiles(val patterns: List<String>) : CoverageReloadResult

    /** Files matched, but none of them is a readable report yet. Usually a build still in flight. */
    data class NotReadable(val files: List<Path>) : CoverageReloadResult

    /** No usable pattern is configured, so there is nothing to look for. */
    data object NoUsablePatterns : CoverageReloadResult

    /** The JaCoCo coverage runner is not registered, which means the Coverage plugin is off. */
    data object RunnerUnavailable : CoverageReloadResult

    /** The platform declined to build a suite for the files. */
    data object SuiteCreationFailed : CoverageReloadResult

    /** The project went away before the reload could run. */
    data object Cancelled : CoverageReloadResult
}
