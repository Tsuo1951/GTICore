package com.tsuo1951.gticore.mixin.startup;

import com.tsuo1951.gtilib.startup.StartupProfiler;

import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.server.packs.resources.ReloadableResourceManager;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ReloadableResourceManager.class)
abstract class ResourceReloadTimingMixin {

    @Shadow
    @Final
    private PackType type;

    @Inject(method = "createReload", at = @At("HEAD"), require = 0)
    private void gti$beforeCreateReload(CallbackInfoReturnable<ReloadInstance> cir) {
        if (type == PackType.CLIENT_RESOURCES) StartupProfiler.CLIENT_RESOURCES.begin();
    }

    @Inject(method = "createReload", at = @At("RETURN"), require = 0)
    private void gti$afterCreateReload(CallbackInfoReturnable<ReloadInstance> cir) {
        if (type == PackType.CLIENT_RESOURCES && StartupProfiler.isActive() && cir.getReturnValue() != null) {
            StartupProfiler.CLIENT_RESOURCES.watch(cir.getReturnValue().done());
        }
    }
}
