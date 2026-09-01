package com.oliveryasuna.jacococoverage.settings

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.util.xmlb.XmlSerializerUtil
import com.oliveryasuna.jacococoverage.watch.ReloadPolicy

/**
 * Per project settings.
 *
 * The accessors clamp on the way in and on the way out. A hand edited `jacocoCoverageWatch.xml` with a poll
 * interval of zero seconds would otherwise turn the safety net into a busy loop.
 */
@Service(Service.Level.PROJECT)
@State(name = "JacocoCoverageWatch", storages = [Storage("jacocoCoverageWatch.xml")])
class JacocoWatchSettings(private val project: Project) : PersistentStateComponent<JacocoWatchState> {

    private var state: JacocoWatchState = JacocoWatchState()

    override fun getState(): JacocoWatchState = state

    override fun loadState(state: JacocoWatchState) {
        XmlSerializerUtil.copyBean(state, this.state)
    }

    var enabled: Boolean
        get() = state.enabled
        set(value) {
            state.enabled = value
        }

    /** Configured patterns, with blank entries dropped. */
    var patterns: List<String>
        get() = state.patterns.filter(String::isNotBlank)
        set(value) {
            state.patterns = value.map(String::trim).filter(String::isNotEmpty).toMutableList()
        }

    /** Directory names pruned from the file walk, with blank entries dropped. */
    var excludedDirectoryNames: List<String>
        get() = state.excludedDirectoryNames.filter(String::isNotBlank)
        set(value) {
            state.excludedDirectoryNames = value.map(String::trim).filter(String::isNotEmpty).toMutableList()
        }

    var debounceMillis: Int
        get() = clampDebounce(state.debounceMillis)
        set(value) {
            state.debounceMillis = clampDebounce(value)
        }

    var pollIntervalSeconds: Int
        get() = clampPollInterval(state.pollIntervalSeconds)
        set(value) {
            state.pollIntervalSeconds = clampPollInterval(value)
        }

    var activateToolWindow: Boolean
        get() = state.activateToolWindow
        set(value) {
            state.activateToolWindow = value
        }

    var notifyOnReload: Boolean
        get() = state.notifyOnReload
        set(value) {
            state.notifyOnReload = value
        }

    /** Snapshots the settings a watch session needs. */
    fun toReloadPolicy(): ReloadPolicy = ReloadPolicy(
        debounceMillis = debounceMillis.toLong(),
        pollIntervalMillis = pollIntervalSeconds.toLong() * MILLIS_PER_SECOND,
        settleDelayMillis = ReloadPolicy.DEFAULT_SETTLE_DELAY_MILLIS,
        maxSettleAttempts = ReloadPolicy.DEFAULT_MAX_SETTLE_ATTEMPTS,
        activateToolWindowAutomatically = activateToolWindow,
        notifyOnAutomaticReload = notifyOnReload,
    )

    /** Tells anyone listening that the settings changed, so a running watcher can rebuild itself. */
    fun fireChanged() {
        project.messageBus.syncPublisher(JacocoWatchSettingsListener.TOPIC).settingsChanged()
    }

    private fun clampDebounce(value: Int): Int =
        value.coerceIn(JacocoWatchState.MIN_DEBOUNCE_MILLIS, JacocoWatchState.MAX_DEBOUNCE_MILLIS)

    private fun clampPollInterval(value: Int): Int =
        value.coerceIn(JacocoWatchState.MIN_POLL_INTERVAL_SECONDS, JacocoWatchState.MAX_POLL_INTERVAL_SECONDS)

    companion object {

        private const val MILLIS_PER_SECOND = 1_000L

        fun getInstance(project: Project): JacocoWatchSettings = project.service()
    }
}
