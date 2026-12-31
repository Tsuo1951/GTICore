package com.tsuo1951.gticore.mixin;

import com.tsuo1951.gtilib.resource.StartupProfile.Stage;

import net.minecraft.client.resources.model.ModelBakery;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBakery.class)
abstract class ModelBakeryTimingMixin {

    @Inject(method = "bakeModels", at = @At("HEAD"), require = 0)
    private void gti$beginBake(CallbackInfo ci) {
        Stage.BAKING.begin();
    }

    @Inject(method = "bakeModels", at = @At("RETURN"), require = 0)
    private void gti$endBake(CallbackInfo ci) {
        Stage.BAKING.finish();
    }
}
