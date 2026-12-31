package com.tsuo1951.gticore.mixin;

import com.tsuo1951.gtilib.resource.StartupProfile.Stage;

import net.minecraft.client.resources.model.ModelManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Mixin(ModelManager.class)
abstract class ModelManagerTimingMixin {

    @Inject(method = "reload", at = @At("HEAD"), require = 0)
    private void gti$beginReload(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        Stage.RELOAD.begin();
    }

    @Inject(method = "reload", at = @At("RETURN"), require = 0)
    private void gti$observeReload(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        Stage.RELOAD.observe(cir.getReturnValue());
    }

    @Inject(method = "loadBlockModels", at = @At("HEAD"), require = 0)
    private static void gti$beginModels(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        Stage.MODELS.begin();
    }

    @Inject(method = "loadBlockModels", at = @At("RETURN"), require = 0)
    private static void gti$observeModels(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        Stage.MODELS.observe(cir.getReturnValue());
    }

    @Inject(method = "loadBlockStates", at = @At("HEAD"), require = 0)
    private static void gti$beginStates(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        Stage.BLOCKSTATES.begin();
    }

    @Inject(method = "loadBlockStates", at = @At("RETURN"), require = 0)
    private static void gti$observeStates(CallbackInfoReturnable<CompletableFuture<?>> cir) {
        Stage.BLOCKSTATES.observe(cir.getReturnValue());
    }
}
