package com.tsuo1951.gtilib.resource;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

import java.io.InputStream;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;

/** Bounded by pack, never by the total number of resources. Suppliers open a fresh stream on every call. */
public final class DirectResourceCache {

    private static final int SIZE = 128;
    private static final Set<DirectResourceCache> LIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean finished;
    private volatile AtomicReferenceArray<Entry> slots = new AtomicReferenceArray<>(SIZE);

    private record Entry(PackType root, ResourceLocation id, IoSupplier<InputStream> stream) {}

    private DirectResourceCache() {}

    public static synchronized DirectResourceCache create() {
        if (finished || !StartupProfile.direct) return null;
        DirectResourceCache cache = new DirectResourceCache();
        LIVE.add(cache);
        return cache;
    }

    public static synchronized void finishStartup() {
        finished = true;
        for (DirectResourceCache cache : LIVE) cache.slots = null;
        LIVE.clear();
    }

    public boolean isActive() {
        return slots != null;
    }

    public IoSupplier<InputStream> lookup(PackResources pack, PackType type, ResourceLocation id) {
        // Forge also reads translations from assets when a server requests them as data.
        PackType root = id.getPath().startsWith("lang/") ? PackType.CLIENT_RESOURCES : type;
        int hash = id.hashCode() * 31 + root.ordinal();
        int slot = (hash ^ (hash >>> 16)) & (SIZE - 1);
        // The menu can release the table while a worker is finishing its lookup.
        AtomicReferenceArray<Entry> table = slots;
        Entry entry = table == null ? null : table.get(slot);
        if (entry != null && entry.root == root && entry.id.equals(id)) {
            if (entry.stream == null) {
                StartupProfile.Counter.DIRECT_NEGATIVE_HIT.increment();
            } else {
                StartupProfile.Counter.DIRECT_HIT.increment();
            }
            return entry.stream;
        }

        // The standard Forge pack supports slash-separated components and resolves through IModFile.
        // Retain the pack's own lookup, including its filesystem filters, without splitting the path.
        StartupProfile.Counter.DIRECT_MISS.increment();
        IoSupplier<InputStream> stream = pack.getRootResource(root.getDirectory(), id.getNamespace(), id.getPath());
        if (table != null) table.set(slot, new Entry(root, id, stream));
        return stream;
    }
}
