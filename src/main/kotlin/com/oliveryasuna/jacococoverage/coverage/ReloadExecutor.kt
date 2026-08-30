package com.oliveryasuna.jacococoverage.coverage

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.project.Project
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Runs a reload wherever the platform requires it to run.
 *
 * The watcher works on a background dispatcher and should not have to care that the coverage APIs are
 * EDT bound, so the threading lives behind this seam.
 */
fun interface ReloadExecutor {

    suspend fun execute(request: CoverageReloadRequest): CoverageReloadResult
}

/**
 * Hops to the EDT and delegates to [JacocoCoverageReloader].
 *
 * `invokeLater` rather than a plain `Dispatchers.EDT` hop, because it acquires the write intent lock that
 * the coverage APIs expect, and because it is how the platform schedules its own suite changes.
 */
class EdtReloadExecutor(private val project: Project) : ReloadExecutor {

    override suspend fun execute(request: CoverageReloadRequest): CoverageReloadResult =
        suspendCancellableCoroutine { continuation ->
            ApplicationManager.getApplication().invokeLater(
                {
                    // Resume unconditionally. An expiry condition on invokeLater would drop the runnable and
                    // leave this coroutine suspended for good.
                    val result = if (project.isDisposed) {
                        CoverageReloadResult.Cancelled
                    } else {
                        JacocoCoverageReloader.getInstance(project).reload(request)
                    }
                    if (continuation.isActive) {
                        continuation.resume(result)
                    }
                },
                ModalityState.nonModal(),
            )
        }
}
