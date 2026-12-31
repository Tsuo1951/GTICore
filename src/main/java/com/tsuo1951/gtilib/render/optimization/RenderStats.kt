package com.tsuo1951.gtilib.render.optimization

import com.tsuo1951.gticore.GTICore

/** Optional render-thread counters. These counts do not measure frame time. */
object RenderStats {
    var itemHits = 0L
    var itemMisses = 0L
    var bars = 0L
    var rings = 0L
    var volumeHits = 0L
    var volumeMisses = 0L
    var planes = 0L
    var spriteHits = 0L
    var previews = 0L
    private var frames = 0

    @JvmStatic
    fun endFrame() {
        if (++frames < 600) return
        GTICore.LOGGER.info(
            "[GTI render] 600 frames | item hits={} misses={} | bars={} rings={} | " +
                "volume hits={} misses={} | planes={} sprite hits={} | skipped previews={}",
            itemHits, itemMisses, bars, rings, volumeHits, volumeMisses, planes, spriteHits, previews,
        )
        clear()
    }

    @JvmStatic
    fun clear() {
        frames = 0
        itemHits = 0
        itemMisses = 0
        bars = 0
        rings = 0
        volumeHits = 0
        volumeMisses = 0
        planes = 0
        spriteHits = 0
        previews = 0
    }
}
