package com.tsuo1951.gticore.steam

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility
import com.gregtechceu.gtceu.api.pattern.BlockPattern
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern
import com.gregtechceu.gtceu.api.pattern.Predicates
import com.gregtechceu.gtceu.common.data.GTBlocks

object GTISteamPatterns {
    // Each aisle runs from floor to roof. The first aisle is the back of the machine.
    fun turbinedMacerator(definition: MultiblockMachineDefinition, blocks: GTISteamBlocks): BlockPattern =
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
            .where('M', Predicates.blocks(blocks.grindingChamber.get()))
            .where('V', Predicates.blocks(blocks.pressureValve.get()))
            .where('T', Predicates.blocks(blocks.bronzeTurbineCasing.get()))
            .where('I', Predicates.abilities(PartAbility.STEAM_IMPORT_ITEMS))
            .where('O', Predicates.abilities(PartAbility.STEAM_EXPORT_ITEMS))
            .where('H', Predicates.abilities(PartAbility.STEAM))
            .where('.', Predicates.air())
            .build()
}
