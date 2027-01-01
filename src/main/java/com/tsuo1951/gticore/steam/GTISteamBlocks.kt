package com.tsuo1951.gticore.steam

import com.tsuo1951.gticore.GTICore
import com.tterrag.registrate.util.entry.BlockEntry
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks

object GTISteamBlocks {
    private fun casing(name: String): BlockEntry<Block> =
        GTICore.REGISTRATE.block(name, ::Block)
            .initialProperties { Blocks.IRON_BLOCK }
            .properties { it.isValidSpawn { _, _, _, _ -> false } }
            .simpleItem()
            .register()

    val pressureValve = casing("steam_pressure_valve")
    val grindingChamber = casing("grinding_chamber")
    val bronzeTurbineCasing = casing("bronze_turbine_casing")
}
