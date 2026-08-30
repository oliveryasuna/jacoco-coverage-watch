package com.oliveryasuna.jacococoverage.watch

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import com.intellij.util.messages.MessageBusConnection
import com.oliveryasuna.jacococoverage.coverage.ReloadTrigger
import java.nio.file.Path

/**
 * Reacts to virtual file system events under the watched roots.
 *
 * The explicit watch request matters. `build` is usually excluded from the project, and the IDE only reports
 * events for paths it has been asked to watch, so without this the listener would simply never fire for the
 * one directory we care about.
 */
class VfsChangeSource(private val project: Project) : ChangeSource {

    private var connection: MessageBusConnection? = null

    private var watchRequests: Set<LocalFileSystem.WatchRequest> = emptySet()

    override fun start(scope: WatchScope, sink: ChangeSink) {
        val fileSystem = LocalFileSystem.getInstance()
        watchRequests = fileSystem.addRootsToWatch(scope.roots.map(Path::toString), true)

        connection = project.messageBus.connect().apply {
            subscribe(
                VirtualFileManager.VFS_CHANGES,
                object : BulkFileListener {

                    override fun after(events: List<VFileEvent>) {
                        // Runs on the write thread for every batch of events in the IDE, so this stays to a
                        // prefix test and a glob match. No file system access here.
                        if (events.any { scope.matchesAbsolute(it.path) }) {
                            sink.onPossibleChange(ReloadTrigger.FILE_SYSTEM)
                        }
                    }
                },
            )
        }
    }

    override fun stop() {
        connection?.disconnect()
        connection = null

        if (watchRequests.isNotEmpty()) {
            LocalFileSystem.getInstance().removeWatchedRoots(watchRequests)
            watchRequests = emptySet()
        }
    }
}
