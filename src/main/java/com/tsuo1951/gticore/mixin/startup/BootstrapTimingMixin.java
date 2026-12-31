package com.tsuo1951.gticore.mixin.startup;

import com.tsuo1951.gtilib.startup.StartupProfiler;

import net.minecraft.server.Bootstrap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Bootstrap.class)
abstract class BootstrapTimingMixin {

    @Inject(method = "bootStrap", at = @At("HEAD"), require = 0)
    private static void gti$beforeBootStrap(CallbackInfo ci) {
        StartupProfiler.BOOTSTRAP.begin();
    }

    @Inject(method = "bootStrap", at = @At("RETURN"), require = 0)
    private static void gti$afterBootStrap(CallbackInfo ci) {
        StartupProfiler.BOOTSTRAP.end();
    }
}
