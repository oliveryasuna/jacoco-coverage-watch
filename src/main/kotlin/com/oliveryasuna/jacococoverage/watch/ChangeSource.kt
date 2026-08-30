package com.oliveryasuna.jacococoverage.watch

import com.oliveryasuna.jacococoverage.coverage.ReloadTrigger

/**
 * Something that reports that the watched files may have changed.
 *
 * Sources are allowed to be wrong in the noisy direction. Reporting a change that turned out to be nothing
 * costs one directory listing; missing a real one costs the user their coverage.
 */
interface ChangeSource {

    fun start(scope: WatchScope, sink: ChangeSink)

    fun stop()
}

/** Where a [ChangeSource] reports to. */
fun interface ChangeSink {

    fun onPossibleChange(trigger: ReloadTrigger)
}

/**
 * Asked by a polling source before it bothers the sink.
 *
 * Keeps the "did anything actually move" question with the component that knows what was last loaded,
 * instead of duplicating that state inside every source.
 */
fun interface ChangeProbe {

    fun hasPossiblyChanged(): Boolean
}
