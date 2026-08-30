package com.oliveryasuna.jacococoverage.watch

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.nio.file.Path

class JacocoExecFileValidatorTest {

    @get:Rule
    val temporaryFolder: TemporaryFolder = TemporaryFolder()

    private val validator = JacocoExecFileValidator()

    private val base: Path
        get() = temporaryFolder.root.toPath()

    @Test
    fun acceptsAJacocoReport() {
        assertTrue(validator.isReadable(write("test.exec", JACOCO_HEADER + ByteArray(16))))
    }

    @Test
    fun rejectsAnEmptyFile() {
        assertFalse(validator.isReadable(write("empty.exec", ByteArray(0))))
    }

    @Test
    fun rejectsATruncatedHeader() {
        assertFalse(validator.isReadable(write("truncated.exec", byteArrayOf(0x01, 0xC0.toByte()))))
    }

    @Test
    fun rejectsAForeignFormat() {
        assertFalse(validator.isReadable(write("archive.exec", "PK".toByteArray())))
    }

    @Test
    fun rejectsAMissingFile() {
        assertFalse(validator.isReadable(base.resolve("absent.exec")))
    }

    @Test
    fun rejectsADirectory() {
        assertFalse(validator.isReadable(base))
    }

    private fun write(relativePath: String, content: ByteArray): Path {
        val file = base.resolve(relativePath)
        Files.createDirectories(file.parent)
        Files.write(file, content)
        return file
    }

    private companion object {

        /** BLOCK_HEADER, the 0xC0C0 magic number and a format version, as JaCoCo writes them. */
        val JACOCO_HEADER: ByteArray = byteArrayOf(0x01, 0xC0.toByte(), 0xC0.toByte(), 0x10, 0x07)
    }
}
