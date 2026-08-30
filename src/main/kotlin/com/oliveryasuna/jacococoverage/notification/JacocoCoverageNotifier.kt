package com.oliveryasuna.jacococoverage.notification

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.oliveryasuna.jacococoverage.JacocoCoverageBundle
import com.oliveryasuna.jacococoverage.coverage.CoverageReloadResult
import com.oliveryasuna.jacococoverage.coverage.ReloadTrigger
import java.nio.file.Path

/**
 * Decides what a reload outcome is worth telling the user about.
 *
 * The rule is roughly: misconfiguration always speaks up, success speaks up only if asked, and the ordinary
 * "your build has not written anything yet" case stays silent unless someone pressed the button. Anything
 * chattier than that becomes noise at one balloon per test run, and users mute the group entirely.
 */
@Service(Service.Level.PROJECT)
class JacocoCoverageNotifier(private val project: Project) {

    fun report(result: CoverageReloadResult, trigger: ReloadTrigger, notifyOnSuccess: Boolean) {
        when (result) {
            is CoverageReloadResult.Loaded ->
                if (notifyOnSuccess) {
                    info(JacocoCoverageBundle.message("notification.reloaded", result.files.size, names(result.files)))
                }

            is CoverageReloadResult.NoMatchingFiles ->
                if (trigger.userInitiated) {
                    warn(JacocoCoverageBundle.message("notification.no.files", result.patterns.joinToString(", ")))
                }

            is CoverageReloadResult.NotReadable ->
                if (trigger.userInitiated) {
                    warn(JacocoCoverageBundle.message("notification.not.readable", names(result.files)))
                }

            CoverageReloadResult.NoUsablePatterns ->
                warn(JacocoCoverageBundle.message("notification.no.patterns"))

            CoverageReloadResult.RunnerUnavailable ->
                error(JacocoCoverageBundle.message("notification.runner.missing"))

            CoverageReloadResult.SuiteCreationFailed ->
                error(JacocoCoverageBundle.message("notification.suite.failed"))

            CoverageReloadResult.Cancelled -> Unit
        }
    }

    fun info(content: String) = notify(content, NotificationType.INFORMATION)

    fun warn(content: String) = notify(content, NotificationType.WARNING)

    fun error(content: String) = notify(content, NotificationType.ERROR)

    private fun notify(content: String, type: NotificationType) {
        NotificationGroupManager.getInstance()
            .getNotificationGroup(GROUP_ID)
            .createNotification(JacocoCoverageBundle.message("notification.title"), content, type)
            .notify(project)
    }

    private fun names(files: List<Path>): String = files.joinToString(", ") { it.fileName.toString() }

    companion object {

        /** Must match the `notificationGroup` id declared in `plugin.xml`. */
        const val GROUP_ID: String = "JaCoCo Coverage Watch"

        fun getInstance(project: Project): JacocoCoverageNotifier = project.service()
    }
}
