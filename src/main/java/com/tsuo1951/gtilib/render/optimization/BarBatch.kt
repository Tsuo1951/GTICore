package com.tsuo1951.gtilib.render.optimization

import com.gregtechceu.gtceu.client.util.DrawUtil
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.renderer.RenderType

object BarBatch {
    @JvmStatic
    fun draw(gui: GuiGraphics, x: Int, y: Int, width: Int, shadow: Boolean, background: Int, left: Int, right: Int) {
        val layer = RenderType.gui()
        val out = gui.bufferSource().getBuffer(layer)
        val matrix = gui.pose().last().pose()
        val x0 = x.toFloat()
        val x1 = x0 + 13f
        val y0 = y.toFloat()
        val y1 = y0 + if (shadow) 2f else 1f
        val r = background ushr 16 and 255
        val g = background ushr 8 and 255
        val b = background and 255
        val a = background ushr 24
        out.vertex(matrix, x1, y1, 190f).color(r, g, b, a).endVertex()
        out.vertex(matrix, x1, y0, 190f).color(r, g, b, a).endVertex()
        out.vertex(matrix, x0, y0, 190f).color(r, g, b, a).endVertex()
        out.vertex(matrix, x0, y1, 190f).color(r, g, b, a).endVertex()
        // Same layer and depth. GTCEu's gradient performs the only unmanaged flush.
        DrawUtil.fillHorizontalGradient(gui, layer, x, y, x + width, y + 1, left, right, 190)
        if (RenderOptions.stats) RenderStats.bars++
    }
}
