package com.tsuo1951.gticore.mixin.startup;

import com.tsuo1951.gtilib.startup.StartupProfiler;

import net.minecraftforge.registries.GameData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameData.class, remap = false)
abstract class RegistryTimingMixin {

    @Inject(method = "postRegisterEvents", at = @At("HEAD"), require = 0)
    private static void gti$beforePostRegisterEvents(CallbackInfo ci) {
        StartupProfiler.REGISTER_EVENTS.begin();
    }

    @Inject(method = "postRegisterEvents", at = @At("RETURN"), require = 0)
    private static void gti$afterPostRegisterEvents(CallbackInfo ci) {
        StartupProfiler.REGISTER_EVENTS.end();
    }

    @Inject(method = "freezeData", at = @At("HEAD"), require = 0)
    private static void gti$beforeFreezeData(CallbackInfo ci) {
        StartupProfiler.FREEZE_REGISTRIES.begin();
    }

    @Inject(method = "freezeData", at = @At("RETURN"), require = 0)
    private static void gti$afterFreezeData(CallbackInfo ci) {
        StartupProfiler.FREEZE_REGISTRIES.end();
    }
}
