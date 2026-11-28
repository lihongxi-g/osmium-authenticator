package com.safekey.authenticator.icons

import java.util.Locale

/**
 * Display names that stay unique when two installed packs share a name.
 *
 * The pack name is only a label; the UUID is the identity. Two unrelated
 * packs can both call themselves "Aegis Icons" (forks, yearly rebuilds, or a
 * personal pack), and both are allowed to coexist. In that case a short UUID
 * is appended so Settings rows and picker chips can be told apart. A pack
 * whose name is unique keeps the plain name.
 */
fun iconPackDisplayNames(packs: List<InstalledIconPack>): Map<String, String> {
    val counts = packs.groupingBy { it.name.trim().lowercase(Locale.ROOT) }.eachCount()
    return packs.associate { pack ->
        val key = pack.name.trim().lowercase(Locale.ROOT)
        val shared = (counts[key] ?: 0) > 1
        pack.uuid to if (shared) "${pack.name.trim()} (${pack.uuid.take(6)})" else pack.name
    }
}
