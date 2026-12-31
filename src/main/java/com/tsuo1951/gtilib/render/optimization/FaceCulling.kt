package com.tsuo1951.gtilib.render.optimization

import org.apache.logging.log4j.LogManager
import java.util.concurrent.atomic.AtomicBoolean

object FaceCulling {
    private val enabled = System.getProperty("gtilib.faceCulling", "true").toBoolean()
    private val reported = AtomicBoolean()
    private val logger = LogManager.getLogger("GTILib")

    @JvmStatic
    fun checkSides(original: Boolean): Boolean {
        if (reported.compareAndSet(false, true)) {
            logger.info("[GTI render] FaceCulling hooked, enabled={}", enabled)
        }
        return original || enabled
    }
}
