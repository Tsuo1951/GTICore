package com.tsuo1951.gtilib.resource

import org.apache.logging.log4j.LogManager
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import java.util.concurrent.TimeUnit

/** Single-use client prefetch. Only transfer a decoded index to its first verified consumer. */
internal object EarlyCacheLoader {
    private const val MAX_INDEXES = 128
    private const val MAX_INDEX_BYTES = 512L * 1024
    private const val BYTE_BUDGET = 2L * 1024 * 1024
    private const val ENTRY_BUDGET = 65536
    private val logger = LogManager.getLogger("GTILib")
    private val ready = HashMap<Path, SavedIndex>()
    private val requested = HashSet<Path>()
    private var started = false
    private var prepared = 0
    private var used = 0
    private var loading = false
    private var workerMillis = 0L

    @Volatile
    private var active = false

    @JvmStatic
    @Synchronized
    fun start() {
        if (started || !System.getProperty("gtilib.earlyCache", "true").toBoolean()) return
        started = true
        loading = true
        active = true
        try {
            StartupContent.begin()
            Thread(::prefetch, "GTILib early cache").apply {
                isDaemon = true
                priority = Thread.MIN_PRIORITY
                this.start()
            }
        } catch (e: RuntimeException) {
            StartupContent.finish()
            active = false
            loading = false
            logger.debug("Could not start early cache loader", e)
        }
    }

    private fun prefetch() {
        val start = System.nanoTime()
        try {
            val directory = ResourceFingerprint.cacheDirectory()
            if (!Files.isDirectory(directory, NOFOLLOW_LINKS)) return
            StartupContent.restore(directory)
            val pattern = Regex("(assets|zip)-[0-9a-f]{32}\\.bin")
            var bytesLeft = BYTE_BUDGET
            var entriesLeft = ENTRY_BUDGET
            var attempted = 0
            Files.newDirectoryStream(directory, "*.bin").use { files ->
                for (file in files) {
                    if (!active || attempted >= MAX_INDEXES || bytesLeft <= 0 || entriesLeft <= 0) break
                    val name = file.fileName.toString()
                    if (!pattern.matches(name) || synchronized(this) { file in requested }) continue
                    attempted++
                    try {
                        val attrs = Files.readAttributes(file, BasicFileAttributes::class.java, NOFOLLOW_LINKS)
                        if (!attrs.isRegularFile || attrs.size() !in 1L..minOf(bytesLeft, MAX_INDEX_BYTES)) continue
                        bytesLeft -= attrs.size()
                        val stream = Files.newInputStream(file, NOFOLLOW_LINKS)
                        val index = ResourceCache.decode(stream, name.substringBefore('-'), entryLimit = entriesLeft) ?: continue
                        entriesLeft -= index.groups.size + index.groups.values.sumOf { it.size }
                        synchronized(this) {
                            // A live read may have beaten us while we were outside the lock.
                            if (active && file !in requested) {
                                ready[file] = index
                                prepared++
                            }
                        }
                    } catch (e: Exception) {
                        logger.debug("Could not preload {}", name, e)
                    }
                }
            }
        } catch (e: Exception) {
            logger.debug("Resource index prefetch unavailable", e)
        } finally {
            synchronized(this) {
                workerMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
                loading = false
                requested.clear()
            }
        }
    }

    fun take(stamp: ResourceFingerprint): MutableMap<String, List<String>>? {
        if (!active) return null
        synchronized(this) {
            if (!active) return null
            if (loading) requested.add(stamp.destination)
            val index = ready.remove(stamp.destination) ?: return null
            if (!index.matches(stamp)) return null
            used++
            return index.groups
        }
    }

    @JvmStatic
    fun finish() {
        val elapsed = synchronized(this) {
            if (!active) return
            active = false
            ready.clear()
            requested.clear()
            if (loading) "still running" else "$workerMillis ms"
        }
        StartupContent.finish()
        logger.info("[GTI startup] EarlyCacheLoader prepared {} indexes, used {}, worker {}", prepared, used, elapsed)
    }
}
