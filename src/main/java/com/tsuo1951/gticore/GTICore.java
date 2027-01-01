package com.tsuo1951.gticore;

import com.tsuo1951.gticore.steam.GTISteamCreativeTab;
import com.tsuo1951.gticore.steam.GTISteamMultiblocks;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(GTICore.MOD_ID)
public class GTICore {

    public static final long LOAD_START_NANOS = System.nanoTime();
    public static final String MOD_ID = "gticore";
    public static final Logger LOGGER = LogManager.getLogger();
    public static final GTRegistrate REGISTRATE = GTRegistrate.create(MOD_ID);

    public GTICore() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();

        REGISTRATE.registerRegistrate();
        modBus.addGenericListener(MachineDefinition.class, this::registerMachines);
        modBus.addListener(GTISteamCreativeTab::addToTab);
    }

    private void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {
        GTISteamMultiblocks.register();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
