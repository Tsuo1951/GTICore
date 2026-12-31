package com.tsuo1951.gtilib.render.optimization

import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.VertexBuffer
import net.minecraft.client.renderer.RenderType
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.resources.ResourceLocation

/** All entries are owned by the render thread. Never adopt the preview renderer's own VBOs. */
object StructureMeshCache {
    private const val MAX_ENTRIES = 16
    const val MAX_VOLUME = 4096

    data class Key(
        val structure: ResourceLocation,
        val front: Direction,
        val upwards: Direction,
        val flipped: Boolean,
        val variant: Int,
    )

    /** Ownership of the supplied buffers is exclusive and transfers on insertion. */
    class Mesh(buffers: Map<RenderType, VertexBuffer>) : AutoCloseable {
        val buffers = buffers.toMap()
        private var closed = false

        override fun close() {
            RenderSystem.assertOnRenderThread()
            if (closed) return
            closed = true
            buffers.values.distinct().forEach(VertexBuffer::close)
        }
    }

    private val entries = LinkedHashMap<Key, Mesh>(MAX_ENTRIES, 0.75f, true)

    fun get(key: Key): Mesh? {
        RenderSystem.assertOnRenderThread()
        return entries[key]
    }

    fun put(key: Key, mesh: Mesh) {
        RenderSystem.assertOnRenderThread()
        if (entries[key] === mesh) return
        require(!entries.containsValue(mesh)) { "A mesh can belong to only one cache key" }
        entries.put(key, mesh)?.close()
        if (entries.size > MAX_ENTRIES) {
            val iterator = entries.values.iterator()
            val oldest = iterator.next()
            iterator.remove()
            oldest.close()
        }
    }

    // CPU geometry stays independent of shaders, light, tint, pose and texture atlases.
    private val rings = arrayOfNulls<FloatArray>(3)
    private val volumes = LinkedHashMap<Int, Volume>(MAX_ENTRIES, 0.75f, true)

    internal fun ring(axis: Direction.Axis): FloatArray {
        val index = axis.ordinal
        return rings[index] ?: FusionRing.build(axis).also { rings[index] = it }
    }

    internal class Volume(offsets: Set<BlockPos>) {
        val positions = offsets.map { it.immutable() }.toTypedArray()
        val faces = ByteArray(positions.size) { FaceCulling.mask(positions[it], offsets).toByte() }

        // Ordered comparison also preserves the original translucent draw order.
        fun matches(offsets: Set<BlockPos>): Boolean {
            if (positions.size != offsets.size) return false
            var index = 0
            for (pos in offsets) {
                if (positions[index++] != pos) return false
            }
            return true
        }
    }

    internal fun volume(offsets: Set<BlockPos>): Volume {
        // A hash is only a lookup hint. Detect collisions and in-place edits before reuse.
        var fingerprint = 1
        for (pos in offsets) fingerprint = 31 * fingerprint + pos.hashCode()
        val cached = volumes[fingerprint]
        if (cached != null && cached.matches(offsets)) {
            if (RenderOptions.stats) RenderStats.volumeHits++
            return cached
        }
        val created = Volume(offsets)
        volumes[fingerprint] = created
        if (volumes.size > MAX_ENTRIES) volumes.remove(volumes.keys.first())
        if (RenderOptions.stats) RenderStats.volumeMisses++
        return created
    }

    @JvmStatic
    fun clear() {
        RenderSystem.assertOnRenderThread()
        entries.values.forEach(Mesh::close)
        entries.clear()
        rings.fill(null)
        volumes.clear()
    }
}
