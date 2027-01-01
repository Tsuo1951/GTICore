package com.tsuo1951.gticore.steam

import com.gregtechceu.gtceu.GTCEu
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.data.RotationState
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility
import com.gregtechceu.gtceu.api.pattern.BlockPattern
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern
import com.gregtechceu.gtceu.api.pattern.Predicates
import com.gregtechceu.gtceu.common.data.GTBlocks
import com.gregtechceu.gtceu.common.data.GTCreativeModeTabs
import com.gregtechceu.gtceu.common.data.GTRecipeTypes
import com.tsuo1951.gticore.GTICore
import com.tterrag.registrate.util.entry.BlockEntry
import net.minecraft.network.chat.Component
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent

object TurbinedSteamMacerator {
    private const val ID = "turbined_steam_macerator"

    private fun casing(name: String): BlockEntry<Block> =
        GTICore.REGISTRATE.block(name, ::Block)
            .initialProperties { Blocks.IRON_BLOCK }
            .properties { it.isValidSpawn { _, _, _, _ -> false } }
            .simpleItem()
            .register()

    val pressureValve = casing("steam_pressure_valve")
    val grindingChamber = casing("grinding_chamber")
    val turbine = casing("bronze_turbine_casing")

    val controller: MultiblockMachineDefinition = GTICore.REGISTRATE
        .multiblock(ID, ::SteamParallelMultiblockMachineTurbined)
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
            pattern { definition -> layout(definition) }
            workableCasingModel(
                GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"),
                GTICore.id("block/multiblock/$ID")
            )
        }
        .register()

    // Initialize the object during GTCEu's addon registration phase.
    @JvmStatic
    fun init() = Unit

    @JvmStatic
    fun addToTab(event: BuildCreativeModeTabContentsEvent) {
        if (event.tab !== GTCreativeModeTabs.MACHINE.get()) return
        event.accept(controller.getBlock())
        event.accept(pressureValve.get())
        event.accept(grindingChamber.get())
        event.accept(turbine.get())
    }

    // Each aisle runs from floor to roof. The first aisle is the back of the machine.
    private fun layout(definition: MultiblockMachineDefinition): BlockPattern =
        FactoryBlockPattern.start()
            .aisle(
                "BBB...BBB",
                "BIB...BOB",
                "BGB...BGB",
                "BPBPHPBPB",
                "BGB...BGB",
                "BPB...BPB",
                "BBB...BBB"
            )
            .aisle(
                "BBB...BBB",
                "B.B...B.B",
                "BMB...BMB",
                "PMGTTTGMP",
                "BMB...BMB",
                "B.B...B.B",
                "BBB...BBB"
            )
            .aisle(
                "BGB...BGB",
                "PGP...PGP",
                "M.MPPPM.M",
                "MGMTGTMGM",
                "M.MPPPM.M",
                "PGP...PGP",
                "BGB...BGB"
            )
            .aisle(
                "BBB...BBB",
                "B.B...B.B",
                "BMBPBPBMB",
                "PMGTTTGMP",
                "BMBPBPBMB",
                "B.B...B.B",
                "BBB...BBB"
            )
            .aisle(
                "BBB...BBB",
                "BVB...BVB",
                "BVBPTPBVB",
                "BVBTSTBVB",
                "BVBPTPBVB",
                "BVB...BVB",
                "BBB...BBB"
            )
            .where('S', Predicates.controller(Predicates.blocks(definition.getBlock())))
            .where('B', Predicates.blocks(GTBlocks.CASING_BRONZE_BRICKS.get()))
            .where('P', Predicates.blocks(GTBlocks.CASING_BRONZE_PIPE.get()))
            .where('G', Predicates.blocks(GTBlocks.CASING_BRONZE_GEARBOX.get()))
            .where('M', Predicates.blocks(grindingChamber.get()))
            .where('V', Predicates.blocks(pressureValve.get()))
            .where('T', Predicates.blocks(turbine.get()))
            .where('I', Predicates.abilities(PartAbility.STEAM_IMPORT_ITEMS))
            .where('O', Predicates.abilities(PartAbility.STEAM_EXPORT_ITEMS))
            .where('H', Predicates.abilities(PartAbility.STEAM))
            .where('.', Predicates.air())
            .build()
}
