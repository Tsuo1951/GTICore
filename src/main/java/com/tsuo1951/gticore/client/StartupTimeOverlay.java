package com.tsuo1951.gticore.client;

import com.tsuo1951.gticore.GTICore;
import com.tsuo1951.gtilib.resource.DirectResourceCache;
import com.tsuo1951.gtilib.resource.ResourceCache;
import com.tsuo1951.gtilib.resource.StartupProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.management.ManagementFactory;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Mod.EventBusSubscriber(modid = GTICore.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StartupTimeOverlay {

    private static Component label;
    private static boolean skippedTitle;

    private StartupTimeOverlay() {}

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        if (label != null || skippedTitle) return;
        // Quick Play can bypass the menu. Never include a play session in the title timer.
        skippedTitle = true;
        finishStartup(System.nanoTime(), "login");
    }

    private static void finishStartup(long end, String milestone) {
        DirectResourceCache.finishStartup();
        StartupProfile.report(GTICore.LOAD_START_NANOS, end, milestone);
        ResourceCache.onStartupComplete(milestone);
    }

    @SubscribeEvent
    public static void onScreenRendered(ScreenEvent.Render.Post event) {
        if (skippedTitle || !(event.getScreen() instanceof TitleScreen title)) return;
        Minecraft client = Minecraft.getInstance();
        if (client.screen != title || client.getOverlay() != null) return;

        // Capture once, even when returning to the title screen or reloading packs.
        if (label == null) {
            long titleTime = System.nanoTime();
            label = captureTime();
            finishStartup(titleTime, "title");
        }

        Font font = client.font;
        int line = ForgeHooksClient.forgeStatusLine == null ? 1 : 2;
        int x = Math.max(2, title.width - 2 - font.width(label));
        int y = title.height - 10 - line * (font.lineHeight + 1);
        event.getGuiGraphics().drawString(font, label, x, y, 0xFFFFFFFF);
    }

    private static Component captureTime() {
        long millis;
        String key;
        try {
            millis = ManagementFactory.getRuntimeMXBean().getUptime();
            key = "gticore.title.startup";
        } catch (LinkageError | RuntimeException unavailable) {
            // Some stripped runtimes omit java.management. Label the shorter interval explicitly.
            millis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - GTICore.LOAD_START_NANOS);
            key = "gticore.title.since_mod";
        }
        String time = String.format(Locale.ROOT, "%d:%02d.%03d", millis / 60000, millis / 1000 % 60, millis % 1000);
        GTICore.LOGGER.info("First title screen ({}) in {} ms", key, millis);
        return Component.translatable(key, time);
    }
}
