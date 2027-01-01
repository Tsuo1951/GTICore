package com.tsuo1951.gtilib.render.optimization

import com.lowdragmc.lowdraglib.client.model.custommodel.Connections
import com.lowdragmc.lowdraglib.client.model.custommodel.CustomBakedModel
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.block.model.BakedQuad
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.BlockAndTintGetter
import net.minecraft.world.level.block.state.BlockState
import java.util.Collections
import java.util.concurrent.atomic.AtomicReferenceArray

/** Each worker sees a complete snapshot. Losing a publication race only costs a future miss. */
class SurfaceSlots {
    private class Face(
        val state: BlockState,
        val layer: RenderType?,
        val source: List<BakedQuad>,
        val connected: Boolean,
        val neighborhood: Connections,
        val output: List<BakedQuad>,
    )

    private val entries = AtomicReferenceArray<Face?>(7)

    fun bake(
        source: List<BakedQuad>,
        world: BlockAndTintGetter,
        pos: BlockPos,
        state: BlockState,
        side: Direction?,
        layer: RenderType?,
    ): List<BakedQuad> {
        if (source.isEmpty()) return emptyList()
        val index = side?.ordinal ?: 6
        val previous = entries.get(index)?.takeIf {
            it.state === state && it.layer === layer && it.source === source
        }
        if (previous != null && !previous.connected) return previous.output
        val connected = previous?.connected ?:
            (side != null && (!RenderOptions.connections || TileNeighborhood.needsNeighbors(source)))
        val links = TileNeighborhood.resolve(world, pos, state, side, connected)
        if (previous != null && previous.neighborhood == links) return previous.output

        val baked = CustomBakedModel.buildCustomQuads(links, source, 0f)
        val output = Collections.unmodifiableList(ArrayList(baked))
        entries.set(index, Face(state, layer, source, connected, links, output))
        return output
    }
}
