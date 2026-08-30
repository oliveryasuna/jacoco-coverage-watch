package com.oliveryasuna.jacococoverage.watch

import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.oliveryasuna.jacococoverage.settings.JacocoWatchSettingsListener

/**
 * Wires the watcher to the settings topic and starts it when a project opens.
 *
 * The subscription is made here rather than in the service constructor so the service stays cheap to
 * instantiate, and so the connection is tied to the watcher's own lifetime.
 */
class JacocoWatchStartupActivity : ProjectActivity {

    override suspend fun execute(project: Project) {
        val watcher = JacocoExecWatcher.getInstance(project)

        project.messageBus.connect(watcher)
            .subscribe(JacocoWatchSettingsListener.TOPIC, JacocoWatchSettingsListener { watcher.restart() })

        watcher.start()
    }
}
