package com.tsuo1951.gticore.mixin;

import com.tsuo1951.gtilib.resource.ModelJsonHint;
import com.tsuo1951.gtilib.resource.StartupProfile;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceMetadata;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.InputStream;

@Mixin(FallbackResourceManager.class)
abstract class ModelResourceHintMixin {

    @Inject(method = "createResource", at = @At("RETURN"), require = 0)
    private static void gti$markModelJson(PackResources pack, ResourceLocation id, IoSupplier<InputStream> stream,
                                          IoSupplier<ResourceMetadata> metadata, CallbackInfoReturnable<Resource> cir) {
        if (!StartupProfile.useCompactJson()) return;
        String path = id.getPath();
        if (path.endsWith(".json") && (path.startsWith("models/") || path.startsWith("blockstates/")) &&
                cir.getReturnValue() instanceof ModelJsonHint hint) {
            hint.gtilib$markModelJson();
        }
    }
}
