package com.oliveryasuna.jacococoverage.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.ToggleAction
import com.intellij.openapi.project.DumbAware
import com.oliveryasuna.jacococoverage.settings.JacocoWatchSettings

/**
 * Turns watching on and off for the current project.
 *
 * Flips the setting and lets the settings topic restart the watcher, so this takes the same path as the
 * settings page.
 */
class ToggleJacocoWatchAction : ToggleAction(), DumbAware {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        super.update(e)
        e.presentation.isEnabledAndVisible = e.project != null
    }

    override fun isSelected(e: AnActionEvent): Boolean {
        val project = e.project ?: return false
        return JacocoWatchSettings.getInstance(project).enabled
    }

    override fun setSelected(e: AnActionEvent, state: Boolean) {
        val project = e.project ?: return

        JacocoWatchSettings.getInstance(project).apply {
            enabled = state
            fireChanged()
        }
    }
}
