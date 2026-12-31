package com.tsuo1951.gtilib.resource

import java.io.IOException
import java.io.UncheckedIOException
import java.nio.file.ClosedFileSystemException
import java.nio.file.Path
import java.util.EnumMap
import java.util.function.BiConsumer
import java.util.function.Supplier

/**
 * Keeps one catalog for each resource root of a packaged Forge mod.
 * Paths are resolved through the mod's filesystem, including its filters.
 */
class PathResourceIndex {
    private data class IndexedRoot(val directory: Path, val catalog: ResourceCatalog)

    private val roots = EnumMap<ResourceCatalog.Root, IndexedRoot>(ResourceCatalog.Root::class.java)

    /**
     * Returns false if the caller must use normal pack traversal.
     * A successful lookup may produce zero resources.
     */
    fun list(
        root: ResourceCatalog.Root,
        namespace: String,
        directory: String,
        source: Supplier<Path>,
        output: BiConsumer<String, Path>,
    ): Boolean {
        if (!ResourceCatalog.validNamespace(namespace) || !ResourceCatalog.isValidPath(directory)) return false
        val index = getIndex(root, source) ?: return false
        val catalog = index.catalog
        if (!catalog.hasNamespace(root, namespace)) return true
        val base = index.directory.resolve(namespace)
        // Forge also accepts a regular file as the requested path.
        if (catalog.contains(root, namespace, directory)) {
            output.accept(directory, base.resolve(directory))
        }
        catalog.forEachUnder(root, namespace, directory) { path ->
            output.accept(path, base.resolve(path))
        }
        return true
    }

    @Synchronized
    private fun getIndex(root: ResourceCatalog.Root, source: Supplier<Path>): IndexedRoot? {
        roots[root]?.let { return it }
        return try {
            val directory = source.get()
            if (!directory.fileSystem.isReadOnly) return null
            IndexedRoot(directory, ResourceCatalog.scanTree(root, directory)).also { roots[root] = it }
        } catch (_: IOException) {
            null
        } catch (_: UncheckedIOException) {
            null
        } catch (_: ClosedFileSystemException) {
            null
        } catch (_: UnsupportedOperationException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    @Synchronized
    fun clear() {
        roots.clear()
    }
}
