package com.tsuo1951.gtilib.render.optimization

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.core.Direction
import net.minecraft.util.Mth

/** Local-space triangle strip for GTCEu's standard fusion reactor. */
object FusionRing {
    private const val SEGMENTS = 20
    private const val SIDES = 10

    internal fun build(axis: Direction.Axis): FloatArray {
        val strip = FloatArray(SEGMENTS * (SIDES + 1) * 6)
        val angles = FloatArray(SEGMENTS + 1)
        val step = (2 * Math.PI / SEGMENTS).toFloat()
        for (i in 1..SEGMENTS) angles[i] = angles[i - 1] + step
        val slice = (2 * Math.PI / SIDES).toFloat()
        var cursor = 0
        for (segment in 0 until SEGMENTS) {
            var angle = 0f
            repeat(SIDES + 1) {
                angle += slice
                val height = 0.2f * Mth.sin(angle)
                val radius = 6f + 0.2f * Mth.cos(angle)
                for (edge in segment..segment + 1) {
                    val u = radius * Mth.sin(angles[edge])
                    val v = radius * Mth.cos(angles[edge])
                    strip[cursor++] = when (axis) {
                        Direction.Axis.X -> height
                        Direction.Axis.Y -> u
                        Direction.Axis.Z -> v
                    }
                    strip[cursor++] = if (axis == Direction.Axis.Y) height else u
                    strip[cursor++] = if (axis == Direction.Axis.Z) height else v
                }
            }
        }
        return strip
    }

    @JvmStatic
    fun draw(
        poses: PoseStack,
        out: VertexConsumer,
        axis: Direction.Axis,
        x: Float,
        y: Float,
        z: Float,
        red: Float,
        green: Float,
        blue: Float,
        alpha: Float,
    ) {
        val points = StructureMeshCache.ring(axis)
        val matrix = poses.last().pose()
        var i = 0
        while (i < points.size) {
            out.vertex(matrix, x + points[i], y + points[i + 1], z + points[i + 2])
                .color(red, green, blue, alpha).endVertex()
            i += 3
        }
        if (RenderOptions.stats) RenderStats.rings++
    }
}
