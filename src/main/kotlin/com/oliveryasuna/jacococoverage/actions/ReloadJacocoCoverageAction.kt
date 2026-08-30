package com.oliveryasuna.jacococoverage.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.DumbAware
import com.oliveryasuna.jacococoverage.watch.JacocoExecWatcher

/**
 * Reloads coverage from the matching execution data files immediately.
 *
 * Available whether or not watching is enabled.
 */
class ReloadJacocoCoverageAction : AnAction(), DumbAware {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = e.project != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return

        JacocoExecWatcher.getInstance(project).reloadNow()
    }
}
