package com.tsuo1951.gtilib.mixins.lowdraglib;

import com.tsuo1951.gtilib.render.optimization.RenderOptions;
import com.tsuo1951.gtilib.render.optimization.TileNeighborhood;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import com.lowdragmc.lowdraglib.client.model.custommodel.CustomBakedModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = CustomBakedModel.class, remap = false)
abstract class NeighborhoodProbeMixin {

    @Inject(method = "reBakeCustomQuads", at = @At("HEAD"), cancellable = true, require = 0)
    private static void gti$skipUnusedNeighbors(List<BakedQuad> source, BlockAndTintGetter world,
                                                 BlockPos pos, BlockState state, Direction side, float offset,
                                                 CallbackInfoReturnable<List<BakedQuad>> cir) {
        if (!RenderOptions.connections) return;
        // GTCEu appends overlays and covers afterwards, even when the base is empty.
        if (source.isEmpty()) {
            cir.setReturnValue(new ArrayList<>());
        } else if (side != null && !TileNeighborhood.INSTANCE.needsNeighbors(source)) {
            cir.setReturnValue(CustomBakedModel.buildCustomQuads(
                    TileNeighborhood.INSTANCE.resolve(world, pos, state, side, false), source, offset));
        }
    }
}
