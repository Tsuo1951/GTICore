package com.tsuo1951.gtilib.resource

import net.minecraftforge.fml.loading.FMLEnvironment
import org.apache.logging.log4j.LogManager
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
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

/** A disposable, versioned index of names. Content caching is handled separately. */
internal class ResourceCache private constructor(
    internal val stamp: ResourceFingerprint?,
    private val groups: MutableMap<String, List<String>>,
    private val restored: Boolean = false,
) {
    @Synchronized
    fun get(key: String): List<String>? {
        groups[key]?.let { return it }
        val rootEnd = key.indexOf('/', key.indexOf('/') + 1) + 1
        var slash = key.lastIndexOf('/')
        while (slash >= rootEnd) {
            val parent = key.substring(0, slash)
            val paths = groups[parent]
            if (paths != null) {
                val directory = key.substring(rootEnd)
                // Files.find also returns a regular file when it is the starting point.
                val children = trees.getOrPut(parent) { ResourceTree(paths) }.under(directory)
                return if (children.isEmpty() && directory in paths) listOf(directory) else children
            }
            slash = key.lastIndexOf('/', slash - 1)
        }
        return null
    }

    private val trees = HashMap<String, ResourceTree>()

    @Synchronized
    fun put(key: String, paths: List<String>) {
        trees.remove(key)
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

    private fun saveSnapshot() {
        val target = stamp ?: return
        try {
            val snapshot = synchronized(this) { HashMap(groups) }
            write(target, snapshot)
        } catch (e: Exception) {
            logger.debug("Could not save resource index for {}", target.archive, e)
        }
    }

    companion object {
        private const val MAGIC = 0x47544902
        private const val MAX_GROUPS = 8192
        private const val MAX_FILES = 250000
        private const val MAX_BYTES = 16L * 1024 * 1024
        private val logger = LogManager.getLogger("GTILib")
        private val hits = AtomicInteger()
        private val misses = AtomicInteger()
        private val dirty = LinkedHashSet<ResourceCache>()
        private var scheduled: ScheduledFuture<*>? = null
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
                logger.debug("Could not schedule resource index writes", e)
            }
        }

        fun submitContentWrite(task: Runnable) {
            try {
                writer.execute(task)
            } catch (e: RuntimeException) {
                logger.debug("Could not schedule content snapshot", e)
            }
        }

        private fun flush() {
            val batch = synchronized(this) {
                scheduled = null
                dirty.toList().also { dirty.clear() }
            }
            // Never hold the queue lock during a pack snapshot or disk access.
            for (cache in batch) cache.saveSnapshot()
        }

        @JvmStatic
        @Synchronized
        fun onTitleScreen() {
            reachedMenu = true
            logger.info("Resource indexes at title screen: {} loaded from disk, {} cold", hits.get(), misses.get())
            if (dirty.isNotEmpty() && scheduled?.cancel(false) == true) schedule(0L)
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
                    val groups = EarlyCacheLoader.take(stamp) ?: read(stamp, kind)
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
            return decode(Files.newInputStream(file), kind, stamp)?.groups
        }

        // A speculative read has no trusted source path yet. Check its header at handoff instead.
        fun decode(
            stream: InputStream,
            kind: String,
            stamp: ResourceFingerprint? = null,
            entryLimit: Int = MAX_FILES + MAX_GROUPS,
        ): SavedIndex? {
            val crc = CRC32()
            DataInputStream(CheckedInputStream(stream.buffered(), crc)).use { input ->
                if (input.readInt() != MAGIC || input.readUTF() != kind) return null
                val archive = input.readUTF()
                val length = input.readLong()
                val modified = input.readLong()
                val identity = input.readUTF()
                val count = input.readInt()
                if (count !in 0..MAX_GROUPS || count > entryLimit) return null
                val index = SavedIndex(kind, archive, length, modified, identity, HashMap(count))
                if (stamp != null && !index.matches(stamp)) return null
                val groups = index.groups
                var characters = minOf(MAX_BYTES, entryLimit.toLong() * 128)
                var remaining = minOf(MAX_FILES, entryLimit - count)
                repeat(count) {
                    val key = input.readUTF()
                    characters -= key.length.toLong()
                    if (characters < 0) return null
                    if (!ResourceCatalog.isValidPath(key) || groups.containsKey(key)) return null
                    val parts = key.split('/', limit = 3)
                    val expectedParts = if (kind == "zip") 2 else 3
                    if (parts.size != expectedParts) return null
                    if (parts[0] != "assets" && parts[0] != "data") return null
                    if (kind != "zip" && kind != parts[0]) return null
                    val directory = parts.getOrNull(2)
                    val prefix = directory?.let { "$it/" }
                    val size = input.readInt()
                    if (size !in 0..remaining) return null
                    remaining -= size
                    val paths = ArrayList<String>(size)
                    repeat(size) {
                        val path = ResourceTree.read(input, paths.lastOrNull().orEmpty())
                        characters -= path.length.toLong()
                        if (characters < 0) return null
                        if (!ResourceCatalog.isValidPath(path)) return null
                        if (prefix != null && path != directory && !path.startsWith(prefix)) return null
                        if (kind == "zip" && paths.isNotEmpty() && path < paths.last()) return null
                        paths.add(path)
                    }
                    groups[key] = paths
                }
                val expected = crc.value
                if (input.readLong() != expected || input.read() != -1) return null
                return index
            }
        }

        private fun write(stamp: ResourceFingerprint, groups: Map<String, List<String>>) {
            if (groups.size > MAX_GROUPS || groups.values.sumOf { it.size.toLong() } > MAX_FILES.toLong()) return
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
                    output.writeUTF(stamp.identity)
                    output.writeInt(groups.size)
                    for ((key, names) in groups) {
                        output.writeUTF(key)
                        output.writeInt(names.size)
                        ResourceTree.write(output, names)
                        if (output.size().toLong() > MAX_BYTES) return
                    }
                    output.writeLong(crc.value)
                }
                if (stamp.stillCurrent() && Files.size(temp) <= MAX_BYTES) {
                    Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                }
            } finally {
                Files.deleteIfExists(temp)
            }
        }
    }
}

internal class SavedIndex(
    private val kind: String,
    private val archive: String,
    private val length: Long,
    private val modified: Long,
    private val identity: String,
    val groups: MutableMap<String, List<String>>,
) {
    fun matches(stamp: ResourceFingerprint): Boolean =
        kind == stamp.kind && archive == stamp.archive.toString() && length == stamp.size && modified == stamp.modified && identity == stamp.identity
}
