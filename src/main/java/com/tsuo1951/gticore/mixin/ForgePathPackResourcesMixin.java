package com.tsuo1951.gticore.mixin;

import com.tsuo1951.gtilib.resource.PathResourceIndex;
import com.tsuo1951.gtilib.resource.ResourceCatalog;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraftforge.resource.PathPackResources;
import net.minecraftforge.resource.ResourcePackLoader;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Files;
import java.nio.file.Path;

@Mixin(PathPackResources.class)
abstract class ForgePathPackResourcesMixin {

    @Unique
    private PathResourceIndex gti$index;
    @Unique
    private boolean gti$checked;

    @Shadow(remap = false)
    public abstract Path getSource();

    @Shadow(remap = false)
    protected abstract Path resolve(String... paths);

    @Unique
    private synchronized PathResourceIndex gti$getIndex() {
        if (!gti$checked) {
            gti$checked = true;
            // Only Forge's standard mod pack factory, backed by an archive.
            if (getClass().getEnclosingClass() == ResourcePackLoader.class && Files.isRegularFile(getSource())) {
                gti$index = new PathResourceIndex();
            }
        }
        return gti$index;
    }

    @Inject(method = "listResources", at = @At("HEAD"), cancellable = true)
    private void gti$listResources(PackType type, String namespace, String directory,
                                   PackResources.ResourceOutput output, CallbackInfo ci) {
        PathResourceIndex index = gti$getIndex();
        if (index == null) return;

        ResourceCatalog.Root root = type == PackType.CLIENT_RESOURCES ? ResourceCatalog.Root.ASSETS : ResourceCatalog.Root.DATA;
        if (index.list(root, namespace, directory, () -> resolve(type.getDirectory()).toAbsolutePath(), (path, file) -> {
            ResourceLocation id = ResourceLocation.tryBuild(namespace, path);
            if (id != null) output.accept(id, IoSupplier.create(file));
        })) {
            ci.cancel();
        }
    }

    @Inject(method = "close", at = @At("RETURN"), remap = false)
    private synchronized void gti$clearIndex(CallbackInfo ci) {
        if (gti$index != null) gti$index.clear();
    }
}
