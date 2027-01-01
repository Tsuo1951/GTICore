package com.tsuo1951.gticore.steam;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.common.machine.multiblock.steam.SteamParallelMultiblockMachine;

import net.minecraft.network.chat.Component;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.TextFieldWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

public final class SteamPanel {

    private SteamPanel() {}

    public static void attach(ModularUI ui, SteamParallelMultiblockMachine machine) {
        var display = ui.mainGroup.widgets.stream()
                .filter(DraggableScrollableWidgetGroup.class::isInstance)
                .findFirst().orElse(null);
        if (display == null) return;

        // Keep the stock inventory and the same widget order on both ends of the menu.
        WidgetGroup panel = new WidgetGroup(7, 4, 162, 121);
        panel.setBackground(machine.getScreenTexture());
        panel.addWidget(label(9, 8, "title"));
        panel.addWidget(new LabelWidget(123, 8, "1-32").setTextColor(0xFFFFCF88));

        panel.addWidget(button(9, 24, 30, "MIN", () -> SteamParallel.select(machine, 1)));
        panel.addWidget(button(42, 24, 20, "-", () ->
                SteamParallel.select(machine, SteamParallel.limit(machine) - 1)));
        panel.addWidget(button(100, 24, 20, "+", () ->
                SteamParallel.select(machine, SteamParallel.limit(machine) + 1)));
        panel.addWidget(button(123, 24, 30, "MAX", () ->
                SteamParallel.select(machine, SteamParallel.MAX)));
        var slider = new SteamSlider(machine);
        slider.setHoverTooltips(Component.translatable("gticore.steam.range"));
        panel.addWidget(slider);
        panel.addWidget(label(9, 69, "active"));
        panel.addWidget(new LabelWidget(113, 69, () -> SteamParallel.running(machine) + "x"));
        panel.addWidget(label(9, 83, "steam"));
        panel.addWidget(new LabelWidget(84, 83, () -> SteamParallel.steamPerTick(machine) + " mB/t"));
        panel.addWidget(label(9, 103, "next").setTextColor(0xFFFFCF88));

        // Receive clicks first so the edit box releases focus when another control is used.
        var field = new TextFieldWidget(65, 25, 32, 16,
                () -> Integer.toString(SteamParallel.limit(machine)),
                value -> SteamParallel.edit(machine, value));
        field.setMaxStringLength(2).setNumbersOnly(1, SteamParallel.MAX);
        field.setCurrentString(SteamParallel.limit(machine));
        panel.addWidget(field);
        panel.setVisible(false);
        ui.widget(panel);

        var tab = button(176, 8, 22, "xP", () -> {
            boolean open = !panel.isVisible();
            display.setVisible(!open);
            panel.setVisible(open);
        });
        tab.setHoverTooltips(Component.translatable("gticore.steam.toggle"));
        ui.widget(tab);
    }

    private static ButtonWidget button(int x, int y, int width, String text, Runnable action) {
        var face = new GuiTextureGroup(GuiTextures.BUTTON, new TextTexture(text));
        return new ButtonWidget(x, y, width, 18, face, click -> action.run())
                .setHoverBorderTexture(1, 0xFFFFCB72);
    }

    private static LabelWidget label(int x, int y, String key) {
        return new LabelWidget(x, y, Component.translatable("gticore.steam." + key));
    }
}
