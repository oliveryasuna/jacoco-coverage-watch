package com.oliveryasuna.jacococoverage.settings

import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.bindIntText
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.RowLayout
import com.intellij.ui.dsl.builder.bindText
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.dsl.builder.rows
import com.oliveryasuna.jacococoverage.JacocoCoverageBundle

/**
 * Settings | Tools | JaCoCo Coverage Watch.
 */
class JacocoWatchConfigurable(private val project: Project) :
    BoundConfigurable(JacocoCoverageBundle.message("settings.display.name")) {

    private val settings: JacocoWatchSettings = JacocoWatchSettings.getInstance(project)

    /**
     * The pattern list as the text area sees it: one glob per line.
     *
     * A text area rather than a list editor because these are usually typed once and then forgotten, and a
     * full add/remove/reorder widget for two lines of text is more ceremony than it is worth.
     */
    private var patternsText: String
        get() = settings.patterns.joinToString(System.lineSeparator())
        set(value) {
            settings.patterns = value.lines()
        }

    /** The excluded directory names as the text area sees them: one name per line. */
    private var excludedDirectoriesText: String
        get() = settings.excludedDirectoryNames.joinToString(System.lineSeparator())
        set(value) {
            settings.excludedDirectoryNames = value.lines()
        }

    override fun createPanel(): DialogPanel = panel {
        row {
            checkBox(JacocoCoverageBundle.message("settings.enabled"))
                .bindSelected(settings::enabled)
                .comment(JacocoCoverageBundle.message("settings.enabled.comment"))
        }

        group(JacocoCoverageBundle.message("settings.group.files")) {
            row {
                textArea()
                    .bindText(::patternsText)
                    .rows(PATTERN_AREA_ROWS)
                    .align(AlignX.FILL)
                    .comment(JacocoCoverageBundle.message("settings.patterns.comment"))
            }

            row(JacocoCoverageBundle.message("settings.excluded.directories")) {
                textArea()
                    .bindText(::excludedDirectoriesText)
                    .rows(EXCLUDED_AREA_ROWS)
                    .align(AlignX.FILL)
                    .comment(JacocoCoverageBundle.message("settings.excluded.directories.comment"))
            }.layout(RowLayout.LABEL_ALIGNED)
        }

        group(JacocoCoverageBundle.message("settings.group.behavior")) {
            row(JacocoCoverageBundle.message("settings.debounce")) {
                intTextField(JacocoWatchState.MIN_DEBOUNCE_MILLIS..JacocoWatchState.MAX_DEBOUNCE_MILLIS)
                    .bindIntText(settings::debounceMillis)
                    .comment(JacocoCoverageBundle.message("settings.debounce.comment"))
            }

            row(JacocoCoverageBundle.message("settings.poll")) {
                intTextField(JacocoWatchState.MIN_POLL_INTERVAL_SECONDS..JacocoWatchState.MAX_POLL_INTERVAL_SECONDS)
                    .bindIntText(settings::pollIntervalSeconds)
                    .comment(JacocoCoverageBundle.message("settings.poll.comment"))
            }

            row {
                checkBox(JacocoCoverageBundle.message("settings.activate.tool.window"))
                    .bindSelected(settings::activateToolWindow)
                    .comment(JacocoCoverageBundle.message("settings.activate.tool.window.comment"))
            }

            row {
                checkBox(JacocoCoverageBundle.message("settings.notify"))
                    .bindSelected(settings::notifyOnReload)
            }
        }
    }

    override fun apply() {
        super.apply()
        settings.fireChanged()
    }

    private companion object {

        const val PATTERN_AREA_ROWS: Int = 4

        const val EXCLUDED_AREA_ROWS: Int = 3
    }
}
