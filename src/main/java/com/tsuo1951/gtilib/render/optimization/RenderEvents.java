package com.tsuo1951.gtilib.render.optimization;

import com.tsuo1951.gticore.GTICore;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = GTICore.MOD_ID, value = Dist.CLIENT)
public final class RenderEvents {

    private static final KeyMapping COMPARE = new KeyMapping("key.gticore.compare_chunks",
            GLFW.GLFW_KEY_F8, "key.categories.misc");

    private RenderEvents() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        while (COMPARE.consumeClick()) {
            if (client.level != null && client.screen == null) ChunkComparison.toggle();
        }
    }

    @SubscribeEvent
    public static void overlay(RenderGuiEvent.Post event) {
        if (!ChunkComparison.visible || ChunkComparison.label.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        if (client.screen == null && client.level != null && !client.options.hideGui) {
            event.getGuiGraphics().drawString(client.font, ChunkComparison.label, 4, 4, 0xFFFFFFFF);
        }
    }

    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        boolean start = event.phase == TickEvent.Phase.START;
        if (RenderOptions.sprites) FluidSprites.reset(start);
        if (start && ChunkComparison.visible) {
            Minecraft client = Minecraft.getInstance();
            if (client.level == null || client.screen != null || client.getOverlay() != null ||
                    !client.isWindowActive()) ChunkComparison.reset();
            else ChunkComparison.frame();
        }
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
        ChunkComparison.reset();
        StructureMeshCache.clear();
        FluidSprites.reset(false);
        if (RenderOptions.stats) RenderStats.clear();
    }

    @Mod.EventBusSubscriber(modid = GTICore.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Reload {

        private Reload() {}

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(COMPARE);
        }

        @SubscribeEvent
        public static void stitched(TextureStitchEvent.Post event) {
            invalidate();
        }
    }
}
