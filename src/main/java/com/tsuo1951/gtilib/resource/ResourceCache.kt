package com.tsuo1951.gtilib.resource

import net.minecraftforge.fml.loading.FMLEnvironment
import org.apache.logging.log4j.LogManager
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.ThreadFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.CRC32
import java.util.zip.CheckedInputStream
import java.util.zip.CheckedOutputStream

/** A disposable, versioned index of names. Contents always come from the current pack. */
internal class ResourceCache private constructor(
    private val stamp: ResourceFingerprint?,
    private val groups: MutableMap<String, List<String>>,
    private val restored: Boolean = false,
) {
    @Synchronized
    fun get(key: String): List<String>? = groups[key]

    @Synchronized
    fun put(key: String, paths: List<String>) {
        if (groups[key] == paths) return
        groups[key] = paths
        scheduleWrite()
    }

    // A ZIP snapshot covers the entire archive. Publish all namespaces together.
    fun restoreZip(): Map<String, List<String>>? = groups.takeIf { restored }

    @Synchronized
    fun storeZip(assets: Map<String, List<String>>, data: Map<String, List<String>>) {
        for ((namespace, paths) in assets) groups["assets/$namespace"] = paths
        for ((namespace, paths) in data) groups["data/$namespace"] = paths
        scheduleWrite()
    }

    private fun scheduleWrite() {
        if (stamp != null) enqueue(this)
    }

    private fun saveSnapshot(): Boolean {
        val target = stamp ?: return false
        return try {
            val snapshot = synchronized(this) { HashMap(groups) }
            write(target, snapshot)
        } catch (e: Exception) {
            logger.debug("Could not save resource index for {}", target.archive, e)
            false
        }
    }

    companion object {
        private const val MAGIC = 0x47544901
        private const val MAX_GROUPS = 8192
        private const val MAX_FILES = 250000
        private const val MAX_BYTES = 16L * 1024 * 1024
        private val logger = LogManager.getLogger("GTILib")
        private val hits = AtomicInteger()
        private val misses = AtomicInteger()
        private val dirty = LinkedHashSet<ResourceCache>()
        private var scheduled: ScheduledFuture<*>? = null
        private var writing = false
        private var reachedMenu = false
        private val writer by lazy {
            val factory = ThreadFactory { task ->
                Thread(task, "GTILib resource index writer").apply {
                    isDaemon = true
                    priority = Thread.MIN_PRIORITY
                }
            }
            ScheduledThreadPoolExecutor(1, factory).apply {
                removeOnCancelPolicy = true
                setKeepAliveTime(15, TimeUnit.SECONDS)
                allowCoreThreadTimeOut(true)
            }
        }

        // Defer startup writes until the menu. Quick Play can skip that screen entirely.
        @Synchronized
        private fun enqueue(cache: ResourceCache) {
            dirty.add(cache)
            if (scheduled == null) schedule(if (!reachedMenu && FMLEnvironment.dist.isClient) 180L else 5L)
        }

        private fun schedule(seconds: Long) {
            try {
                scheduled = writer.schedule(Runnable { flush() }, seconds, TimeUnit.SECONDS)
            } catch (e: RuntimeException) {
                scheduled = null
                dirty.clear()
                logger.warn("Could not schedule resource index writes", e)
            }
        }

        private fun flush() {
            val batch = synchronized(this) {
                scheduled = null
                writing = true
                dirty.toList().also { dirty.clear() }
            }
            // Never hold the queue lock during a pack snapshot or disk access.
            val start = System.nanoTime()
            val saved = batch.count { it.saveSnapshot() }
            val elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
            synchronized(this) {
                writing = false
                logger.info(
                    "[GTI cache] Batch finished | saved={} | skipped/failed={} | pending={} | {} ms",
                    saved,
                    batch.size - saved,
                    dirty.size,
                    elapsed,
                )
            }
        }

        @JvmStatic
        fun onTitleScreen() = onStartupComplete("title")

        @JvmStatic
        @Synchronized
        fun onStartupComplete(milestone: String) {
            reachedMenu = true
            logger.info("[GTI cache] At {} | disk={} | cold={}", milestone, hits.get(), misses.get())
            if (dirty.isEmpty()) {
                if (!writing) logger.info("[GTI cache] No writes queued | pending=0")
            } else if (scheduled?.cancel(false) == true) {
                schedule(0L)
            }
        }

        fun open(source: Path, kind: String): ResourceCache {
            val stamp = try {
                ResourceFingerprint.capture(source, kind)
            } catch (e: Exception) {
                logger.debug("No disk cache for {}", source, e)
                null
            }
            if (stamp != null) {
                try {
                    val groups = read(stamp, kind)
                    if (groups != null) {
                        hits.incrementAndGet()
                        return ResourceCache(stamp, groups, restored = true)
                    }
                } catch (e: Exception) {
                    logger.debug("Ignoring unreadable resource index for {}", source, e)
                }
                misses.incrementAndGet()
            }
            return ResourceCache(stamp, HashMap())
        }

        private fun read(stamp: ResourceFingerprint, kind: String): MutableMap<String, List<String>>? {
            val file = stamp.destination
            if (!Files.isRegularFile(file) || Files.size(file) !in 1L..MAX_BYTES) return null
            val crc = CRC32()
            DataInputStream(CheckedInputStream(Files.newInputStream(file).buffered(), crc)).use { input ->
                if (input.readInt() != MAGIC || input.readUTF() != kind || input.readUTF() != stamp.archive.toString()) return null
                if (input.readLong() != stamp.size || input.readLong() != stamp.modified) return null
                val count = input.readInt()
                if (count !in 0..MAX_GROUPS) return null
                val groups = HashMap<String, List<String>>(count)
                var remaining = MAX_FILES
                repeat(count) {
                    val key = input.readUTF()
                    if (!ResourceCatalog.isValidPath(key) || groups.containsKey(key)) return null
                    val size = input.readInt()
                    if (size !in 0..remaining) return null
                    remaining -= size
                    // A single-component key is reserved for the root's namespaces.
                    // Existing directory-only indexes remain readable on the first upgrade.
                    if (kind != "zip" && key == kind) {
                        if (size !in 1..MAX_GROUPS) return null
                        val names = ArrayList<String>(size)
                        repeat(size) {
                            val name = input.readUTF()
                            if (!ResourceCatalog.validNamespace(name) || (names.isNotEmpty() && name <= names.last())) return null
                            names.add(name)
                        }
                        groups[key] = names
                        return@repeat
                    }
                    val parts = key.split('/', limit = 3)
                    if (parts.size != (if (kind == "zip") 2 else 3)) return null
                    if (parts[0] != "assets" && parts[0] != "data") return null
                    if (kind != "zip" && kind != parts[0]) return null
                    if (!ResourceCatalog.validNamespace(parts[1])) return null
                    val directory = parts.getOrNull(2)
                    val prefix = directory?.let { "$it/" }
                    val paths = ArrayList<String>(size)
                    repeat(size) {
                        val path = input.readUTF()
                        if (!ResourceCatalog.isValidPath(path)) return null
                        if (prefix != null && path != directory && !path.startsWith(prefix)) return null
                        if (kind == "zip" && paths.isNotEmpty() && path < paths.last()) return null
                        paths.add(path)
                    }
                    groups[key] = paths
                }
                val expected = crc.value
                if (input.readLong() != expected || input.read() != -1) return null
                return groups
            }
        }

        private fun write(stamp: ResourceFingerprint, groups: Map<String, List<String>>): Boolean {
            if (groups.size > MAX_GROUPS || groups.values.sumOf { it.size.toLong() } > MAX_FILES.toLong()) return false
            val file = stamp.destination
            Files.createDirectories(file.parent)
            val temp = Files.createTempFile(file.parent, "gti-", ".tmp")
            try {
                val crc = CRC32()
                DataOutputStream(CheckedOutputStream(Files.newOutputStream(temp).buffered(), crc)).use { output ->
                    output.writeInt(MAGIC)
                    output.writeUTF(stamp.kind)
                    output.writeUTF(stamp.archive.toString())
                    output.writeLong(stamp.size)
                    output.writeLong(stamp.modified)
                    output.writeInt(groups.size)
                    for ((key, names) in groups) {
                        output.writeUTF(key)
                        output.writeInt(names.size)
                        for (name in names) output.writeUTF(name)
                        if (output.size().toLong() > MAX_BYTES) return false
                    }
                    output.writeLong(crc.value)
                }
                if (stamp.stillCurrent() && Files.size(temp) <= MAX_BYTES) {
                    Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                    return true
                }
                return false
            } finally {
                Files.deleteIfExists(temp)
            }
        }
    }
}
