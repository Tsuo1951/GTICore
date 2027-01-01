package com.tsuo1951.gtilib.mixins.embeddium;

import com.tsuo1951.gtilib.render.optimization.ChunkComparison;
import com.tsuo1951.gtilib.render.optimization.TerrainRuns;

import org.lwjgl.system.Pointer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.gl.device.MultiDrawBatch", remap = false)
abstract class TerrainCommandsMixin {

    @Shadow @Final public long pBaseVertex;
    @Shadow @Final public long pElementCount;
    @Shadow @Final public long pElementPointer;
    @Shadow @Final private int capacity;
    @Shadow public int size;

    // The sorted pass owns a separate index buffer and skips this method in Embeddium 0.3.31.
    @Inject(method = "getIndexBufferSize()I", at = @At("HEAD"), require = 0)
    private void gti$combineTerrain(CallbackInfoReturnable<Integer> cir) {
        if (Pointer.POINTER_SIZE != 8 || size <= 0 || size > capacity || pBaseVertex == 0 ||
                pElementCount == 0 || pElementPointer == 0) return;
        int original = size;
        if (original > 1 && ChunkComparison.active) {
            size = TerrainRuns.compact(pBaseVertex, pElementCount, pElementPointer, original);
        }
        if (ChunkComparison.visible) ChunkComparison.record(original, size);
    }
}
