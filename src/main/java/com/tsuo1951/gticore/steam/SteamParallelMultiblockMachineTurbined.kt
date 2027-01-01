package com.tsuo1951.gticore.steam

import com.gregtechceu.gtceu.api.GTValues
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability
import com.gregtechceu.gtceu.api.capability.recipe.IO
import com.gregtechceu.gtceu.api.gui.GuiTextures
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDisplayUIMachine
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine
import com.gregtechceu.gtceu.api.machine.steam.SteamEnergyRecipeHandler
import com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerList
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.RecipeHelper
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic
import com.gregtechceu.gtceu.common.data.GTMaterials
import com.gregtechceu.gtceu.config.ConfigHolder
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture
import net.minecraft.network.chat.Component

/**
 * Use ::SteamParallelMultiblockMachineTurbined as the controller factory with a STEAM hatch.
 * This controller handles recipe scaling internally, without a separate builder modifier.
 */
class SteamParallelMultiblockMachineTurbined(holder: IMachineBlockEntity) :
    WorkableMultiblockMachine(holder), IDisplayUIMachine {

    companion object {
        const val MAX_PARALLELS = 32
        private const val STEAM_MB_PER_EU = 2.0
    }

    override fun isRemote(): Boolean = super<WorkableMultiblockMachine>.isRemote()

    override fun onStructureFormed() {
        super<WorkableMultiblockMachine>.onStructureFormed()
        val steam = GTMaterials.Steam.getFluid(1)
        for (part in getParts()) {
            if (!PartAbility.STEAM.isApplicable(part.self().getDefinition().getBlock())) continue
            for (handlers in part.getRecipeHandlers()) {
                if (!handlers.isValid(IO.IN)) continue
                for (tank in handlers.getCapability(FluidRecipeCapability.CAP)) {
                    if (tank !is NotifiableFluidTank || !tank.isFluidValid(0, steam)) continue
                    val energy = SteamEnergyRecipeHandler(tank, STEAM_MB_PER_EU)
                    addHandlerList(RecipeHandlerList.of(IO.IN, energy))
                    return
                }
            }
        }
        onStructureInvalid()
    }

    override fun getRealRecipe(recipe: GTRecipe): GTRecipe? {
        if (recipe.getTotalRuns() != 1 || RecipeHelper.getRecipeEUtTier(recipe) > GTValues.LV) return null
        val runs = ParallelLogic.getParallelAmountWithoutEU(this, recipe, MAX_PARALLELS)
        if (runs <= 0) return null

        // Scale materials, including per-tick ingredients. GTCEu handles EU/t separately.
        val modifier = ModifierFunction.builder()
            .modifyAllContents(ContentModifier.multiplier(runs.toDouble()))
            .parallels(runs)
            .durationMultiplier(1.5)

        // Keep the single-run steam cost even at full throughput.
        val eut = recipe.getInputEUt().getTotalEU()
        if (eut > 0L) modifier.eutMultiplier(minOf(0.8888, 32.0 / eut))
        return modifier.build().apply(recipe)
    }

    override fun getScreenTexture(): IGuiTexture =
        GuiTextures.DISPLAY_STEAM.get(ConfigHolder.INSTANCE.machines.steelSteamMultiblocks)

    override fun addDisplayText(lines: MutableList<Component>) {
        super<IDisplayUIMachine>.addDisplayText(lines)
        if (!isFormed()) return

        for (handler in getCapabilitiesFlat(IO.IN, EURecipeCapability.CAP)) {
            if (handler is SteamEnergyRecipeHandler) {
                lines.add(Component.translatable("gtceu.multiblock.steam.steam_stored", handler.stored, handler.capacity))
                break
            }
        }
        val logic = getRecipeLogic()
        val runs = if (logic.isActive()) logic.lastRecipe?.parallels ?: 0 else 0
        lines.add(Component.translatable("gticore.steam.summary", runs, MAX_PARALLELS))
        when {
            !logic.isWorkingEnabled() -> lines.add(Component.translatable("gtceu.multiblock.work_paused"))
            logic.isWaiting() -> lines.add(
                logic.waitingReason ?: Component.translatable("gtceu.multiblock.steam.low_steam")
            )
            !logic.isActive() -> lines.add(Component.translatable("gtceu.multiblock.idling"))
            else -> lines.add(
                Component.translatable(
                    "gtceu.multiblock.progress",
                    "%.2f".format(logic.progress / 20.0),
                    "%.2f".format(logic.duration / 20.0),
                    (logic.progressPercent * 100).toInt()
                )
            )
        }
    }
}
