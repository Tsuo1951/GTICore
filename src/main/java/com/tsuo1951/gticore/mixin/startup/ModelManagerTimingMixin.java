package com.tsuo1951.gticore.mixin.startup;

import com.tsuo1951.gtilib.startup.StartupProfiler;

import net.minecraft.client.resources.model.ModelManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Mixin(ModelManager.class)
abstract class ModelManagerTimingMixin {

    @Inject(method = "reload", at = @At("HEAD"), require = 0)
    private void gti$beforeReload(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        StartupProfiler.MODEL_RELOAD.begin();
    }

    @Inject(method = "reload", at = @At("RETURN"), require = 0)
    private void gti$afterReload(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        StartupProfiler.MODEL_RELOAD.watch(cir.getReturnValue());
    }

    @Inject(method = "loadBlockModels", at = @At("HEAD"), require = 0)
    private static void gti$beforeLoadBlockModels(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        StartupProfiler.MODEL_JSON.begin();
    }

    @Inject(method = "loadBlockModels", at = @At("RETURN"), require = 0)
    private static void gti$afterLoadBlockModels(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        StartupProfiler.MODEL_JSON.watch(cir.getReturnValue());
    }

    @Inject(method = "loadBlockStates", at = @At("HEAD"), require = 0)
    private static void gti$beforeLoadBlockStates(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        StartupProfiler.BLOCKSTATE_JSON.begin();
    }

    @Inject(method = "loadBlockStates", at = @At("RETURN"), require = 0)
    private static void gti$afterLoadBlockStates(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        StartupProfiler.BLOCKSTATE_JSON.watch(cir.getReturnValue());
    }
}
