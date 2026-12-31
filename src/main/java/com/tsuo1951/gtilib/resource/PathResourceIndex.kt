package com.tsuo1951.gtilib.resource

import java.io.IOException
import java.io.UncheckedIOException
import java.nio.file.ClosedFileSystemException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.util.EnumMap
import java.util.function.BiConsumer
import java.util.function.Supplier

/** A mod can expose a filtered filesystem. Only index the directories Forge actually requests. */
class PathResourceIndex(private val archive: Path) {
    private val roots = EnumMap<ResourceCatalog.Root, Path>(ResourceCatalog.Root::class.java)
    private val namespaces = EnumMap<ResourceCatalog.Root, Set<String>>(ResourceCatalog.Root::class.java)
    private val caches = EnumMap<ResourceCatalog.Root, ResourceCache>(ResourceCatalog.Root::class.java)

    @Synchronized
    fun rememberNamespaces(root: ResourceCatalog.Root, names: Set<String>) {
        namespaces[root] = names.toSet()
    }

    @Synchronized
    fun contentKey(root: ResourceCatalog.Root): String? = caches[root]?.stamp?.contentKey

    fun list(
        root: ResourceCatalog.Root,
        namespace: String,
        directory: String,
        source: Supplier<Path>,
        output: BiConsumer<String, Path>,
    ): Boolean {
        val base: Path
        val paths: List<String>
        try {
            synchronized(this) {
                // A combined Forge pack asks each delegate about namespaces owned by other mods.
                if (namespaces[root]?.contains(namespace) == false) return true
                if (!ResourceCatalog.validNamespace(namespace) || !ResourceCatalog.isValidPath(directory)) return false
                val tree = roots.getOrPut(root) { source.get() }
                if (!tree.fileSystem.isReadOnly) return false
                val index = caches.getOrPut(root) { ResourceCache.open(archive, root.folder) }
                val key = "${root.folder}/$namespace/$directory"
                base = tree.resolve(namespace)
                paths = index.get(key) ?: collect(base, directory).also { index.put(key, it) }
            }
        } catch (_: IOException) {
            return false
        } catch (_: UncheckedIOException) {
            return false
        } catch (_: ClosedFileSystemException) {
            return false
        } catch (_: UnsupportedOperationException) {
            return false
        } catch (_: SecurityException) {
            return false
        }

        // Emit outside the lock. If downstream code throws, never replay partial output.
        for (path in paths) output.accept(path, base.resolve(path))
        return true
    }

    private fun collect(base: Path, directory: String): List<String> {
        val files = try {
            Files.find(base.resolve(directory), Int.MAX_VALUE, { _, attributes -> attributes.isRegularFile })
        } catch (_: NoSuchFileException) {
            return emptyList()
        }
        val separator = base.fileSystem.separator
        val result = ArrayList<String>()
        files.use { stream ->
            stream.forEach { file ->
                val relative = base.relativize(file).toString()
                val path = if (separator == "/") relative else relative.replace(separator, "/")
                if (ResourceCatalog.isValidPath(path)) result.add(path)
            }
        }
        return result
    }

    @Synchronized
    fun clear() {
        roots.clear()
        namespaces.clear()
        caches.clear()
    }
}
