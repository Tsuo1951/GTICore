package com.tsuo1951.gtilib.resource

import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.util.Collections
import java.util.function.Consumer
import java.util.zip.ZipFile

/**
 * Read-only index for one pack. Keep separate catalogs for separate packs so
 * the caller can apply Minecraft's pack priority and reload lifecycle.
 */
class ResourceCatalog private constructor(
    private val assets: Map<String, List<String>>,
    private val data: Map<String, List<String>>,
) {
    enum class Root { ASSETS, DATA }

    fun namespaces(root: Root): Set<String> = Collections.unmodifiableSet(index(root).keys)

    internal fun hasNamespace(root: Root, namespace: String): Boolean = index(root).containsKey(namespace)

    fun contains(root: Root, namespace: String, path: String): Boolean {
        val paths = index(root)[namespace] ?: return false
        return paths.binarySearch(path) >= 0
    }

    /** Lists relative paths recursively. An empty directory selects the whole namespace. */
    fun forEachUnder(root: Root, namespace: String, directory: String, output: Consumer<String>) {
        val paths = index(root)[namespace] ?: return
        val prefix = if (directory.isEmpty() || directory.endsWith('/')) directory else "$directory/"
        // A directory entry is never stored, so the insertion point starts its range.
        val result = paths.binarySearch(prefix)
        var i = if (result < 0) result.inv() else result
        while (i < paths.size) {
            val path = paths[i++]
            if (!path.startsWith(prefix)) break
            output.accept(path)
        }
    }

    private fun index(root: Root) = if (root == Root.ASSETS) assets else data

    companion object {
        /** Reads entry names only. The caller retains ownership of [archive]. */
        @JvmStatic
        fun scan(archive: ZipFile): ResourceCatalog {
            val assets = HashMap<String, MutableList<String>>()
            val data = HashMap<String, MutableList<String>>()
            val entries = archive.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue
                val name = entry.name
                when {
                    name.startsWith("assets/") -> add(assets, name, "assets/".length)
                    name.startsWith("data/") -> add(data, name, "data/".length)
                }
            }
            for (paths in assets.values) paths.sort()
            for (paths in data.values) paths.sort()
            return ResourceCatalog(assets, data)
        }

        /** Indexes the visible files of an assets or data tree through its own filesystem. */
        @JvmStatic
        fun scanTree(root: Root, directory: Path): ResourceCatalog {
            val index = HashMap<String, MutableList<String>>()
            val files = try {
                Files.find(directory, Int.MAX_VALUE, { _, attributes -> attributes.isRegularFile })
            } catch (_: NoSuchFileException) {
                null
            }
            val separator = directory.fileSystem.separator
            files?.use { stream ->
                stream.forEach { path ->
                    val relative = directory.relativize(path).toString()
                    add(index, if (separator == "/") relative else relative.replace(separator, "/"), 0)
                }
            }
            for (paths in index.values) paths.sort()
            return if (root == Root.ASSETS) ResourceCatalog(index, emptyMap()) else ResourceCatalog(emptyMap(), index)
        }

        internal fun validNamespace(namespace: String) = namespace.isNotEmpty() && namespace != "." && namespace != ".." && namespace.all(::isValidChar)

        private fun add(index: MutableMap<String, MutableList<String>>, name: String, start: Int) {
            val slash = name.indexOf('/', start)
            if (slash <= start) return
            val namespace = name.substring(start, slash)
            val path = name.substring(slash + 1)
            if (!validNamespace(namespace)) return
            if (!isValidPath(path)) return
            index.getOrPut(namespace) { ArrayList() }.add(path)
        }

        private fun isValidChar(c: Char) = c in 'a'..'z' || c in '0'..'9' || c == '_' || c == '-' || c == '.'

        internal fun isValidPath(path: String): Boolean {
            var start = 0
            for (i in 0..path.length) {
                if (i == path.length || path[i] == '/') {
                    val length = i - start
                    if (length == 0) return false
                    if (length == 1 && path[start] == '.') return false
                    if (length == 2 && path.startsWith("..", start)) return false
                    start = i + 1
                } else if (!isValidChar(path[i])) {
                    return false
                }
            }
            return true
        }
    }
}
