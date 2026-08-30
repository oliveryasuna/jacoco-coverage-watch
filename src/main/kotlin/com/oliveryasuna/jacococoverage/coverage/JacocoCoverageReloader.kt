package com.oliveryasuna.jacococoverage.coverage

import com.intellij.coverage.CoverageDataManager
import com.intellij.coverage.CoverageSuite
import com.intellij.coverage.CoverageSuitesBundle
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.util.concurrency.annotations.RequiresEdt
import java.nio.file.Path

/**
 * The only class that talks to the platform coverage machinery.
 *
 * Everything above this knows about files and outcomes; everything below is `CoverageDataManager`.
 */
@Service(Service.Level.PROJECT)
class JacocoCoverageReloader(private val project: Project) {

    private val suiteFactory: CoverageSuiteFactory = ExternalJacocoSuiteFactory(project)

    /** Suites registered by the previous reload, discarded once their replacements are live. */
    private var ownedSuites: List<CoverageSuite> = emptyList()

    @RequiresEdt
    fun reload(request: CoverageReloadRequest): CoverageReloadResult {
        val runner = suiteFactory.runner() ?: return CoverageReloadResult.RunnerUnavailable

        val suites = suiteFactory.createSuites(runner, request.files.map(Path::toFile))
        if (suites.isEmpty()) {
            return CoverageReloadResult.SuiteCreationFailed
        }

        // A bundle of several suites merges their data, which is what turns a multi module build into one
        // coverage view instead of a suite chooser dialog.
        val bundle = CoverageSuitesBundle(suites.toTypedArray())
        bundle.setShouldActivateToolWindow(request.activateToolWindow)

        val superseded = ownedSuites
        ownedSuites = suites

        CoverageDataManager.getInstance(project).chooseSuitesBundle(bundle)

        // Afterwards, because chooseSuitesBundle has already closed the previous bundle by then. This only
        // prunes the suite chooser of entries nobody will pick again.
        suiteFactory.discardSuites(superseded)

        return CoverageReloadResult.Loaded(request.files)
    }

    /** Forgets the suites this plugin registered. Files on disk are left alone. */
    @RequiresEdt
    fun releaseOwnedSuites() {
        val superseded = ownedSuites
        ownedSuites = emptyList()
        suiteFactory.discardSuites(superseded)
    }

    companion object {

        fun getInstance(project: Project): JacocoCoverageReloader = project.service()
    }
}
