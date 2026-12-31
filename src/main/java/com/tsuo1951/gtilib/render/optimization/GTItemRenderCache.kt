package com.tsuo1951.gtilib.render.optimization

import com.gregtechceu.gtceu.client.model.machine.MachineModel
import com.gregtechceu.gtceu.client.model.machine.MachineRenderState
import com.gregtechceu.gtceu.client.model.machine.multipart.MultiPartBakedModel
import com.tsuo1951.gtilib.mixins.gtceu.MultipartAccessor
import net.minecraft.client.renderer.block.model.BakedQuad
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.client.resources.model.SimpleBakedModel
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraftforge.client.model.data.ModelData
import java.util.Collections

/**
 * Owned by a single baked model. Replacing that model on resource reload also
 * retires these seven lists. No ItemStack, level, or global model map is held.
 */
class GTItemRenderCache private constructor(
    private val state: MachineRenderState?,
    private val multipart: Boolean,
) {
    private val faces = arrayOfNulls<List<BakedQuad>>(7)

    fun quads(model: MachineModel, side: Direction?, random: RandomSource): List<BakedQuad>? {
        if (state == null || model.definition.defaultRenderState() !== state || model.dynamicRenders.isNotEmpty()) {
            return null
        }
        val slot = side?.ordinal ?: 6
        val cached = faces[slot]
        if (cached != null) {
            // GTCEu takes one seed for the complete multipart pass, even with no selected parts.
            if (multipart) random.nextLong()
            if (RenderOptions.stats) RenderStats.itemHits++
            return cached
        }

        // The normal item path has no world, block state or render layer. GTCEu
        // still owns part selection, ordering and the first random-source advance.
        val original = model.renderMachine(null, null, null, null, side, random, ModelData.EMPTY, null)
        val result = if (original.isEmpty()) emptyList() else Collections.unmodifiableList(ArrayList(original))
        faces[slot] = result
        if (RenderOptions.stats) RenderStats.itemMisses++
        return result
    }

    companion object {
        @JvmField val unsupported = GTItemRenderCache(null, false)

        @JvmStatic
        fun create(
            model: MachineModel,
            bases: Map<MachineRenderState, BakedModel>,
            parts: MultiPartBakedModel?,
        ): GTItemRenderCache {
            if (model.dynamicRenders.isNotEmpty()) return unsupported
            val state = model.definition.defaultRenderState()
            val base = bases[state]
            if (base != null && base.javaClass != SimpleBakedModel::class.java) return unsupported
            if (parts != null) {
                if (parts.javaClass != MultiPartBakedModel::class.java || parts !is MultipartAccessor) {
                    return unsupported
                }
                val entries = parts.`gti$getSelectors`()
                val selected = parts.getSelectors(state)
                var index = selected.nextSetBit(0)
                while (index >= 0) {
                    if (entries[index].right.javaClass != SimpleBakedModel::class.java) return unsupported
                    index = selected.nextSetBit(index + 1)
                }
            } else if (base == null) {
                return unsupported
            }
            return GTItemRenderCache(state, parts != null)
        }
    }
}
