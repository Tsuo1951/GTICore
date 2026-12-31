package com.tsuo1951.gtilib.render.optimization

import com.gregtechceu.gtceu.client.util.RenderUtil.FluidTextureType
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions

/** Optional one-entry memoization, limited to adjacent lookups in the same frame. */
object FluidSprites {
    private var active = false
    private var owner: IClientFluidTypeExtensions? = null
    private var kind: FluidTextureType? = null
    private var last: TextureAtlasSprite? = null

    fun resolve(info: IClientFluidTypeExtensions, texture: FluidTextureType): TextureAtlasSprite {
        if (!active) return texture.map(info)
        val sprite = last
        if (owner === info && kind === texture && sprite != null) {
            if (RenderOptions.stats) RenderStats.spriteHits++
            return sprite
        }
        val resolved = texture.map(info)
        owner = info
        kind = texture
        last = resolved
        return resolved
    }

    @JvmStatic
    fun reset(inFrame: Boolean) {
        active = inFrame && RenderOptions.sprites
        owner = null
        kind = null
        last = null
    }
}
