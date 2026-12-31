package com.tsuo1951.gtilib.resource

import com.tsuo1951.gtilib.resource.ResourceCatalog.Root.ASSETS
import com.tsuo1951.gtilib.resource.ResourceCatalog.Root.DATA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.util.jar.JarEntry
import java.util.jar.JarFile
import java.util.jar.JarOutputStream

class ResourceCatalogTest {
    @Test
    fun separatesRootsAndNamespacesAfterArchiveCloses() {
        val catalog = scan(
            "assets/gti/lang/en_us.json",
            "assets/minecraft/textures/block/a.png.mcmeta",
            "data/gti/tags/items/all.json",
            "META-INF/mods.toml",
            "pack.mcmeta",
        )
        assertEquals(setOf("gti", "minecraft"), catalog.namespaces(ASSETS))
        assertEquals(setOf("gti"), catalog.namespaces(DATA))
        assertTrue(catalog.contains(ASSETS, "minecraft", "textures/block/a.png.mcmeta"))
        assertTrue(catalog.contains(DATA, "gti", "tags/items/all.json"))
        assertFalse(catalog.contains(ASSETS, "gti", "tags/items/all.json"))
        assertFalse(catalog.contains(DATA, "minecraft", "tags/items/all.json"))
    }

    @Test
    fun listsOnlyDescendantsInSortedOrder() {
        val catalog = scan(
            "assets/gti/models/z.json",
            "assets/gti/models_extra/other.json",
            "assets/gti/models/item/a.json",
            "assets/gti/models.json",
            "assets/gti/models/",
        )
        fun list(directory: String) = buildList<String> {
            catalog.forEachUnder(ASSETS, "gti", directory, ::add)
        }

        assertEquals(listOf("models/item/a.json", "models/z.json"), list("models"))
        assertEquals(list("models"), list("models/"))
        assertEquals(4, list("").size)
        assertTrue(list("unknown").isEmpty())
    }

    @Test
    fun ignoresInvalidEntriesWithoutNormalizingThem() {
        val catalog = scan(
            "assets//empty.json",
            "assets/bad!",
            "assets/Bad/path",
            "assets/gti/../outside",
            "assets/gti/a/./file",
            "assets/gti/a//file",
            "assets/gti/Bad.png",
            "assets/gti/empty/",
            "data/../file",
        )
        assertTrue(catalog.namespaces(ASSETS).isEmpty())
        assertTrue(catalog.namespaces(DATA).isEmpty())
    }

    private fun scan(vararg names: String): ResourceCatalog {
        val file = Files.createTempFile("gtilib", ".jar")
        try {
            JarOutputStream(Files.newOutputStream(file)).use { jar ->
                for (name in names) {
                    jar.putNextEntry(JarEntry(name))
                    jar.closeEntry()
                }
            }
            return JarFile(file.toFile()).use { jar ->
                val catalog = ResourceCatalog.scan(jar)
                assertEquals(names.size, jar.size())
                catalog
            }
        } finally {
            Files.delete(file)
        }
    }
}
