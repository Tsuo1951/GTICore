package com.tsuo1951.gtilib.resource

import net.minecraft.server.packs.resources.IoSupplier
import org.apache.logging.log4j.LogManager
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.CRC32
import java.util.zip.CheckedInputStream
import java.util.zip.CheckedOutputStream

/** Only client assets opened through a pack listing participate. No direct lookup interception. */
internal object StartupContent {
    private const val MAGIC = 0x47545001
    private const val FILE = "startup.gtp"
    private const val MAX_ITEM = 32768
    private const val MAX_BYTES = 2 * 1024 * 1024
    private const val MAX_KEYS = 2048
    private const val MAX_KEY = 768
    private const val MAX_SNAPSHOT = 16L + MAX_BYTES + MAX_KEYS * (6 + MAX_KEY * 3)
    private val logger = LogManager.getLogger("GTILib")
    private val items = HashMap<String, ByteArray>()
    private val accessed = HashSet<String>()
    private var bytes = 0
    private var hits = 0
    private var restored = 0
    private var changed = false

    @Volatile
    private var active = false

    fun begin() {
        active = System.getProperty("gtilib.content", "true").toBoolean()
    }

    @JvmStatic
    fun accepts(path: String): Boolean =
        active && (path.endsWith(".mcmeta") ||
            (path.endsWith(".json") && (path.startsWith("models/") || path.startsWith("blockstates/"))))

    @JvmStatic
    fun wrap(
        pack: String?,
        namespace: String,
        path: String,
        source: IoSupplier<InputStream>,
    ): IoSupplier<InputStream> {
        if (pack == null || !accepts(path)) return source
        val key = "$pack/$namespace/$path"
        if (key.length > MAX_KEY) return source
        return object : IoSupplier<InputStream> {
            override fun get(): InputStream {
                if (!active) return source.get()
                val capture = synchronized(StartupContent) {
                    val item = items[key]
                    if (item != null) {
                        accessed.add(key)
                        hits++
                        return item.inputStream()
                    }
                    active && bytes < MAX_BYTES && items.size < MAX_KEYS
                }
                val stream = source.get()
                return if (capture) RecordingStream(stream, key) else stream
            }
        }
    }

    // Capture only sequential, complete reads. Never drain a partial or oversized stream.
    private class RecordingStream(private val source: InputStream, private val key: String) : InputStream() {
        private var buffer: ByteArrayOutputStream? = ByteArrayOutputStream(256)

        override fun read(): Int {
            val value = source.read()
            val out = buffer ?: return value
            when {
                value < 0 -> complete(out)
                out.size() >= MAX_ITEM -> buffer = null
                else -> out.write(value)
            }
            return value
        }

        override fun read(data: ByteArray, offset: Int, length: Int): Int {
            val count = source.read(data, offset, length)
            val out = buffer ?: return count
            when {
                count < 0 -> complete(out)
                count > MAX_ITEM - out.size() -> buffer = null
                else -> out.write(data, offset, count)
            }
            return count
        }

        private fun complete(out: ByteArrayOutputStream) {
            buffer = null
            if (out.size() > 0) record(key, out)
        }

        override fun available(): Int = source.available()

        override fun skip(n: Long): Long {
            buffer = null
            return source.skip(n)
        }

        override fun close() {
            buffer = null
            source.close()
        }
    }

    @Synchronized
    private fun record(key: String, out: ByteArrayOutputStream) {
        if (!active || items.containsKey(key) || items.size >= MAX_KEYS || bytes + out.size() > MAX_BYTES) return
        items[key] = out.toByteArray()
        bytes += out.size()
        accessed.add(key)
        changed = true
    }

    fun restore(directory: Path) {
        if (!active) return
        try {
            val file = directory.resolve(FILE)
            if (!Files.isRegularFile(file, NOFOLLOW_LINKS) || Files.size(file) !in 16L..MAX_SNAPSHOT) return
            val crc = CRC32()
            val batch = HashMap<String, ByteArray>()
            var remaining = MAX_BYTES
            DataInputStream(CheckedInputStream(Files.newInputStream(file, NOFOLLOW_LINKS).buffered(), crc)).use { input ->
                if (input.readInt() != MAGIC) return
                val count = input.readInt()
                if (count !in 0..MAX_KEYS) return
                repeat(count) {
                    val key = input.readUTF()
                    val size = input.readInt()
                    if (key.length !in 1..MAX_KEY || size !in 1..minOf(remaining, MAX_ITEM) || key in batch) return
                    val data = ByteArray(size)
                    input.readFully(data)
                    batch[key] = data
                    remaining -= size
                }
                val expected = crc.value
                if (input.readLong() != expected || input.read() != -1) return
            }
            // Merge only after validating the complete file. Live reads always win.
            synchronized(this) {
                if (!active) return
                for ((key, data) in batch) {
                    if (items.size >= MAX_KEYS || bytes + data.size > MAX_BYTES || key in items) continue
                    items[key] = data
                    bytes += data.size
                    restored++
                }
            }
        } catch (e: Exception) {
            logger.debug("Ignoring startup content snapshot", e)
        }
    }

    fun finish() {
        val snapshot = synchronized(this) {
            if (!active) return
            active = false
            val update = changed || items.size != accessed.size
            items.keys.retainAll(accessed)
            val copy = if (update) HashMap(items) else null
            items.clear()
            accessed.clear()
            copy
        }
        logger.info("[GTI startup] Content restored {}, hits {}, payload bytes {}", restored, hits, bytes)
        if (snapshot != null) ResourceCache.submitContentWrite(Runnable { save(snapshot) })
    }

    private fun save(snapshot: Map<String, ByteArray>) {
        try {
            val directory = Files.createDirectories(ResourceFingerprint.cacheDirectory())
            val temp = Files.createTempFile(directory, "payload-", ".tmp")
            try {
                val crc = CRC32()
                DataOutputStream(CheckedOutputStream(Files.newOutputStream(temp).buffered(), crc)).use { output ->
                    output.writeInt(MAGIC)
                    output.writeInt(snapshot.size)
                    for ((key, data) in snapshot) {
                        output.writeUTF(key)
                        output.writeInt(data.size)
                        output.write(data)
                    }
                    output.writeLong(crc.value)
                }
                Files.move(temp, directory.resolve(FILE), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } finally {
                Files.deleteIfExists(temp)
            }
        } catch (e: Exception) {
            logger.debug("Could not save startup content", e)
        }
    }
}
