package com.tsuo1951.gticore.mixin;

import com.tsuo1951.gtilib.resource.ResourceCatalog;
import com.tsuo1951.gtilib.resource.StartupContent;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

@Mixin(FilePackResources.class)
abstract class FilePackResourcesMixin {

    @Unique
    private ResourceCatalog gti$catalog;

    @Shadow
    private ZipFile getOrCreateZipFile() {
        throw new AssertionError();
    }

    @Inject(method = "listResources", at = @At("HEAD"), cancellable = true)
    private void gti$listResources(PackType type, String namespace, String directory,
                                   PackResources.ResourceOutput output, CallbackInfo ci) {
        // Vanilla appends a slash unconditionally, unlike the catalog.
        if (directory.isEmpty() || directory.endsWith("/")) return;

        ResourceCatalog.Root root;
        if (type == PackType.CLIENT_RESOURCES) {
            root = ResourceCatalog.Root.ASSETS;
        } else if (type == PackType.SERVER_DATA) {
            root = ResourceCatalog.Root.DATA;
        } else {
            return;
        }

        ZipFile archive;
        ResourceCatalog catalog;
        synchronized (this) {
            archive = getOrCreateZipFile();
            if (archive == null) return;
            if (gti$catalog == null) {
                gti$catalog = ResourceCatalog.loadZip(archive);
            }
            catalog = gti$catalog;
        }

        String prefix = type.getDirectory() + "/" + namespace + "/";
        catalog.forEachUnder(root, namespace, directory, path -> {
            ResourceLocation id = ResourceLocation.tryBuild(namespace, path);
            if (id == null) return;
            ZipEntry entry = archive.getEntry(prefix + path);
            if (entry != null) {
                var supplier = IoSupplier.create(archive, entry);
                if (type == PackType.CLIENT_RESOURCES && entry.getSize() > 0 && entry.getSize() <= 32768) {
                    supplier = StartupContent.wrap(catalog.getContentKey(), namespace, path, supplier);
                }
                output.accept(id, supplier);
            }
        });
        ci.cancel();
    }

    @Inject(method = "close", at = @At("RETURN"), remap = false)
    private void gti$clearCatalog(CallbackInfo ci) {
        synchronized (this) {
            gti$catalog = null;
        }
    }
}
