package com.oliveryasuna.jacococoverage.watch

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes

/** Size and modification time of one file, which is as much as we need to notice a rewrite. */
data class ExecFileStamp(val size: Long, val lastModifiedMillis: Long)

/**
 * What the matched files looked like at one moment.
 *
 * Comparing two snapshots is how a redundant reload is avoided when the virtual file system and the poll
 * loop both report the same change.
 */
class ExecFileSnapshot private constructor(private val stamps: Map<Path, ExecFileStamp>) {

    val files: List<Path>
        get() = stamps.keys.sorted()

    val isEmpty: Boolean
        get() = stamps.isEmpty()

    override fun equals(other: Any?): Boolean = this === other || (other is ExecFileSnapshot && stamps == other.stamps)

    override fun hashCode(): Int = stamps.hashCode()

    override fun toString(): String = "ExecFileSnapshot(${stamps.size} file(s))"

    companion object {

        val EMPTY: ExecFileSnapshot = ExecFileSnapshot(emptyMap())

        fun of(paths: Iterable<Path>): ExecFileSnapshot {
            val stamps = paths.mapNotNull { path -> stamp(path)?.let { path to it } }.toMap()
            return if (stamps.isEmpty()) EMPTY else ExecFileSnapshot(stamps)
        }

        private fun stamp(path: Path): ExecFileStamp? = try {
            val attributes = Files.readAttributes(path, BasicFileAttributes::class.java)
            if (attributes.isRegularFile) {
                ExecFileStamp(attributes.size(), attributes.lastModifiedTime().toMillis())
            } else {
                null
            }
        } catch (_: IOException) {
            // The build deleting the report out from under us is normal, not exceptional.
            null
        }
    }
}
