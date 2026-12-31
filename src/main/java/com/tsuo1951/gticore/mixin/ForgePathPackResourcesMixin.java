package com.tsuo1951.gticore.mixin;

import com.tsuo1951.gtilib.resource.DirectResourceCache;
import com.tsuo1951.gtilib.resource.PathResourceIndex;
import com.tsuo1951.gtilib.resource.ResourceCatalog;
import com.tsuo1951.gtilib.resource.StartupProfile;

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

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

@Mixin(PathPackResources.class)
abstract class ForgePathPackResourcesMixin {

    @Unique
    private volatile PathResourceIndex gti$index;
    @Unique
    private volatile DirectResourceCache gti$direct;
    @Unique
    private volatile boolean gti$checked;

    @Shadow(remap = false)
    public abstract Path getSource();

    @Shadow(remap = false)
    protected abstract Path resolve(String... paths);

    @Unique
    private synchronized void gti$initIndexes() {
        if (gti$checked) return;
        try {
            if (getClass().getEnclosingClass() == ResourcePackLoader.class && Files.isRegularFile(getSource()) &&
                    resolve("assets").getFileSystem().isReadOnly()) {
                gti$index = new PathResourceIndex(getSource());
                gti$direct = DirectResourceCache.create();
            }
        } catch (RuntimeException unavailable) {
            gti$index = null;
            gti$direct = null;
        }
        gti$checked = true;
    }

    @Unique
    private static ResourceCatalog.Root gti$root(PackType type) {
        if (type == PackType.CLIENT_RESOURCES) return ResourceCatalog.Root.ASSETS;
        if (type == PackType.SERVER_DATA) return ResourceCatalog.Root.DATA;
        return null;
    }

    @Inject(method = "getResource", at = @At("HEAD"), cancellable = true, require = 0)
    private void gti$lookup(PackType type, ResourceLocation id, CallbackInfoReturnable<IoSupplier<InputStream>> cir) {
        if (!gti$checked) gti$initIndexes();
        DirectResourceCache cache = gti$direct;
        if (cache == null || !cache.isActive() || gti$root(type) == null) return;
        String path = id.getPath();
        if (path.isEmpty() || path.endsWith("/") || path.startsWith("/") || path.contains("//")) return;
        cir.setReturnValue(cache.lookup((PackResources) (Object) this, type, id));
    }

    @Inject(method = "getNamespaces", at = @At("HEAD"), cancellable = true)
    private void gti$readNamespaces(PackType type, CallbackInfoReturnable<Set<String>> cir) {
        if (!gti$checked) gti$initIndexes();
        PathResourceIndex index = gti$index;
        ResourceCatalog.Root root = gti$root(type);
        if (index == null || root == null) return;
        try {
            Set<String> cached = index.cachedNamespaces(root);
            if (cached != null) cir.setReturnValue(cached);
        } catch (RuntimeException unavailable) {
            // Use the pack's normal enumeration when its filesystem isn't ready.
        }
    }

    @Inject(method = "getNamespaces", at = @At("RETURN"))
    private void gti$rememberNamespaces(PackType type, CallbackInfoReturnable<Set<String>> cir) {
        PathResourceIndex index = gti$index;
        ResourceCatalog.Root root = gti$root(type);
        if (index == null || root == null || cir.getReturnValue() == null) return;
        try {
            index.rememberNamespaces(root, cir.getReturnValue(), () -> resolve(type.getDirectory()));
        } catch (RuntimeException unavailable) {
            // A cache failure must not change the namespaces reported by Forge.
        }
    }

    @Inject(method = "listResources", at = @At("HEAD"), cancellable = true)
    private void gti$listResources(PackType type, String namespace, String directory,
                                   PackResources.ResourceOutput output, CallbackInfo ci) {
        if (!gti$checked) gti$initIndexes();
        PathResourceIndex index = gti$index;
        ResourceCatalog.Root root = gti$root(type);
        if (index == null || root == null) return;
        // Reject unrelated packs before creating either of the capturing callbacks.
        if (index.excludes(root, namespace)) {
            StartupProfile.Counter.NS_SKIPPED.increment();
            ci.cancel();
            return;
        }
        if (index.listDeferred(root, namespace, directory, () -> resolve(type.getDirectory()), (path, base) -> {
            ResourceLocation id = ResourceLocation.tryBuild(namespace, path);
            if (id != null) output.accept(id, () -> Files.newInputStream(base.resolve(path)));
        })) {
            ci.cancel();
        }
    }

    @Inject(method = "close", at = @At("RETURN"), remap = false)
    private synchronized void gti$clearIndex(CallbackInfo ci) {
        gti$direct = null;
        gti$index = null;
        gti$checked = false;
    }
}
