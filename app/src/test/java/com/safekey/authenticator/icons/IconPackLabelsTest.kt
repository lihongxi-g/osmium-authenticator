package com.safekey.authenticator.icons

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class IconPackLabelsTest {

    private fun pack(uuid: String, name: String) = InstalledIconPack(
        uuid = uuid,
        name = name,
        version = 1,
        directory = File("icons/$uuid"),
        icons = emptyList()
    )

    @Test
    fun `unique names are left alone`() {
        val names = iconPackDisplayNames(
            listOf(
                pack("11111111-1111-1111-1111-111111111111", "Aegis Icons"),
                pack("22222222-2222-2222-2222-222222222222", "Simple Icons")
            )
        )
        assertEquals("Aegis Icons", names["11111111-1111-1111-1111-111111111111"])
        assertEquals("Simple Icons", names["22222222-2222-2222-2222-222222222222"])
    }

    @Test
    fun `same name gets a short uuid on every pack`() {
        val names = iconPackDisplayNames(
            listOf(
                pack("11111111-1111-1111-1111-111111111111", "Aegis Icons"),
                pack("22222222-2222-2222-2222-222222222222", "Aegis Icons")
            )
        )
        assertEquals("Aegis Icons (111111)", names["11111111-1111-1111-1111-111111111111"])
        assertEquals("Aegis Icons (222222)", names["22222222-2222-2222-2222-222222222222"])
    }

    @Test
    fun `duplicate detection ignores case and surrounding spaces`() {
        val names = iconPackDisplayNames(
            listOf(
                pack("11111111-1111-1111-1111-111111111111", " Aegis Icons "),
                pack("22222222-2222-2222-2222-222222222222", "aegis icons")
            )
        )
        assertEquals("Aegis Icons (111111)", names["11111111-1111-1111-1111-111111111111"])
        assertEquals("aegis icons (222222)", names["22222222-2222-2222-2222-222222222222"])
    }
}
