package com.tsuo1951.gtilib.resource

import net.minecraftforge.fml.loading.FMLEnvironment
import org.apache.logging.log4j.LogManager
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.LongAdder

/** Startup measurements use elapsed time. Async jobs can overlap, including at the reload barrier. */
object StartupProfile {
    private val logger = LogManager.getLogger("GTILib")

    @JvmField
    val direct = enabled("direct") && FMLEnvironment.dist.isClient

    @JvmField
    val namespaces = enabled("namespaces")

    @Volatile
    private var compactJson = enabled("compactJson")

    @JvmStatic
    fun useCompactJson() = compactJson

    @Volatile
    private var recording = enabled("profile") && FMLEnvironment.dist.isClient

    private fun enabled(key: String) = !System.getProperty("gtilib.$key").equals("false", ignoreCase = true)

    enum class Counter {
        DIRECT_HIT,
        DIRECT_NEGATIVE_HIT,
        DIRECT_MISS,
        NS_MEMORY,
        NS_DISK,
        NS_FORGE,
        NS_SKIPPED,
        DIRECTORY_HIT,
        DIRECTORY_SCAN,
        JSON_READER;

        private val count = LongAdder()

        fun increment() {
            if (recording) count.increment()
        }

        internal fun total() = count.sum()
    }

    enum class Stage {
        RELOAD,
        MODELS,
        BLOCKSTATES,
        BAKING;

        @Volatile
        private var start = 0L

        @Volatile
        private var end = 0L

        @Volatile
        private var failed = false

        @Volatile
        private var files = -1

        @Synchronized
        fun begin() {
            if (recording && start == 0L) start = System.nanoTime()
        }

        @Synchronized
        fun finish() {
            if (recording && start != 0L && end == 0L) end = System.nanoTime()
        }

        // Observe the original future without replacing it, blocking it or swallowing exceptions.
        fun observe(task: CompletableFuture<*>?) {
            if (!recording || start == 0L || end != 0L || task == null) return
            task.whenComplete { value, error ->
                failed = error != null
                if (value is Map<*, *>) files = value.size
                finish()
            }
        }

        internal fun elapsed(): String {
            val stop = end
            return when {
                start == 0L -> "n/a"
                stop == 0L -> "pending"
                failed -> "failed"
                else -> {
                    val count = if (files < 0) "" else " ($files ids)"
                    "${TimeUnit.NANOSECONDS.toMillis(stop - start)} ms$count"
                }
            }
        }
    }

    @JvmStatic
    fun report(modStart: Long, end: Long, milestone: String) {
        compactJson = false
        if (!recording) return
        recording = false
        logger.info(
            "[GTI startup] GTICore -> {}={} ms | {}",
            milestone,
            TimeUnit.NANOSECONDS.toMillis(end - modStart),
            Stage.entries.joinToString(" | ") { "${it.name}=${it.elapsed()}" },
        )
        logger.info("[GTI startup] {}", Counter.entries.joinToString(" | ") { "${it.name}=${it.total()}" })
    }
}
