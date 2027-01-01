package com.tsuo1951.gticore;

import com.tsuo1951.gticore.steam.TurbinedSteamMacerator;

import com.gregtechceu.gtceu.api.addon.GTAddon;
import com.gregtechceu.gtceu.api.addon.IGTAddon;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;

@GTAddon
public class GTIAddon implements IGTAddon {

    @Override
    public GTRegistrate getRegistrate() {
        return GTICore.REGISTRATE;
    }

    @Override
    public void initializeAddon() {
        TurbinedSteamMacerator.init();
    }

    @Override
    public String addonModId() {
        return GTICore.MOD_ID;
    }
}
