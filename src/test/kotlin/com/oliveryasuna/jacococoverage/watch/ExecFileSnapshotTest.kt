package com.oliveryasuna.jacococoverage.watch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.nio.file.Path

class ExecFileSnapshotTest {

    @get:Rule
    val temporaryFolder: TemporaryFolder = TemporaryFolder()

    private val base: Path
        get() = temporaryFolder.root.toPath()

    @Test
    fun equalContentProducesEqualSnapshots() {
        val file = write("report.exec", 16)

        assertEquals(ExecFileSnapshot.of(listOf(file)), ExecFileSnapshot.of(listOf(file)))
    }

    @Test
    fun rewritingAFileChangesTheSnapshot() {
        val file = write("report.exec", 16)
        val before = ExecFileSnapshot.of(listOf(file))

        write("report.exec", 64)

        assertNotEquals(before, ExecFileSnapshot.of(listOf(file)))
    }

    @Test
    fun missingFilesAreSkippedRatherThanFailing() {
        val present = write("report.exec", 16)
        val absent = base.resolve("gone.exec")

        val snapshot = ExecFileSnapshot.of(listOf(present, absent))

        assertEquals(listOf(present), snapshot.files)
    }

    @Test
    fun directoriesAreNotFiles() {
        assertTrue(ExecFileSnapshot.of(listOf(base)).isEmpty)
    }

    @Test
    fun anEmptySnapshotIsTheSharedConstant() {
        assertEquals(ExecFileSnapshot.EMPTY, ExecFileSnapshot.of(emptyList()))
        assertTrue(ExecFileSnapshot.EMPTY.isEmpty)
    }

    @Test
    fun filesAreReportedInAStableOrder() {
        val second = write("b.exec", 8)
        val first = write("a.exec", 8)

        assertEquals(listOf(first, second), ExecFileSnapshot.of(listOf(second, first)).files)
    }

    private fun write(relativePath: String, size: Int): Path {
        val file = base.resolve(relativePath)
        Files.createDirectories(file.parent)
        Files.write(file, ByteArray(size))
        return file
    }
}
