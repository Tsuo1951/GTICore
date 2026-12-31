package com.tsuo1951.gtilib.render.optimization;

import com.tsuo1951.gticore.GTICore;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.mojang.blaze3d.systems.RenderSystem;

@Mod.EventBusSubscriber(modid = GTICore.MOD_ID, value = Dist.CLIENT)
public final class RenderEvents {

    private RenderEvents() {}

    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        boolean start = event.phase == TickEvent.Phase.START;
        if (RenderOptions.sprites) FluidSprites.reset(start);
        if (!start && RenderOptions.stats) RenderStats.endFrame();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        invalidate();
    }

    private static void invalidate() {
        if (!RenderSystem.isOnRenderThread()) {
            RenderSystem.recordRenderCall(RenderEvents::invalidate);
            return;
        }
        StructureMeshCache.clear();
        FluidSprites.reset(false);
        if (RenderOptions.stats) RenderStats.clear();
    }

    @Mod.EventBusSubscriber(modid = GTICore.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Reload {

        private Reload() {}

        @SubscribeEvent
        public static void stitched(TextureStitchEvent.Post event) {
            invalidate();
        }
    }
}
