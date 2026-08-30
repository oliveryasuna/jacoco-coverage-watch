package com.oliveryasuna.jacococoverage.watch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Path

class WatchScopeTest {

    private val base: Path = Path.of("/home/dev/project")

    @Test
    fun watchRootIsTheWildcardFreePrefix() {
        assertEquals(setOf(base.resolve("build/jacoco")), rootsFor("build/jacoco/*.exec"))
    }

    @Test
    fun recursivePatternWatchesTheWholeProject() {
        assertEquals(setOf(base), rootsFor("**/build/jacoco/*.exec"))
    }

    @Test
    fun nestedRootsCollapseIntoTheirAncestor() {
        assertEquals(setOf(base.resolve("build")), rootsFor("build/*.exec", "build/jacoco/*.exec"))
    }

    @Test
    fun distinctRootsAreKeptApart() {
        assertEquals(
            setOf(base.resolve("app/build/jacoco"), base.resolve("lib/build/jacoco")),
            rootsFor("app/build/jacoco/*.exec", "lib/build/jacoco/*.exec"),
        )
    }

    @Test
    fun creationFailsWhenNothingIsUsable() {
        assertNull(WatchScope.create(base, emptyList()))
        assertNull(WatchScope.create(base, listOf("  ", "..")))
    }

    @Test
    fun relativizeAcceptsOnlyPathsInsideTheProject() {
        val scope = scopeFor("build/jacoco/*.exec")

        assertEquals("build/jacoco/test.exec", scope.relativize("/home/dev/project/build/jacoco/test.exec"))
        assertNull(scope.relativize("/home/dev/project"))
        assertNull(scope.relativize("/home/dev/other/build/jacoco/test.exec"))
        assertNull(scope.relativize("/elsewhere/build/jacoco/test.exec"))
    }

    @Test
    fun relativizeDoesNotMatchASiblingWithASharedPrefix() {
        val scope = scopeFor("build/jacoco/*.exec")

        // "/home/dev/project-old" starts with the base string but is a different directory.
        assertNull(scope.relativize("/home/dev/project-old/build/jacoco/test.exec"))
    }

    @Test
    fun absoluteMatchingCombinesRelativizeAndGlob() {
        val scope = scopeFor("build/jacoco/*.exec")

        assertTrue(scope.matchesAbsolute("/home/dev/project/build/jacoco/test.exec"))
        assertFalse(scope.matchesAbsolute("/home/dev/project/build/jacoco/test.txt"))
        assertFalse(scope.matchesAbsolute("/home/dev/project/src/Main.kt"))
    }

    @Test
    fun patternTextsAreReportedForMessages() {
        assertEquals(listOf("build/jacoco/*.exec"), scopeFor("./build/jacoco/*.exec").patternTexts)
    }

    private fun scopeFor(vararg patterns: String): WatchScope =
        requireNotNull(WatchScope.create(base, patterns.toList()))

    private fun rootsFor(vararg patterns: String): Set<Path> = scopeFor(*patterns).roots
}
