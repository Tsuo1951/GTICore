package com.tsuo1951.gticore.steam;

import com.gregtechceu.gtceu.common.machine.multiblock.steam.SteamParallelMultiblockMachine;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;

final class SteamSlider extends ProgressWidget {

    private static final int SELECT = 1;
    private static final int TRACK = 136;
    private final SteamParallelMultiblockMachine machine;
    private int dragValue;

    SteamSlider(SteamParallelMultiblockMachine machine) {
        super(() -> (SteamParallel.limit(machine) - 1.0) / (SteamParallel.MAX - 1), 9, 46, TRACK + 8, 17);
        this.machine = machine;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void drawInBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        int left = getPositionX() + 4;
        int y = getPositionY() + 8;
        double fraction = dragValue == 0 ? getLastProgressValue() : (dragValue - 1.0) / (SteamParallel.MAX - 1);
        int knob = left + (int) Math.round(TRACK * Math.max(0, Math.min(1, fraction)));
        graphics.fill(left, y - 2, left + TRACK, y + 2, 0xFF241C17);
        graphics.fill(left, y - 2, knob, y + 2, 0xFFD98E45);
        graphics.fill(knob - 4, y - 7, knob + 4, y + 7, 0xFF402715);
        graphics.fill(knob - 3, y - 6, knob + 3, y + 6, 0xFFFFCE83);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !isMouseOverElement(mouseX, mouseY)) return false;
        moveKnob(mouseX);
        return true;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (button != 0 || dragValue == 0) return false;
        moveKnob(mouseX);
        return true;
    }

    @OnlyIn(Dist.CLIENT)
    private void moveKnob(double mouseX) {
        double fraction = Math.max(0, Math.min(1, (mouseX - getPositionX() - 4) / TRACK));
        int value = 1 + (int) Math.round(fraction * (SteamParallel.MAX - 1));
        if (value == dragValue) return;
        dragValue = value;
        writeClientAction(SELECT, buffer -> buffer.writeByte(value));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button != 0 || dragValue == 0) return false;
        dragValue = 0;
        return true;
    }

    @Override
    public void handleClientAction(int id, FriendlyByteBuf buffer) {
        if (id == SELECT && buffer.isReadable()) {
            SteamParallel.select(machine, buffer.readUnsignedByte());
        } else {
            super.handleClientAction(id, buffer);
        }
    }
}
