package com.tsuo1951.gtilib;

import net.minecraftforge.fml.loading.LoadingModList;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Reject incompatible native layouts before Mixin resolves the batch fields. */
public final class RenderMixinPlugin implements IMixinConfigPlugin {

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        if (!mixin.endsWith(".embeddium.TerrainCommandsMixin")) return true;
        if ("false".equals(System.getProperty("gticore.render.enabled")) ||
                "false".equals(System.getProperty("gticore.render.chunkBatch"))) return false;
        var mods = LoadingModList.get();
        if (mods == null || !"64".equals(System.getProperty("sun.arch.data.model"))) return false;
        for (var mod : mods.getMods()) {
            if ("embeddium".equals(mod.getModId())) {
                return mod.getVersion().toString().matches("0\\.3\\.31(\\+.*)?");
            }
        }
        return false;
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> targets, Set<String> others) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
