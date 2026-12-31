package com.tsuo1951.gtilib.render.optimization

import com.gregtechceu.gtceu.client.renderer.block.FluidBlockRenderer
import com.gregtechceu.gtceu.client.util.RenderUtil
import com.gregtechceu.gtceu.client.util.RenderUtil.FluidTextureType
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.material.Fluid
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions
import org.joml.Matrix4f
import org.joml.Vector3f

/** One small vertex table per fluid renderer. Keep the mutable pose and lighting local to each call. */
class FluidGeometry(private val renderer: FluidBlockRenderer) {
    private val vertices = arrayOfNulls<Array<Vector3f>>(6)
    private var x = 0f
    private var y = 0f
    private var z = 0f
    private var inset = 0f

    private fun refresh() {
        val p = renderer.properties
        if (p.offsetX == x && p.offsetY == y && p.offsetZ == z && p.offsetFace == inset) return
        x = p.offsetX
        y = p.offsetY
        z = p.offsetZ
        inset = p.offsetFace
        vertices.fill(null)
    }

    private fun quad(face: Direction): Array<Vector3f> {
        val slot = face.ordinal
        return vertices[slot] ?: renderer.transformVertices(RenderUtil.getVertices(face), face)
            .also { vertices[slot] = it }
    }

    fun volume(
        offsets: Set<BlockPos>,
        pose: Matrix4f,
        out: VertexConsumer,
        fluid: Fluid,
        texture: FluidTextureType,
        overlay: Int,
        light: Int,
    ) {
        refresh()
        val mesh = StructureMeshCache.volume(offsets)
        val info = IClientFluidTypeExtensions.of(fluid)
        val sprite = FluidSprites.resolve(info, texture)
        val tint = info.tintColor
        val directions = FaceCulling.directions
        for (index in mesh.positions.indices) {
            var mask = mesh.faces[index].toInt()
            if (mask == 0) continue
            val pos = mesh.positions[index]
            val dx = pos.x.toFloat()
            val dy = pos.y.toFloat()
            val dz = pos.z.toFloat()
            pose.translate(dx, dy, dz)
            while (mask != 0) {
                val side = directions[mask.countTrailingZeroBits()]
                mask = mask and (mask - 1)
                // GTCEu's horizontal fluid vertex templates face inward.
                val face = if (side.axis == Direction.Axis.Y) side else side.opposite
                renderer.drawFace(
                    pose, out, quad(face), RenderUtil.getNormal(face),
                    sprite.u0, sprite.u1, sprite.v0, sprite.v1,
                    tint ushr 16 and 255, tint ushr 8 and 255, tint and 255, tint ushr 24,
                    overlay, light,
                )
            }
            pose.translate(-dx, -dy, -dz)
        }
    }

    fun plane(
        face: Direction,
        offsets: Collection<BlockPos>,
        pose: Matrix4f,
        out: VertexConsumer,
        fluid: Fluid,
        texture: FluidTextureType,
        overlay: Int,
        origin: BlockPos?,
        constantLight: Int,
    ) {
        refresh()
        val corners = quad(face)
        val normal = RenderUtil.getNormal(face)
        val info = IClientFluidTypeExtensions.of(fluid)
        val sprite = FluidSprites.resolve(info, texture)
        val tint = info.tintColor
        val sampleLight = origin != null && !renderer.properties.isOverwriteLight
        var previous = BlockPos.ZERO
        var light = constantLight
        var sample: BlockPos? = null
        for (pos in offsets) {
            val dx = pos.x - previous.x
            val dy = pos.y - previous.y
            val dz = pos.z - previous.z
            previous = pos
            pose.translate(dx.toFloat(), dy.toFloat(), dz.toFloat())
            // Match 7.5.3's origin + step convention. Never reuse light across frames.
            if (sampleLight && origin != null) {
                val last = sample
                if (last == null || last.x != origin.x + dx || last.y != origin.y + dy || last.z != origin.z + dz) {
                    val next = origin.offset(dx, dy, dz)
                    light = RenderUtil.getFluidLight(fluid, next)
                    sample = next
                }
            }
            renderer.drawFace(
                pose, out, corners, normal,
                sprite.u0, sprite.u1, sprite.v0, sprite.v1,
                tint ushr 16 and 255, tint ushr 8 and 255, tint and 255, tint ushr 24,
                overlay, light,
            )
        }
        if (RenderOptions.stats) RenderStats.planes++
    }
}
