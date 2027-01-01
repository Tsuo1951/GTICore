package com.tsuo1951.gtilib.render.optimization

import java.util.Locale

/** One render-thread window. Excludes menus and discards partial windows after each switch. */
object ChunkComparison {
    @JvmField var active = RenderOptions.chunkBatch
    @JvmField var visible = false
    @JvmField var label = ""
    private var before = 0L
    private var after = 0L
    private var frames = 0
    private var start = 0L

    @JvmStatic
    fun record(input: Int, output: Int) {
        if (start == 0L) return
        before += input
        after += output
    }

    @JvmStatic
    fun toggle() {
        if (visible && active) {
            active = false
        } else {
            visible = !visible
            active = RenderOptions.chunkBatch
        }
        reset()
    }

    @JvmStatic
    fun reset() {
        start = 0L
        before = 0
        after = 0
        frames = 0
        label = ""
    }

    @JvmStatic
    fun frame() {
        val now = System.nanoTime()
        val mode = if (active) "ON" else "OFF"
        if (start == 0L) {
            label = when {
                !RenderOptions.chunkBatch -> "GTI | chunkBatch disabled"
                else -> "GTI $mode | 5 s..."
            }
            start = now
            return
        }
        if (!RenderOptions.chunkBatch) return
        frames++
        val elapsed = now - start
        if (elapsed < 5_000_000_000L) return
        label = if (before == 0L) "GTI $mode | 0 cmd (Embeddium 0.3.31 / 64-bit)" else String.format(
            Locale.ROOT, "GTI %s | %.1f FPS | %.2f ms | %d -> %d cmd/frame",
            mode, frames * 1e9 / elapsed, elapsed / 1e6 / frames, before / frames, after / frames,
        )
        start = now
        frames = 0
        before = 0
        after = 0
    }
}
