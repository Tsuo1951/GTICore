package com.tsuo1951.gtilib.resource

import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * Each folder records a window in the original traversal. ZIP paths are sorted,
 * while a provider may interleave folders. Keep its order even in that case.
 */
internal class ResourceTree(private val paths: List<String>) {
    private class Folder(val first: Int) {
        var limit = first
        var count = 0
        val children = HashMap<String, Folder>()
    }

    private val root = Folder(0)

    private val indexed = build()

    private fun build(): Boolean {
        var folders = 0
        for ((i, path) in paths.withIndex()) {
            var node = root
            var offset = 0
            while (true) {
                val slash = path.indexOf('/', offset)
                if (slash < 0) break
                val segment = path.substring(offset, slash)
                node = node.children.getOrPut(segment) {
                    if (++folders > 4096) {
                        root.children.clear()
                        return false
                    }
                    Folder(i)
                }
                node.limit = i + 1
                node.count++
                offset = slash + 1
            }
        }
        return true
    }

    fun under(directory: String): List<String> {
        if (directory.isEmpty()) return paths
        if (!indexed) {
            val prefix = "$directory/"
            return paths.filter { it.startsWith(prefix) }
        }
        var node = root
        for (segment in directory.split('/')) node = node.children[segment] ?: return emptyList()
        val window = paths.subList(node.first, node.limit)
        if (node.count == window.size) return window
        val prefix = "$directory/"
        return window.filter { it.startsWith(prefix) }
    }

    companion object {
        // A record inherits whole directory segments from its immediate predecessor.
        // No parent tables, recursion or reordering are needed on disk.
        fun write(output: DataOutputStream, paths: List<String>) {
            var previous = ""
            for (path in paths) {
                var prefix = 0
                for (i in 0 until minOf(previous.length, path.length)) {
                    if (path[i] != previous[i]) break
                    if (path[i] == '/' && i < 65535) prefix = i + 1
                }
                output.writeShort(prefix)
                output.writeUTF(path.substring(prefix))
                previous = path
            }
        }

        fun read(input: DataInputStream, previous: String): String {
            val prefix = input.readUnsignedShort()
            require(prefix <= previous.length && (prefix == 0 || previous[prefix - 1] == '/'))
            val suffix = input.readUTF()
            require(suffix.isNotEmpty() && prefix + suffix.length <= 65535)
            return if (prefix == 0) suffix else previous.substring(0, prefix) + suffix
        }
    }
}
