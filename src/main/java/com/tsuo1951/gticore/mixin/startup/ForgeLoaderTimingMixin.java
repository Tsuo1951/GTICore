package com.tsuo1951.gticore.mixin.startup;

import com.tsuo1951.gtilib.startup.StartupProfiler;

import net.minecraftforge.client.loading.ClientModLoader;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientModLoader.class, remap = false)
abstract class ForgeLoaderTimingMixin {

    @Inject(method = "begin", at = @At("HEAD"), require = 0)
    private static void gti$beforeBegin(CallbackInfo ci) {
        StartupProfiler.FORGE_BEGIN.begin();
    }

    @Inject(method = "begin", at = @At("RETURN"), require = 0)
    private static void gti$afterBegin(CallbackInfo ci) {
        StartupProfiler.FORGE_BEGIN.end();
    }

    @Inject(method = "startModLoading", at = @At("HEAD"), require = 0)
    private static void gti$beforeStartModLoading(CallbackInfo ci) {
        StartupProfiler.FORGE_SETUP.begin();
    }

    @Inject(method = "startModLoading", at = @At("RETURN"), require = 0)
    private static void gti$afterStartModLoading(CallbackInfo ci) {
        StartupProfiler.FORGE_SETUP.end();
    }

    @Inject(method = "finishModLoading", at = @At("HEAD"), require = 0)
    private static void gti$beforeFinishModLoading(CallbackInfo ci) {
        StartupProfiler.FORGE_FINISH.begin();
    }

    @Inject(method = "finishModLoading", at = @At("RETURN"), require = 0)
    private static void gti$afterFinishModLoading(CallbackInfo ci) {
        StartupProfiler.FORGE_FINISH.end();
    }
}
