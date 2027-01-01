package com.tsuo1951.gticore.steam

import com.gregtechceu.gtceu.common.data.GTCreativeModeTabs
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent

object GTISteamCreativeTab {
    @JvmStatic
    fun addToTab(event: BuildCreativeModeTabContentsEvent) {
        if (event.tab !== GTCreativeModeTabs.MACHINE.get()) return
        event.accept(GTISteamMultiblocks.turbinedSteamMacerator.getBlock())
        event.accept(GTISteamBlocks.pressureValve.get())
        event.accept(GTISteamBlocks.grindingChamber.get())
        event.accept(GTISteamBlocks.bronzeTurbineCasing.get())
    }
}
