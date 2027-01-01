package com.tsuo1951.gtilib.render.optimization

import org.lwjgl.system.MemoryUtil

/** Compact the live prefix of Embeddium's shared-index batch before its capacity check. */
object TerrainRuns {
    private const val LIMIT = 98304 // At most 16K quads in a merged draw.

    @JvmStatic
    fun compact(bases: Long, counts: Long, offsets: Long, size: Int): Int {
        // All three arrays belong to the current render call. Never retain their addresses.
        var written = 0
        var start = 0
        var length = 0
        for (i in 0 until size) {
            val at = i.toLong() * 4
            val base = MemoryUtil.memGetInt(bases + at)
            val count = MemoryUtil.memGetInt(counts + at)
            val pointer = MemoryUtil.memGetLong(offsets + i.toLong() * 8)
            // Only join whole quads starting at index zero. Preserve gaps from face culling.
            if (length > 0 && pointer == 0L && count in 6..(LIMIT - length) &&
                count % 6 == 0 && start.toLong() + length / 6 * 4 == base.toLong()
            ) {
                length += count
                MemoryUtil.memPutInt(counts + (written - 1).toLong() * 4, length)
                continue
            }
            if (written != i) {
                val dest = written.toLong() * 4
                MemoryUtil.memPutInt(bases + dest, base)
                MemoryUtil.memPutInt(counts + dest, count)
                MemoryUtil.memPutLong(offsets + written.toLong() * 8, pointer)
            }
            start = base
            length = if (pointer == 0L && base >= 0 && count in 6..LIMIT && count % 6 == 0) count else 0
            written++
        }
        return written
    }
}
