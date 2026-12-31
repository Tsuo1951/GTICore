package com.tsuo1951.gtilib.resource

import net.minecraftforge.fml.loading.FMLPaths
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import java.security.MessageDigest
import java.util.HexFormat
import java.util.concurrent.TimeUnit

/** Cheap change detection for physical archives. Virtual and development sources stay in memory. */
internal data class ResourceFingerprint(
    val archive: Path,
    val destination: Path,
    val kind: String,
    val size: Long,
    val modified: Long,
    val identity: String,
) {
    val contentKey = "${destination.fileName}:$size:$modified:$identity"

    fun stillCurrent(): Boolean {
        val attributes = Files.readAttributes(archive, BasicFileAttributes::class.java)
        return attributes.isRegularFile && identity == identityOf(archive, attributes) && size == attributes.size() &&
            modified == attributes.lastModifiedTime().to(TimeUnit.NANOSECONDS)
    }

    companion object {
        private fun identityOf(path: Path, attrs: BasicFileAttributes): String {
            val changed = try {
                Files.getAttribute(path, "unix:ctime").toString()
            } catch (_: Exception) {
                attrs.creationTime().toString()
            }
            return "${attrs.fileKey()}:$changed"
        }

        fun cacheDirectory(): Path = FMLPaths.GAMEDIR.get().resolve(".gtilib/cache/resources")

        fun capture(source: Path, kind: String): ResourceFingerprint? {
            if (source.fileSystem != FileSystems.getDefault()) return null
            val path = source.toAbsolutePath().normalize()
            val attributes = Files.readAttributes(path, BasicFileAttributes::class.java)
            if (!attributes.isRegularFile) return null

            val digest = MessageDigest.getInstance("SHA-256").digest(path.toString().toByteArray())
            val id = HexFormat.of().formatHex(digest, 0, 16)
            val target = cacheDirectory().resolve("$kind-$id.bin")
            return ResourceFingerprint(
                path, target, kind, attributes.size(),
                attributes.lastModifiedTime().to(TimeUnit.NANOSECONDS), identityOf(path, attributes),
            )
        }
    }
}

