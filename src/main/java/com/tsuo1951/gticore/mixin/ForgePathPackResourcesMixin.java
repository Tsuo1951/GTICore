package com.tsuo1951.gticore.mixin;

import com.tsuo1951.gtilib.resource.PathResourceIndex;
import com.tsuo1951.gtilib.resource.ResourceCatalog;
import com.tsuo1951.gtilib.resource.StartupContent;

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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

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
                gti$index = new PathResourceIndex(getSource());
            }
        }
        return gti$index;
    }

    @Inject(method = "getNamespaces", at = @At("RETURN"))
    private void gti$rememberNamespaces(PackType type, CallbackInfoReturnable<Set<String>> cir) {
        PathResourceIndex index = gti$getIndex();
        if (index == null || cir.getReturnValue() == null) return;
        if (type == PackType.CLIENT_RESOURCES || type == PackType.SERVER_DATA) {
            index.rememberNamespaces(type == PackType.CLIENT_RESOURCES ? ResourceCatalog.Root.ASSETS : ResourceCatalog.Root.DATA,
                    cir.getReturnValue());
        }
    }

    @Inject(method = "listResources", at = @At("HEAD"), cancellable = true)
    private void gti$listResources(PackType type, String namespace, String directory,
                                   PackResources.ResourceOutput output, CallbackInfo ci) {
        if (type != PackType.CLIENT_RESOURCES && type != PackType.SERVER_DATA) return;
        PathResourceIndex index = gti$getIndex();
        if (index == null) return;

        ResourceCatalog.Root root = type == PackType.CLIENT_RESOURCES ? ResourceCatalog.Root.ASSETS : ResourceCatalog.Root.DATA;
        if (index.list(root, namespace, directory, () -> resolve(type.getDirectory()).toAbsolutePath(), (path, file) -> {
            ResourceLocation id = ResourceLocation.tryBuild(namespace, path);
            if (id == null) return;
            var supplier = IoSupplier.create(file);
            if (type == PackType.CLIENT_RESOURCES && StartupContent.accepts(path)) {
                supplier = StartupContent.wrap(index.contentKey(root), namespace, path, supplier);
            }
            output.accept(id, supplier);
        })) {
            ci.cancel();
        }
    }

    @Inject(method = "close", at = @At("RETURN"), remap = false)
    private synchronized void gti$clearIndex(CallbackInfo ci) {
        if (gti$index != null) gti$index.clear();
    }
}
