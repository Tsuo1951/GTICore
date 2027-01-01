package com.tsuo1951.gtilib.render.optimization

/** Read once on the client. The optional terrain mixin also checks its startup flags before application. */
object RenderOptions {
    private val enabled = flag("enabled", true)

    @JvmField val items = enabled && flag("items", true)
    @JvmField val bars = enabled && flag("bars", true)
    @JvmField val rings = enabled && flag("rings", true)
    @JvmField val fluids = enabled && flag("fluids", true)
    @JvmField val sprites = fluids && flag("sprites", false)
    @JvmField val preview = enabled && flag("preview", true)
    @JvmField val faces = enabled && flag("faces", true)
    @JvmField val connections = enabled && flag("connections", true)
    @JvmField val modelData = enabled && flag("modelData", true)
    @JvmField val properties = enabled && flag("properties", true)
    @JvmField val chunkBatch = enabled && flag("chunkBatch", true)
    @JvmField val stats = enabled && flag("stats", false)

    private fun flag(key: String, default: Boolean): Boolean =
        System.getProperty("gticore.render.$key")?.toBooleanStrictOrNull() ?: default
}
