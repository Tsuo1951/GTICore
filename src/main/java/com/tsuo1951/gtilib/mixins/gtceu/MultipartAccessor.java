package com.tsuo1951.gtilib.mixins.gtceu;

import com.gregtechceu.gtceu.client.model.machine.MachineRenderState;
import com.gregtechceu.gtceu.client.model.machine.multipart.MultiPartBakedModel;

import net.minecraft.client.resources.model.BakedModel;

import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.function.Predicate;

@Mixin(value = MultiPartBakedModel.class, remap = false)
public interface MultipartAccessor {

    @Accessor("selectors")
    List<Pair<Predicate<MachineRenderState>, BakedModel>> gti$getSelectors();
}
