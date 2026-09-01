package com.oliveryasuna.jacococoverage.watch

import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

/** Finds the execution data files a [WatchScope] currently matches. Blocking. */
fun interface ExecFileLocator {

    fun locate(scope: WatchScope): List<Path>
}

/**
 * Walks the scope's roots and keeps whatever matches its patterns.
 *
 * For the default pattern this is a single listing of `build/jacoco`, which is why it is affordable to run
 * on a timer. A recursive pattern makes it walk the project instead, so the traversal is depth limited and
 * skips the directories that are never worth descending into.
 */
class GlobExecFileLocator(
    private val maxDepth: Int = DEFAULT_MAX_DEPTH,
    private val prunedDirectoryNames: Set<String> = DEFAULT_PRUNED_DIRECTORY_NAMES,
) : ExecFileLocator {

    override fun locate(scope: WatchScope): List<Path> {
        val found = sortedSetOf<Path>()

        for (root in scope.roots) {
            if (!Files.isDirectory(root)) {
                // build/jacoco legitimately does not exist until the first run with coverage.
                continue
            }
            try {
                Files.walkFileTree(root, emptySet(), maxDepth, Collector(scope, found))
            } catch (_: IOException) {
                // A directory vanishing mid build is expected. Whatever was collected so far still stands.
            }
        }
        return found.toList()
    }

    private inner class Collector(
        private val scope: WatchScope,
        private val sink: MutableSet<Path>,
    ) : SimpleFileVisitor<Path>() {

        override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult =
            if (dir.fileName?.toString() in prunedDirectoryNames) {
                FileVisitResult.SKIP_SUBTREE
            } else {
                FileVisitResult.CONTINUE
            }

        override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
            if (attrs.isRegularFile) {
                val relative = relativize(file)
                if (relative != null && scope.matchesRelative(relative)) {
                    sink.add(file)
                }
            }
            return FileVisitResult.CONTINUE
        }

        override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult = FileVisitResult.CONTINUE

        private fun relativize(file: Path): String? = try {
            scope.base.relativize(file).joinToString("/")
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    companion object {

        const val DEFAULT_MAX_DEPTH: Int = 16

        /**
         * Directory names never worth descending into when looking for reports.
         *
         * The version control and tooling dirs are pruned because they never hold JaCoCo output. `tmp` and
         * `.gradle-test-kit` are pruned because they do: Gradle TestKit runs each functional test in a nested
         * build under `build/tmp/<task>/work/.gradle-test-kit/…`, and that inner build writes its own
         * `<task>.exec` under a nested `build/jacoco`. A recursive globstar pattern ending in `build/jacoco`
         * would otherwise match both the real report and this phantom copy, since both paths end the same way.
         */
        val DEFAULT_PRUNED_DIRECTORY_NAMES: Set<String> =
            setOf(".git", ".hg", ".svn", ".idea", "node_modules", "tmp", ".gradle-test-kit")
    }
}
