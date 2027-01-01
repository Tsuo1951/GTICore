package com.tsuo1951.gticore.mixin.steam;

import com.tsuo1951.gticore.steam.SteamPanel;
import com.tsuo1951.gticore.steam.SteamParallel;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.machine.multiblock.steam.SteamParallelMultiblockMachine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Player;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = SteamParallelMultiblockMachine.class, remap = false)
abstract class SteamControllerMixin extends WorkableMultiblockMachine {

    protected SteamControllerMixin(IMachineBlockEntity holder) {
        super(holder);
    }

    @Override
    public void saveCustomPersistedData(CompoundTag tag, boolean forDrop) {
        super.saveCustomPersistedData(tag, forDrop);
        if (getClass().equals(SteamParallelMultiblockMachine.class)) {
            SteamParallel.save((SteamParallelMultiblockMachine) (Object) this, tag);
        }
    }

    @Override
    public void loadCustomPersistedData(CompoundTag tag) {
        super.loadCustomPersistedData(tag);
        if (getClass().equals(SteamParallelMultiblockMachine.class)) {
            SteamParallel.load((SteamParallelMultiblockMachine) (Object) this, tag);
        }
    }

    @Inject(method = "recipeModifier", at = @At("HEAD"), cancellable = true)
    private static void gti$scaleSteam(MetaMachine machine, GTRecipe recipe,
                                       CallbackInfoReturnable<ModifierFunction> cir) {
        if (machine instanceof SteamParallelMultiblockMachine steam &&
                machine.getClass() == SteamParallelMultiblockMachine.class) {
            cir.setReturnValue(SteamParallel.modify(steam, recipe));
        }
    }

    @Inject(method = "createUI", at = @At("RETURN"))
    private void gti$addControls(Player player, CallbackInfoReturnable<ModularUI> cir) {
        if (getClass().equals(SteamParallelMultiblockMachine.class)) {
            SteamPanel.attach(cir.getReturnValue(), (SteamParallelMultiblockMachine) (Object) this);
        }
    }

    @Inject(method = "addDisplayText", at = @At("TAIL"))
    private void gti$showActualRuns(List<Component> lines, CallbackInfo ci) {
        if (!getClass().equals(SteamParallelMultiblockMachine.class) || !isFormed()) return;
        SteamParallelMultiblockMachine steam = (SteamParallelMultiblockMachine) (Object) this;
        // The stock line displays the configured maximum even when inputs restrict the batch.
        lines.removeIf(line -> line.getContents() instanceof TranslatableContents key &&
                "gtceu.multiblock.parallel".equals(key.getKey()));
        lines.add(Component.translatable("gticore.steam.summary", SteamParallel.running(steam),
                SteamParallel.limit(steam)));
    }
}
