package com.tsuo1951.gticore.mixin.startup;

import com.tsuo1951.gtilib.startup.StartupProfiler;

import net.minecraft.client.resources.model.ModelBakery;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBakery.class)
abstract class ModelBakeryTimingMixin {

    @Inject(method = "bakeModels", at = @At("HEAD"), require = 0)
    private void gti$beforeBakeModels(CallbackInfo ci) {
        StartupProfiler.MODEL_BAKE.begin();
    }

    @Inject(method = "bakeModels", at = @At("RETURN"), require = 0)
    private void gti$afterBakeModels(CallbackInfo ci) {
        StartupProfiler.MODEL_BAKE.end();
    }
}
