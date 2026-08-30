package com.oliveryasuna.jacococoverage.watch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobPatternTest {

    @Test
    fun parsingStripsRedundantPrefixes() {
        assertEquals("build/jacoco/*.exec", parse("  build/jacoco/*.exec  ").text)
        assertEquals("build/jacoco/*.exec", parse("./build/jacoco/*.exec").text)
        assertEquals("build/jacoco/*.exec", parse("/build/jacoco/*.exec").text)
        assertEquals("build/jacoco/*.exec", parse("build\\jacoco\\*.exec").text)
    }

    @Test
    fun parsingRejectsPatternsThatLeaveTheProject() {
        assertNull(GlobPattern.parseOrNull(""))
        assertNull(GlobPattern.parseOrNull("   "))
        assertNull(GlobPattern.parseOrNull(".."))
        assertNull(GlobPattern.parseOrNull("../other/build/jacoco/*.exec"))
    }

    @Test
    fun parsingDoesNotConfuseDotDotWithALeadingDotFile() {
        assertNotNull(GlobPattern.parseOrNull("..hidden/report.exec"))
    }

    @Test
    fun literalPrefixStopsAtTheFirstWildcard() {
        assertEquals("build/jacoco", parse("build/jacoco/*.exec").literalPrefix)
        assertEquals("", parse("**/build/jacoco/*.exec").literalPrefix)
        assertEquals("target", parse("target/jacoco.exec").literalPrefix)
        assertEquals("app", parse("app/*/jacoco/*.exec").literalPrefix)
    }

    @Test
    fun matchingHonoursGlobDepth() {
        val pattern = parse("build/jacoco/*.exec")

        assertTrue(pattern.matches("build/jacoco/test.exec"))
        assertFalse(pattern.matches("build/jacoco/nested/test.exec"))
        assertFalse(pattern.matches("build/jacoco/test.txt"))
        assertFalse(pattern.matches("other/jacoco/test.exec"))
        assertFalse(pattern.matches(""))
    }

    @Test
    fun recursiveGlobMatchesAtAnyDepth() {
        val pattern = parse("**/build/jacoco/*.exec")

        assertTrue(pattern.matches("app/build/jacoco/test.exec"))
        assertTrue(pattern.matches("group/app/build/jacoco/test.exec"))
    }

    @Test
    fun parseAllDropsUnusableEntriesAndDuplicates() {
        val patterns = GlobPattern.parseAll(listOf("build/jacoco/*.exec", "  ", "..", "./build/jacoco/*.exec"))

        assertEquals(listOf("build/jacoco/*.exec"), patterns.map(GlobPattern::text))
    }

    @Test
    fun equalityIsByText() {
        assertEquals(parse("build/jacoco/*.exec"), parse("/build/jacoco/*.exec"))
        assertEquals(parse("build/jacoco/*.exec").hashCode(), parse("./build/jacoco/*.exec").hashCode())
    }

    private fun parse(raw: String): GlobPattern = requireNotNull(GlobPattern.parseOrNull(raw)) { "unparseable: $raw" }
}
