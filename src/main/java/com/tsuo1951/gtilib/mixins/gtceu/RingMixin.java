package com.tsuo1951.gtilib.mixins.gtceu;

import com.tsuo1951.gtilib.render.optimization.FusionRing;
import com.tsuo1951.gtilib.render.optimization.RenderOptions;

import com.gregtechceu.gtceu.client.util.RenderBufferHelper;

import net.minecraft.core.Direction;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderBufferHelper.class, remap = false)
abstract class RingMixin {

    @Inject(method = "renderRing", at = @At("HEAD"), cancellable = true, require = 0)
    private static void gti$ring(PoseStack poses, VertexConsumer buffer, float x, float y, float z,
                                 float radius, float tube, int sides, int segments, float r, float g, float b,
                                 float a, Direction.Axis axis, CallbackInfo ci) {
        if (!RenderOptions.rings || radius != 6f || tube != 0.2f || sides != 10 || segments != 20 ||
                !RenderSystem.isOnRenderThread()) return;
        FusionRing.draw(poses, buffer, axis, x, y, z, r, g, b, a);
        ci.cancel();
    }
}
