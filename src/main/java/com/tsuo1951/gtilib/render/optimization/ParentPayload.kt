package com.tsuo1951.gtilib.render.optimization

import net.minecraftforge.client.model.data.ModelData

object ParentPayload {
    @JvmStatic
    fun empty(data: ModelData): Boolean = data === ModelData.EMPTY || data.properties.isEmpty()

    @JvmStatic
    fun builder(data: ModelData): ModelData.Builder =
        if (RenderOptions.modelData && data === ModelData.EMPTY) ModelData.builder() else data.derive()
}
