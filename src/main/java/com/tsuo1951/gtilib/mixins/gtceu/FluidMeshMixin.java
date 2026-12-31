package com.tsuo1951.gtilib.mixins.gtceu;

import com.tsuo1951.gtilib.render.optimization.FaceCulling;
import com.tsuo1951.gtilib.render.optimization.FluidGeometry;
import com.tsuo1951.gtilib.render.optimization.RenderOptions;
import com.tsuo1951.gtilib.render.optimization.StructureMeshCache;

import com.gregtechceu.gtceu.client.renderer.block.FluidBlockRenderer;
import com.gregtechceu.gtceu.client.util.RenderUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.Set;

@Mixin(value = FluidBlockRenderer.class, remap = false)
abstract class FluidMeshMixin {

    @Unique private FluidGeometry gti$geometry;

    @Unique
    private FluidGeometry gti$geometry() {
        if (gti$geometry == null) gti$geometry = new FluidGeometry((FluidBlockRenderer) (Object) this);
        return gti$geometry;
    }

    @Unique
    private boolean gti$useGeometry() {
        return RenderOptions.fluids && RenderSystem.isOnRenderThread() &&
                ((Object) this).getClass() == FluidBlockRenderer.class;
    }

    @Inject(method = "drawBlocks", at = @At("HEAD"), cancellable = true, require = 0)
    private void gti$volume(Set<BlockPos> offsets, Matrix4f pose, VertexConsumer out, Fluid fluid,
                            RenderUtil.FluidTextureType texture, int overlay, int light, CallbackInfo ci) {
        if (!gti$useGeometry() || !FaceCulling.enabled || offsets.isEmpty() ||
                offsets.size() > StructureMeshCache.MAX_VOLUME) return;
        gti$geometry().volume(offsets, pose, out, fluid, texture, overlay, light);
        ci.cancel();
    }

    @Inject(method = "drawPlane(Lnet/minecraft/core/Direction;Ljava/util/Collection;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/level/material/Fluid;Lcom/gregtechceu/gtceu/client/util/RenderUtil$FluidTextureType;ILnet/minecraft/core/BlockPos;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void gti$litPlane(Direction face, Collection<BlockPos> offsets, Matrix4f pose, VertexConsumer out,
                              Fluid fluid, RenderUtil.FluidTextureType texture, int overlay, BlockPos origin,
                              CallbackInfo ci) {
        if (!gti$useGeometry() || origin == null || offsets.isEmpty()) return;
        gti$geometry().plane(face, offsets, pose, out, fluid, texture, overlay, origin, 0);
        ci.cancel();
    }

    @Inject(method = "drawPlane(Lnet/minecraft/core/Direction;Ljava/util/Collection;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/level/material/Fluid;Lcom/gregtechceu/gtceu/client/util/RenderUtil$FluidTextureType;II)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void gti$constantPlane(Direction face, Collection<BlockPos> offsets, Matrix4f pose, VertexConsumer out,
                                   Fluid fluid, RenderUtil.FluidTextureType texture, int overlay, int light,
                                   CallbackInfo ci) {
        if (!gti$useGeometry() || offsets.isEmpty()) return;
        gti$geometry().plane(face, offsets, pose, out, fluid, texture, overlay, null, light);
        ci.cancel();
    }
}
