package com.tsuo1951.gtilib.mixins.gtceu;

import com.tsuo1951.gtilib.render.optimization.FaceCulling;
import com.tsuo1951.gtilib.render.optimization.RenderOptions;

import com.gregtechceu.gtceu.client.renderer.MultiblockInWorldPreviewRenderer;

import com.lowdragmc.lowdraglib.utils.TrackedDummyWorld;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.ref.WeakReference;
import java.util.Collection;
import java.util.Set;

@Mixin(value = MultiblockInWorldPreviewRenderer.class, remap = false)
abstract class PreviewFaceCullingMixin {

    @Shadow private static TrackedDummyWorld LEVEL;
    @Shadow private static Set<BlockPos> BLOCK_ENTITIES;
    @Unique private static AABB gti$bounds;
    @Unique private static WeakReference<TrackedDummyWorld> gti$preview;

    @Inject(method = "prepareBuffers", at = @At("HEAD"), require = 0)
    private static void gti$measure(TrackedDummyWorld level, Collection<BlockPos> blocks, int duration, CallbackInfo ci) {
        gti$bounds = RenderOptions.preview ? FaceCulling.bounds(blocks) : null;
        gti$preview = gti$bounds == null ? null : new WeakReference<>(level);
    }

    @Inject(method = "renderInWorldPreview", at = @At("HEAD"), cancellable = true, require = 0)
    private static void gti$skipOutsideView(PoseStack poses, Camera camera, float partialTicks, CallbackInfo ci) {
        // Block entity renderers can extend arbitrarily far beyond their blocks.
        if (gti$bounds == null || LEVEL == null || gti$preview == null || gti$preview.get() != LEVEL ||
                BLOCK_ENTITIES == null || !BLOCK_ENTITIES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (camera == mc.gameRenderer.getMainCamera() &&
                FaceCulling.outside(gti$bounds, mc.levelRenderer.getFrustum())) ci.cancel();
    }

    @Inject(method = "cleanPreview", at = @At("HEAD"), require = 0)
    private static void gti$forget(CallbackInfo ci) {
        gti$bounds = null;
        gti$preview = null;
    }
}
