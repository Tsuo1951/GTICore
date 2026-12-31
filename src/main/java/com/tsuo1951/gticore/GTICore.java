package com.tsuo1951.gticore;

import com.tsuo1951.gtilib.resource.EarlyCacheLoader;

import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(GTICore.MOD_ID)
public class GTICore {

    public static final long LOAD_START_NANOS = System.nanoTime();
    public static final String MOD_ID = "gticore";
    public static final Logger LOGGER = LogManager.getLogger();
    public static final GTRegistrate REGISTRATE = GTRegistrate.create(MOD_ID);

    public GTICore() {
        if (FMLEnvironment.dist.isClient()) EarlyCacheLoader.start();
        REGISTRATE.registerRegistrate();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}

