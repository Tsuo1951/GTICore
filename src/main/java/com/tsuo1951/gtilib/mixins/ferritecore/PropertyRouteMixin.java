package com.tsuo1951.gtilib.mixins.ferritecore;

import com.tsuo1951.gtilib.render.optimization.PropertySlots;
import com.tsuo1951.gtilib.render.optimization.RenderOptions;

import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "malte0811.ferritecore.fastmap.FastMap", remap = false)
abstract class PropertyRouteMixin {

    @Unique private volatile PropertySlots gti$propertySlots;

    @Redirect(method = "getKeyFor", at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/objects/Reference2IntMap;getInt(Ljava/lang/Object;)I"),
            require = 0)
    private int gti$propertyIndex(Reference2IntMap<?> table, Object key) {
        if (!RenderOptions.properties || key == null || table.size() < 5) return table.getInt(key);
        PropertySlots slots = gti$propertySlots;
        if (slots == null) gti$propertySlots = slots = new PropertySlots();
        return slots.lookup(table, key);
    }
}
