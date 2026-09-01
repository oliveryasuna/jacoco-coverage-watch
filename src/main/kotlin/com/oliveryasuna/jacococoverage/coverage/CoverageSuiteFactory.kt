package com.oliveryasuna.jacococoverage.coverage

import com.intellij.coverage.CoverageDataManager
import com.intellij.coverage.CoverageRunner
import com.intellij.coverage.CoverageSuite
import com.intellij.coverage.JaCoCoCoverageRunner
import com.intellij.openapi.project.Project
import java.io.File

/**
 * Registers the platform coverage suites this plugin owns.
 *
 * Pulled out of the reloader so the suite lifecycle, which is the part with the sharp edges, sits in one
 * place and can be reasoned about on its own.
 */
interface CoverageSuiteFactory {

    /** The runner these suites are built for, or `null` when it is not registered in this IDE. */
    fun runner(): CoverageRunner?

    /** Registers one external suite per file. May return fewer suites than files. */
    fun createSuites(runner: CoverageRunner, files: List<File>): List<CoverageSuite>

    /**
     * Drops suites from the manager without touching the files on disk.
     *
     * The distinction matters: `removeCoverageSuite` calls through to `deleteCachedCoverageData`, which
     * deletes the `.exec` file. Reloading every few seconds through that method would quietly destroy the
     * user's reports.
     */
    fun discardSuites(suites: List<CoverageSuite>)
}

/**
 * Builds external JaCoCo suites through [CoverageDataManager].
 *
 * A fresh suite per reload is not wasteful, it is the mechanism. A suite carries the file timestamp and
 * caches its `ProjectData` behind a soft reference, so reusing one would replay the previous run instead of
 * reading the file again.
 */
class ExternalJacocoSuiteFactory(private val project: Project) : CoverageSuiteFactory {

    /**
     * Resolves the runner by type rather than by id.
     *
     * [CoverageRunner.getInstanceById] looks like the natural fit, but it is annotated `@ApiStatus.Internal`,
     * which the JetBrains plugin verifier rejects. The typed lookup is public API, and the hard dependency on
     * the `Coverage` plugin that it introduces is one this plugin already declares in `plugin.xml`.
     */
    override fun runner(): CoverageRunner? = CoverageRunner.getInstance(JaCoCoCoverageRunner::class.java)

    override fun createSuites(runner: CoverageRunner, files: List<File>): List<CoverageSuite> {
        val manager = CoverageDataManager.getInstance(project)

        // The java.io.File overload, deliberately. 2026.2 added a java.nio.file.Path overload and deprecated
        // this one, but the Path overload does not exist in 2025.3, which is this plugin's sinceBuild. Calling
        // it would be a NoSuchMethodError on every IDE older than 2026.2. Deprecated-but-present beats absent,
        // so this stays until sinceBuild moves past 262.
        return files.mapNotNull { manager.addExternalCoverageSuite(it, runner) }
    }

    override fun discardSuites(suites: List<CoverageSuite>) {
        val manager = CoverageDataManager.getInstance(project)
        suites.forEach(manager::unregisterCoverageSuite)
    }

    companion object {

        /**
         * The id declared by [JaCoCoCoverageRunner].
         *
         * Not used to look the runner up, only to assert in tests that the runner resolved is the expected one.
         */
        const val JACOCO_RUNNER_ID: String = "jacoco"
    }
}
