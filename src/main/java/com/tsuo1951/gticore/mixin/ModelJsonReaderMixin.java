package com.tsuo1951.gticore.mixin;

import com.tsuo1951.gtilib.resource.ModelJsonHint;
import com.tsuo1951.gtilib.resource.StartupProfile;

import net.minecraft.server.packs.resources.Resource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

@Mixin(Resource.class)
abstract class ModelJsonReaderMixin implements ModelJsonHint {

    @Unique
    private boolean gti$modelJson;

    @Override
    public void gtilib$markModelJson() {
        gti$modelJson = true;
    }

    @Shadow
    public abstract InputStream open() throws IOException;

    @Inject(method = "openAsReader", at = @At("HEAD"), cancellable = true, require = 0)
    private void gti$openModelReader(CallbackInfoReturnable<BufferedReader> cir) throws IOException {
        if (!gti$modelJson || !StartupProfile.useCompactJson()) return;
        // Keep the normal stream, decoder and close semantics. This is a buffer size, not a file size limit.
        BufferedReader reader = new BufferedReader(new InputStreamReader(open(), StandardCharsets.UTF_8), 1024);
        StartupProfile.Counter.JSON_READER.increment();
        cir.setReturnValue(reader);
    }
}
