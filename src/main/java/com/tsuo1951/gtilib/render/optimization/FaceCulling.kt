package com.tsuo1951.gtilib.render.optimization

import net.minecraft.client.renderer.culling.Frustum
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.AABB

object FaceCulling {
    @JvmField
    val enabled = System.getProperty("gtilib.faceCulling", "true").toBoolean()

    internal val directions = Direction.values()

    // The GTCEu preview scales each block to 80%. Its inner faces can be seen.
    // Only reject the complete preview, with extra room for overhanging models.
    @JvmStatic
    fun bounds(blocks: Collection<BlockPos>): AABB? {
        if (!enabled || blocks.isEmpty()) return null
        var x0 = Int.MAX_VALUE
        var y0 = Int.MAX_VALUE
        var z0 = Int.MAX_VALUE
        var x1 = Int.MIN_VALUE
        var y1 = Int.MIN_VALUE
        var z1 = Int.MIN_VALUE
        for (pos in blocks) {
            x0 = minOf(x0, pos.x)
            y0 = minOf(y0, pos.y)
            z0 = minOf(z0, pos.z)
            x1 = maxOf(x1, pos.x)
            y1 = maxOf(y1, pos.y)
            z1 = maxOf(z1, pos.z)
        }
        return AABB(x0.toDouble(), y0.toDouble(), z0.toDouble(), x1 + 1.0, y1 + 1.0, z1 + 1.0).inflate(2.0)
    }

    @JvmStatic
    fun outside(box: AABB, frustum: Frustum?): Boolean {
        if (frustum == null || frustum.isVisible(box)) return false
        if (RenderOptions.stats) RenderStats.previews++
        return true
    }

    // Only continuous, homogeneous fluid volumes have coincident inner faces.
    internal fun mask(pos: BlockPos, volume: Set<BlockPos>): Int {
        var result = 0
        for (face in directions) {
            if (pos.relative(face) !in volume) result = result or (1 shl face.ordinal)
        }
        return result
    }
}
