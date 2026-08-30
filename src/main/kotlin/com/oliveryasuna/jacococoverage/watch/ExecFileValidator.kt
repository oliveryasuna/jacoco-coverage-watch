package com.oliveryasuna.jacococoverage.watch

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/** Decides whether a file is worth handing to the platform. Blocking. */
fun interface ExecFileValidator {

    fun isReadable(path: Path): Boolean
}

/**
 * Accepts a file only when it starts with the header `org.jacoco.core.data.ExecutionDataWriter` writes.
 *
 * JaCoCo flushes the report as the test JVM exits, so a reload can easily race with a partial write. Handing
 * the platform a truncated file makes it log an exception and drop the coverage data, which looks to the user
 * like the plugin lost their results. Checking three bytes is much cheaper than recovering from that, and the
 * write that finishes the file triggers another reload anyway.
 */
class JacocoExecFileValidator : ExecFileValidator {

    override fun isReadable(path: Path): Boolean = try {
        Files.newInputStream(path).use { it.readNBytes(HEADER.size) }.contentEquals(HEADER)
    } catch (_: IOException) {
        false
    }

    companion object {

        /** `BLOCK_HEADER` followed by the `0xC0C0` magic number. */
        private val HEADER: ByteArray = byteArrayOf(0x01, 0xC0.toByte(), 0xC0.toByte())
    }
}
