package com.tsuo1951.gtilib.render.optimization

import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.VertexBuffer
import net.minecraft.client.renderer.RenderType
import net.minecraft.core.Direction
import net.minecraft.resources.ResourceLocation

object StructureMeshCache {
    private const val MAX_ENTRIES = 16

    data class Key(
        val structure: ResourceLocation,
        val front: Direction,
        val upwards: Direction,
        val flipped: Boolean,
        val variant: Int,
    )

    class Mesh(val buffers: Map<RenderType, VertexBuffer>) : AutoCloseable {
        override fun close() = buffers.values.forEach(VertexBuffer::close)
    }

    private val entries = LinkedHashMap<Key, Mesh>(MAX_ENTRIES, 0.75f, true)

    fun get(key: Key): Mesh? {
        RenderSystem.assertOnRenderThread()
        return entries[key]
    }

    fun put(key: Key, mesh: Mesh) {
        RenderSystem.assertOnRenderThread()
        entries.put(key, mesh)?.takeIf { it !== mesh }?.close()
        if (entries.size > MAX_ENTRIES) {
            val iterator = entries.values.iterator()
            iterator.next().close()
            iterator.remove()
        }
    }

    fun clear() {
        RenderSystem.assertOnRenderThread()
        entries.values.forEach(Mesh::close)
        entries.clear()
    }
}
