package com.tsuo1951.gtilib.mixins.gtceu;

import com.tsuo1951.gtilib.render.optimization.GTItemRenderCache;
import com.tsuo1951.gtilib.render.optimization.RenderOptions;

import com.gregtechceu.gtceu.client.model.machine.MachineModel;
import com.gregtechceu.gtceu.client.model.machine.MachineRenderState;
import com.gregtechceu.gtceu.client.model.machine.multipart.MultiPartBakedModel;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Transformation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;

@Mixin(value = MachineModel.class, remap = false)
abstract class MachineItemMixin {

    @Shadow @Final private Transformation rootTransform;
    @Shadow @Final private MultiPartBakedModel multiPart;
    @Shadow @Final private Map<MachineRenderState, BakedModel> modelsByState;
    @Unique private GTItemRenderCache gti$itemCache;

    @Inject(method = "getQuads(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/util/RandomSource;Lnet/minecraftforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void gti$itemQuads(BlockState state, Direction side, RandomSource random, ModelData data,
                               RenderType layer, CallbackInfoReturnable<List<BakedQuad>> cir) {
        if (state != null || layer != null || data != ModelData.EMPTY || !RenderOptions.items ||
                !RenderSystem.isOnRenderThread()) return;
        MachineModel model = (MachineModel) (Object) this;
        if (gti$itemCache == null) {
            gti$itemCache = rootTransform.isIdentity() ?
                    GTItemRenderCache.create(model, modelsByState, multiPart) : GTItemRenderCache.unsupported;
        }
        if (gti$itemCache == GTItemRenderCache.unsupported) return;
        List<BakedQuad> quads = gti$itemCache.quads(model, side, random);
        if (quads != null) cir.setReturnValue(quads);
    }
}
