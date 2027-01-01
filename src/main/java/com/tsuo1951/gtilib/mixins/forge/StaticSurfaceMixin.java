package com.tsuo1951.gtilib.mixins.forge;

import com.tsuo1951.gtilib.render.optimization.ParentPayload;
import com.tsuo1951.gtilib.render.optimization.RenderOptions;
import com.tsuo1951.gtilib.render.optimization.SurfaceSlots;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

import com.lowdragmc.lowdraglib.client.model.custommodel.CustomBakedModel;
import com.lowdragmc.lowdraglib.client.model.forge.CustomBakedModelImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = CustomBakedModelImpl.class, remap = false)
abstract class StaticSurfaceMixin {

    @Unique private volatile SurfaceSlots gti$surfaces;

    @Redirect(method = "getModelData", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/client/model/data/ModelData;derive()Lnet/minecraftforge/client/model/data/ModelData$Builder;"),
            require = 0)
    private ModelData.Builder gti$startPayload(ModelData data) {
        return ParentPayload.builder(data);
    }

    @Inject(method = "getCustomQuads", at = @At("HEAD"), cancellable = true, require = 0)
    private void gti$resolveSurface(BlockAndTintGetter world, BlockPos pos, BlockState state, Direction side,
                                    RandomSource random, ModelData data, RenderType layer,
                                    CallbackInfoReturnable<List<BakedQuad>> cir) {
        if ((!RenderOptions.faces && !RenderOptions.modelData) || !ParentPayload.empty(data)) return;

        CustomBakedModel wrapper = (CustomBakedModel) (Object) this;
        BakedModel parent = wrapper.getParent();
        if (RenderOptions.faces && parent.getClass() == SimpleBakedModel.class && data == ModelData.EMPTY) {
            SurfaceSlots slots = gti$surfaces;
            if (slots == null) gti$surfaces = slots = new SurfaceSlots();
            List<BakedQuad> source = layer == null ? parent.getQuads(state, side, random) :
                    parent.getQuads(state, side, random, data, layer);
            cir.setReturnValue(slots.bake(source, world, pos, state, side, layer));
        } else if (RenderOptions.modelData && layer == null) {
            // The five-argument overload already performs the neighborhood query.
            cir.setReturnValue(wrapper.getCustomQuads(world, pos, state, side, random));
        }
    }
}
