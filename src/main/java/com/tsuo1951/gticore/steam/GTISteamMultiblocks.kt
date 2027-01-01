package com.tsuo1951.gticore.steam

import com.gregtechceu.gtceu.GTCEu
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.data.RotationState
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition
import com.gregtechceu.gtceu.common.data.GTBlocks
import com.gregtechceu.gtceu.common.data.GTRecipeTypes
import com.tsuo1951.gticore.GTICore
import net.minecraft.network.chat.Component

object GTISteamMultiblocks {
    private const val MACERATOR_ID = "turbined_steam_macerator"

    lateinit var turbinedSteamMacerator: MultiblockMachineDefinition
        private set

    @JvmStatic
    fun register() {
        val blocks = GTISteamBlocks
        turbinedSteamMacerator = GTICore.REGISTRATE
            .multiblock(MACERATOR_ID, ::SteamParallelMultiblockMachineTurbined)
            .apply {
                rotationState(RotationState.NON_Y_AXIS)
                allowExtendedFacing(false)
                allowFlip(false)
                appearanceBlock(GTBlocks.CASING_BRONZE_BRICKS)
                recipeType(GTRecipeTypes.MACERATOR_RECIPES)
                // The controller scales the recipe once, after part modifiers.
                noRecipeModifier()
                alwaysTryModifyRecipe(true)
                addOutputLimit(ItemRecipeCapability.CAP, 1)
                tooltips(
                    Component.translatable("gticore.macerator.parallel", SteamParallelMultiblockMachineTurbined.MAX_PARALLELS),
                    Component.translatable("gticore.macerator.structure"),
                    Component.translatable("gticore.macerator.ports")
                )
                pattern { definition -> GTISteamPatterns.turbinedMacerator(definition, blocks) }
                workableCasingModel(
                    GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"),
                    GTICore.id("block/multiblock/$MACERATOR_ID")
                )
            }
            .register()
    }
}
