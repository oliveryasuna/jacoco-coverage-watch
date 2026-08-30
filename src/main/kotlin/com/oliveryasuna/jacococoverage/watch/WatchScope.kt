package com.oliveryasuna.jacococoverage.watch

import java.nio.file.Path

/**
 * Everything that describes *what* is being watched: the project root, the compiled patterns, and the
 * directories those patterns can possibly match under.
 *
 * Deliberately free of IntelliJ types so it can be built and asserted on in a plain unit test.
 */
class WatchScope private constructor(
    val base: Path,
    val patterns: List<GlobPattern>,
    val roots: Set<Path>,
) {

    /**
     * The project root as it appears in virtual file system paths, which always use `/`.
     *
     * Kept as a string so an incoming VFS event can be rejected without allocating a [Path]. The listener
     * runs on the write thread for every batch of events in the IDE, so it has to stay cheap.
     */
    private val vfsBase: String = base.toString().replace('\\', '/').trimEnd('/')

    val patternTexts: List<String>
        get() = patterns.map(GlobPattern::text)

    /** Turns an absolute VFS path into a project relative one, or `null` when it is outside the project. */
    fun relativize(absolutePath: String): String? {
        if (absolutePath.length <= vfsBase.length + 1) return null
        if (!absolutePath.startsWith(vfsBase)) return null
        if (absolutePath[vfsBase.length] != '/') return null
        return absolutePath.substring(vfsBase.length + 1)
    }

    fun matchesAbsolute(absolutePath: String): Boolean {
        val relative = relativize(absolutePath) ?: return false
        return matchesRelative(relative)
    }

    fun matchesRelative(relativePath: String): Boolean = patterns.any { it.matches(relativePath) }

    override fun toString(): String = "WatchScope(base=$base, patterns=$patternTexts, roots=$roots)"

    companion object {

        /**
         * Builds a scope, or returns `null` when nothing usable was configured.
         *
         * A null scope is not an error. It is what an empty pattern list looks like, and the watcher treats
         * it the same as being switched off.
         */
        fun create(base: Path, rawPatterns: Iterable<String>): WatchScope? {
            val patterns = GlobPattern.parseAll(rawPatterns)
            if (patterns.isEmpty()) return null

            val roots = rootsFor(base, patterns)
            if (roots.isEmpty()) return null

            return WatchScope(base, patterns, roots)
        }

        /**
         * The directories that must be watched to observe every file the patterns can match.
         *
         * Nested roots collapse into their shallowest ancestor, so a pattern rooted at `build` next to one
         * rooted at `build/jacoco` produces a single watch on `build` rather than two overlapping ones.
         */
        private fun rootsFor(base: Path, patterns: List<GlobPattern>): Set<Path> {
            val candidates = patterns
                .map { base.resolve(it.literalPrefix).normalize() }
                .toSet()

            return candidates
                .filterNot { candidate -> candidates.any { it != candidate && candidate.startsWith(it) } }
                .toSet()
        }
    }
}
