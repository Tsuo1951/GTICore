package com.tsuo1951.gtilib.render.optimization

import com.lowdragmc.lowdraglib.client.model.custommodel.Connections
import com.lowdragmc.lowdraglib.client.model.custommodel.LDLMetadataSection
import net.minecraft.client.renderer.block.model.BakedQuad
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.BlockAndTintGetter
import net.minecraft.world.level.block.state.BlockState

object TileNeighborhood {
    fun needsNeighbors(base: List<BakedQuad>): Boolean =
        base.any { LDLMetadataSection.getMetadata(it.sprite).connection != null }

    // Only the absence of CTM is reusable. Neighbors of connected faces can change at any time.
    fun resolve(
        world: BlockAndTintGetter,
        pos: BlockPos,
        state: BlockState,
        side: Direction?,
        connected: Boolean,
    ): Connections = Connections.checkConnections(world, pos, state, if (connected) side else null)
}
