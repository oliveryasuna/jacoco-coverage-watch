package com.oliveryasuna.jacococoverage.settings

import com.intellij.util.messages.Topic

/**
 * Notified when the watch settings change.
 *
 * A topic rather than a direct call from the settings page, so the settings package does not have to know
 * that a watcher exists. It also means the toggle action and the settings page take the same path.
 */
fun interface JacocoWatchSettingsListener {

    fun settingsChanged()

    companion object {

        @JvmField
        val TOPIC: Topic<JacocoWatchSettingsListener> =
            Topic.create("JaCoCo coverage watch settings", JacocoWatchSettingsListener::class.java)
    }
}
