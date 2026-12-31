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

/** One index per Forge pack. Never index a directory outside the mod's filtered filesystem. */
class PathResourceIndex(private val archive: Path) {
    private class Tree(val cache: ResourceCache) {
        private var path: Path? = null
        val bases = HashMap<String, Path>()
        var namespaces: Set<String>? = null

        fun root(source: Supplier<Path>): Path = path ?: source.get().toAbsolutePath().also { path = it }
    }

    private val trees = EnumMap<ResourceCatalog.Root, Tree>(ResourceCatalog.Root::class.java)

    private fun tree(root: ResourceCatalog.Root): Tree {
        return trees.getOrPut(root) { Tree(ResourceCache.open(archive, root.folder)) }
    }

    @Synchronized
    fun cachedNamespaces(root: ResourceCatalog.Root): Set<String>? {
        if (!StartupProfile.namespaces) return null
        val tree = tree(root)
        val names = tree.namespaces
        if (names != null) {
            if (names.isEmpty()) return null
            StartupProfile.Counter.NS_MEMORY.increment()
            return HashSet(names)
        }
        val saved = tree.cache.get(root.folder) ?: return null
        StartupProfile.Counter.NS_DISK.increment()
        tree.namespaces = saved.toSet()
        // Consumers may modify the returned set. Never lend them the index's own copy.
        return HashSet(saved)
    }

    @JvmOverloads
    @Synchronized
    fun rememberNamespaces(root: ResourceCatalog.Root, names: Set<String>, source: Supplier<Path>? = null) {
        StartupProfile.Counter.NS_FORGE.increment()
        val tree = tree(root)
        tree.namespaces = names.toSet()
        // Forge may return an empty set after an I/O failure, or assets if data is missing.
        // Keep those answers out of persistent storage.
        if (source == null || !StartupProfile.namespaces) return
        if (names.isEmpty() || names.any { !ResourceCatalog.validNamespace(it) }) return
        if (root == ResourceCatalog.Root.DATA && !Files.isDirectory(tree.root(source))) return
        tree.cache.put(root.folder, names.sorted())
    }

    /** A combined pack asks every delegate, even if only one of them owns this namespace. */
    @Synchronized
    fun excludes(root: ResourceCatalog.Root, namespace: String): Boolean {
        return trees[root]?.namespaces?.contains(namespace) == false
    }

    /** Original API for callers that require an already resolved file path. */
    fun list(
        root: ResourceCatalog.Root,
        namespace: String,
        directory: String,
        source: Supplier<Path>,
        output: BiConsumer<String, Path>,
    ): Boolean {
        return listDeferred(root, namespace, directory, source) { path, base -> output.accept(path, base.resolve(path)) }
    }

    fun listDeferred(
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
                val tree = tree(root)
                if (tree.namespaces?.contains(namespace) == false) return true
                if (!ResourceCatalog.validNamespace(namespace) || !ResourceCatalog.isValidPath(directory)) return false
                val folder = tree.root(source)
                if (!folder.fileSystem.isReadOnly) return false
                val key = "${root.folder}/$namespace/$directory"
                val cached = tree.cache.get(key)
                if (cached != null) {
                    StartupProfile.Counter.DIRECTORY_HIT.increment()
                    if (cached.isEmpty()) return true
                }
                base = tree.bases.getOrPut(namespace) { folder.resolve(namespace) }
                paths = cached ?: collect(base, directory).also { tree.cache.put(key, it) }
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

        // Pass the common base. The supplier resolves a file only if it survives pack priority and filtering.
        for (path in paths) output.accept(path, base)
        return true
    }

    private fun collect(base: Path, directory: String): List<String> {
        StartupProfile.Counter.DIRECTORY_SCAN.increment()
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
        trees.clear()
    }
}
