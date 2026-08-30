package com.oliveryasuna.jacococoverage.watch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.nio.file.Path

class ExecFileLocatorTest {

    @get:Rule
    val temporaryFolder: TemporaryFolder = TemporaryFolder()

    private val locator = GlobExecFileLocator()

    private val base: Path
        get() = temporaryFolder.root.toPath()

    @Test
    fun findsOnlyMatchingFiles() {
        write("build/jacoco/test.exec")
        write("build/jacoco/integrationTest.exec")
        write("build/jacoco/nested/deep.exec")
        write("build/jacoco/notes.txt")

        assertEquals(
            listOf(base.resolve("build/jacoco/integrationTest.exec"), base.resolve("build/jacoco/test.exec")),
            locator.locate(scopeFor("build/jacoco/*.exec")),
        )
    }

    @Test
    fun toleratesAMissingRoot() {
        assertTrue(locator.locate(scopeFor("build/jacoco/*.exec")).isEmpty())
    }

    @Test
    fun mergesMatchesFromSeveralRoots() {
        write("app/build/jacoco/test.exec")
        write("lib/build/jacoco/test.exec")

        val found = locator.locate(scopeFor("app/build/jacoco/*.exec", "lib/build/jacoco/*.exec"))

        assertEquals(
            listOf(base.resolve("app/build/jacoco/test.exec"), base.resolve("lib/build/jacoco/test.exec")),
            found,
        )
    }

    @Test
    fun aFileMatchedByTwoPatternsIsReportedOnce() {
        write("build/jacoco/test.exec")

        assertEquals(1, locator.locate(scopeFor("build/jacoco/*.exec", "**/*.exec")).size)
    }

    @Test
    fun prunedDirectoriesAreNotDescendedInto() {
        write("node_modules/pkg/build/jacoco/test.exec")
        write("app/build/jacoco/test.exec")

        assertEquals(
            listOf(base.resolve("app/build/jacoco/test.exec")),
            locator.locate(scopeFor("**/build/jacoco/*.exec")),
        )
    }

    @Test
    fun traversalStopsAtTheDepthLimit() {
        write("a/b/c/report.exec")

        val shallow = GlobExecFileLocator(maxDepth = 2)

        assertTrue(shallow.locate(scopeFor("**/*.exec")).isEmpty())
    }

    private fun scopeFor(vararg patterns: String): WatchScope =
        requireNotNull(WatchScope.create(base, patterns.toList()))

    private fun write(relativePath: String): Path {
        val file = base.resolve(relativePath)
        Files.createDirectories(file.parent)
        Files.write(file, ByteArray(8))
        return file
    }
}
