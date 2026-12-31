package com.tsuo1951.gtilib.mixins.gtceu;

import com.tsuo1951.gtilib.render.optimization.BarBatch;
import com.tsuo1951.gtilib.render.optimization.RenderOptions;

import com.gregtechceu.gtceu.client.renderer.item.ToolChargeBarRenderer;

import net.minecraft.client.gui.GuiGraphics;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ToolChargeBarRenderer.class, remap = false)
abstract class ToolBarMixin {

    @Shadow @Final private static int colorShadow;
    @Shadow @Final private static int colorBarLeftDepleted;
    @Shadow @Final private static int colorBarRightDepleted;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private static void gti$bar(GuiGraphics graphics, int level, int x, int y, int offset, boolean shadow,
                                int left, int right, boolean warn, CallbackInfo ci) {
        if (!RenderOptions.bars || level < 0 || level > 13) return;
        boolean depleted = warn && level <= 3;
        BarBatch.draw(graphics, x + 2, y + 13 - offset, level, shadow, colorShadow,
                depleted ? colorBarLeftDepleted : left, depleted ? colorBarRightDepleted : right);
        ci.cancel();
    }
}
