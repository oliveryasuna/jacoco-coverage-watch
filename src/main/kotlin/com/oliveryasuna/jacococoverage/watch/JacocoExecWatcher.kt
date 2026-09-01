package com.oliveryasuna.jacococoverage.watch

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.oliveryasuna.jacococoverage.coverage.CoverageReloadResult
import com.oliveryasuna.jacococoverage.coverage.EdtReloadExecutor
import com.oliveryasuna.jacococoverage.coverage.ReloadExecutor
import com.oliveryasuna.jacococoverage.coverage.ReloadTrigger
import com.oliveryasuna.jacococoverage.notification.JacocoCoverageNotifier
import com.oliveryasuna.jacococoverage.settings.JacocoWatchSettings
import kotlinx.coroutines.CoroutineScope
import java.nio.file.InvalidPathException
import java.nio.file.Path

/**
 * Project level entry point: owns the current [WatchSession] and rebuilds it when settings change.
 *
 * The actual work is spread across the collaborators it assembles. This class only decides *whether* there
 * should be a session and hands the pieces to each other.
 */
@Service(Service.Level.PROJECT)
class JacocoExecWatcher(
    private val project: Project,
    private val coroutineScope: CoroutineScope,
) : Disposable {

    private val sessionLock = Any()

    private val validator: ExecFileValidator = JacocoExecFileValidator()

    private val executor: ReloadExecutor = EdtReloadExecutor(project)

    private var session: WatchSession? = null

    val isRunning: Boolean
        get() = synchronized(sessionLock) { session != null }

    /** Starts watching, replacing any session already running. */
    fun start() {
        stop()

        val settings = JacocoWatchSettings.getInstance(project)
        if (!settings.enabled) {
            return
        }

        val scope = currentScope()
        if (scope == null) {
            thisLogger().info("No usable JaCoCo watch patterns for ${project.name}; not watching")
            return
        }

        val started = newSession(scope, settings.toReloadPolicy())
        synchronized(sessionLock) { session = started }
        started.start()
    }

    /** Stops watching. Coverage that is already on screen is left where it is. */
    fun stop() {
        val stopped = synchronized(sessionLock) { session.also { session = null } }
        stopped?.stop()
    }

    fun restart() {
        start()
    }

    /**
     * Reloads immediately, whether or not watching is on.
     *
     * Running while stopped is intentional: the action stays useful as a one shot for people who would rather
     * not have a background watcher at all.
     */
    fun reloadNow() {
        val running = synchronized(sessionLock) { session }
        if (running != null) {
            running.reloadNow()
            return
        }

        val scope = currentScope()
        if (scope == null) {
            report(CoverageReloadResult.NoUsablePatterns, ReloadTrigger.MANUAL)
            return
        }

        // Not retained. It runs once on the service scope and is then garbage.
        newCoordinator(scope, JacocoWatchSettings.getInstance(project).toReloadPolicy()).reloadNow()
    }

    override fun dispose() {
        stop()
    }

    private fun currentScope(): WatchScope? {
        val base = projectBase() ?: return null
        return WatchScope.create(base, JacocoWatchSettings.getInstance(project).patterns)
    }

    private fun projectBase(): Path? {
        val basePath = project.basePath ?: return null
        return try {
            Path.of(basePath)
        } catch (_: InvalidPathException) {
            thisLogger().warn("Project base path is not a valid file system path: $basePath")
            null
        }
    }

    private fun newSession(scope: WatchScope, policy: ReloadPolicy): WatchSession {
        val coordinator = newCoordinator(scope, policy)
        val sources = listOf(
            VfsChangeSource(project),
            PollingChangeSource(coroutineScope, policy.pollIntervalMillis, coordinator),
        )
        return WatchSession(scope, coordinator, sources)
    }

    private fun newCoordinator(scope: WatchScope, policy: ReloadPolicy): ReloadCoordinator =
        ReloadCoordinator(
            scope = scope,
            coroutineScope = coroutineScope,
            locator = newLocator(),
            validator = validator,
            policy = policy,
            executor = executor,
            onResult = { result, trigger -> report(result, trigger, policy) },
        )

    /**
     * Builds the locator from the currently configured exclusions.
     *
     * Rebuilt per coordinator rather than cached so an edit to the excluded directories takes effect on the
     * next watch restart, the same way pattern and timing changes already do.
     */
    private fun newLocator(): ExecFileLocator =
        GlobExecFileLocator(prunedDirectoryNames = JacocoWatchSettings.getInstance(project).excludedDirectoryNames.toSet())

    private fun report(result: CoverageReloadResult, trigger: ReloadTrigger, policy: ReloadPolicy? = null) {
        val notifyOnSuccess = policy?.shouldNotify(trigger) ?: trigger.userInitiated
        JacocoCoverageNotifier.getInstance(project).report(result, trigger, notifyOnSuccess)
    }

    companion object {

        fun getInstance(project: Project): JacocoExecWatcher = project.service()
    }
}
