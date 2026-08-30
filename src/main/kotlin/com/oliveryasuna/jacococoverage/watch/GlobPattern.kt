package com.oliveryasuna.jacococoverage.watch

import java.nio.file.FileSystems
import java.nio.file.Path
import java.nio.file.PathMatcher

/**
 * A single project relative glob, validated and compiled once.
 *
 * Patterns always use `/` as the separator regardless of the platform, so the same configuration works on
 * Windows and on Unix. The JDK glob syntax accepts `/` on both, which is what makes that possible.
 */
class GlobPattern private constructor(val text: String) {

    private val matcher: PathMatcher = FileSystems.getDefault().getPathMatcher(GLOB_SYNTAX + text)

    /**
     * The leading run of segments that contain no wildcard.
     *
     * A pattern ending in `jacoco` then a wildcard segment yields `build/jacoco`, which is the deepest
     * directory worth watching for it.
     * A pattern that starts with a wildcard yields the empty string, meaning the project root.
     */
    val literalPrefix: String = text.split(SEPARATOR)
        .dropLast(1)
        .takeWhile { segment -> segment.none(::isWildcard) }
        .joinToString(SEPARATOR.toString())

    fun matches(relativePath: String): Boolean {
        if (relativePath.isEmpty()) {
            return false
        }
        return matcher.matches(Path.of(relativePath))
    }

    override fun equals(other: Any?): Boolean = this === other || (other is GlobPattern && text == other.text)

    override fun hashCode(): Int = text.hashCode()

    override fun toString(): String = text

    companion object {

        private const val GLOB_SYNTAX = "glob:"

        private const val SEPARATOR = '/'

        private const val CURRENT_DIRECTORY = "./"

        private const val PARENT_DIRECTORY = ".."

        private val WILDCARDS = charArrayOf('*', '?', '[', ']', '{', '}')

        /**
         * Parses a user supplied pattern, or returns `null` when it cannot be used.
         *
         * Absolute patterns and patterns that climb out of the project are rejected rather than repaired. The
         * watcher only ever looks inside the project, and silently rewriting someone's pattern into a
         * different one is worse than ignoring it.
         */
        fun parseOrNull(raw: String): GlobPattern? {
            var text = raw.trim().replace('\\', SEPARATOR)
            while (text.startsWith(CURRENT_DIRECTORY)) {
                text = text.removePrefix(CURRENT_DIRECTORY)
            }
            text = text.trimStart(SEPARATOR)

            if (text.isEmpty() || text == PARENT_DIRECTORY || text.startsWith(PARENT_DIRECTORY + SEPARATOR)) {
                return null
            }
            return GlobPattern(text)
        }

        /** Parses everything that can be parsed, dropping the rest. */
        fun parseAll(raw: Iterable<String>): List<GlobPattern> = raw.mapNotNull(::parseOrNull).distinct()

        private fun isWildcard(character: Char): Boolean = character in WILDCARDS
    }
}
