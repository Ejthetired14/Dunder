package com.agoria.app.ui.office.world

import kotlin.random.Random

/**
 * What a custom agent looks like. Stored on `AgentEntity.look` as eleven dot-separated indices
 * (see [encode]); an empty string means "use the classic sprite picked by `avatarIndex`".
 *
 * Every field is an index into a palette or a style list below, so a look is tiny, survives backup
 * and restore as plain text, and can never hold an invalid colour. [parse] clamps anything out of range.
 *
 * Pure Kotlin on purpose (no Android imports) so it can be unit tested on the JVM.
 */
data class AgentLook(
    val skin: Int = 1,
    val hairStyle: Int = 0,
    val hairColor: Int = 0,
    val top: Int = 0,
    val topColor: Int = 0,
    val accent: Int = 0,
    val bottom: Int = 0,
    val bottomColor: Int = 0,
    val shoes: Int = 0,
    val facial: Int = 0,
    val glasses: Int = 0,
) {
    /** True when the outfit is a dress, which replaces the bottoms. */
    val isDress: Boolean get() = top == DRESS

    fun encode(): String =
        "$skin.$hairStyle.$hairColor.$top.$topColor.$accent.$bottom.$bottomColor.$shoes.$facial.$glasses"

    companion object {
        const val DRESS = 5

        private fun rgb(v: Int): Int = v or (0xFF shl 24)

        val SKIN = intArrayOf(
            rgb(0xFFE0C4), rgb(0xF6CFAE), rgb(0xE8B88C), rgb(0xD09A6A),
            rgb(0xB27A4C), rgb(0x8C5A38), rgb(0x6B4129), rgb(0x4A2C1C),
        )
        val HAIR = intArrayOf(
            rgb(0x2C221E), rgb(0x4A2F20), rgb(0x6A4529), rgb(0x8A5530),
            rgb(0x9A3A22), rgb(0xC86A2A), rgb(0xD9B86A), rgb(0xF0E2A8),
            rgb(0xB4B4BA), rgb(0xE8E8EC), rgb(0x3F6FD0), rgb(0xE070A8),
        )
        val TOP = intArrayOf(
            rgb(0x3B4F8F), rgb(0x4C7BD0), rgb(0x8CB8E0), rgb(0x2FA39A),
            rgb(0x3C8F5A), rgb(0x7A8A3A), rgb(0xE6C240), rgb(0xDE7B2C),
            rgb(0xC0392B), rgb(0x7E2A3A), rgb(0x7B4FA8), rgb(0xE88AB4),
            rgb(0xEDEDF0), rgb(0x8A8F9C), rgb(0x3A3A44), rgb(0x22222A),
        )
        val ACCENT = intArrayOf(
            rgb(0xB02A2A), rgb(0xF2C84A), rgb(0x2F5FB0), rgb(0xF0F0F0),
            rgb(0x26262E), rgb(0x3C8F5A), rgb(0xE07A2C), rgb(0x7B4FA8),
        )
        val BOTTOM = intArrayOf(
            rgb(0x3A3A46), rgb(0x2E3A5C), rgb(0x4A6FA0), rgb(0xBFA882),
            rgb(0x6E5236), rgb(0x8A8F9C), rgb(0x22222A), rgb(0x6E2A38),
        )
        val SHOES = intArrayOf(rgb(0x3C3436), rgb(0x6E462D), rgb(0xEBEBEB), rgb(0xAA3232))

        val HAIR_STYLES = listOf("Short", "Buzz", "Messy", "Long", "Bob", "Ponytail", "Afro", "Bald")
        val TOP_STYLES = listOf("Shirt & tie", "T-shirt", "Suit", "Hoodie", "Cardigan", "Dress")
        val BOTTOM_STYLES = listOf("Trousers", "Skirt", "Shorts")
        val FACIAL_STYLES = listOf("None", "Moustache", "Beard")
        val GLASSES_STYLES = listOf("None", "Glasses")

        /** Number of choices per field, in [encode] order. */
        private val LIMITS = intArrayOf(
            SKIN.size, HAIR_STYLES.size, HAIR.size, TOP_STYLES.size, TOP.size, ACCENT.size,
            BOTTOM_STYLES.size, BOTTOM.size, SHOES.size, FACIAL_STYLES.size, GLASSES_STYLES.size,
        )

        /** Reads a string made by [encode]. Returns null for anything that is not eleven numbers. */
        fun parse(s: String): AgentLook? {
            if (s.isEmpty()) return null
            val parts = s.split('.')
            if (parts.size != LIMITS.size) return null
            val v = IntArray(LIMITS.size)
            for (i in parts.indices) {
                val n = parts[i].toIntOrNull() ?: return null
                v[i] = n.coerceIn(0, LIMITS[i] - 1)
            }
            return AgentLook(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10])
        }

        fun random(rng: Random = Random.Default): AgentLook {
            val hairStyle = rng.nextInt(HAIR_STYLES.size)
            return AgentLook(
                skin = rng.nextInt(SKIN.size),
                hairStyle = hairStyle,
                // Mostly natural hair colours; the last two (blue, pink) stay rare.
                hairColor = if (rng.nextInt(12) == 0) rng.nextInt(HAIR.size) else rng.nextInt(10),
                top = rng.nextInt(TOP_STYLES.size),
                topColor = rng.nextInt(TOP.size),
                accent = rng.nextInt(ACCENT.size),
                bottom = rng.nextInt(BOTTOM_STYLES.size),
                bottomColor = rng.nextInt(BOTTOM.size),
                shoes = rng.nextInt(SHOES.size),
                facial = if (rng.nextInt(4) == 0) 1 + rng.nextInt(2) else 0,
                glasses = if (rng.nextInt(4) == 0) 1 else 0,
            )
        }

        /**
         * A starting point that roughly resembles each of the eight classic sprites, so the first
         * time someone customizes a classic agent they begin from something close. Approximate on
         * purpose: the classic sheet is hand-drawn and is not built from these parts.
         */
        fun preset(avatarIndex: Int): AgentLook = when (avatarIndex.coerceIn(0, 7)) {
            0 -> AgentLook(skin = 1, hairStyle = 0, hairColor = 0, top = 2, topColor = 14, accent = 0, bottomColor = 0)
            1 -> AgentLook(skin = 1, hairStyle = 3, hairColor = 3, top = 4, topColor = 14, accent = 3, bottomColor = 0)
            2 -> AgentLook(skin = 1, hairStyle = 2, hairColor = 2, top = 0, topColor = 2, accent = 0, bottomColor = 1)
            3 -> AgentLook(skin = 2, hairStyle = 0, hairColor = 1, top = 3, topColor = 5, accent = 3, bottomColor = 2)
            4 -> AgentLook(skin = 0, hairStyle = 4, hairColor = 6, top = DRESS, topColor = 10, accent = 3)
            5 -> AgentLook(skin = 2, hairStyle = 7, hairColor = 1, top = 2, topColor = 14, accent = 1, bottomColor = 6)
            6 -> AgentLook(skin = 1, hairStyle = 1, hairColor = 8, top = 0, topColor = 12, accent = 2, bottomColor = 1)
            else -> AgentLook(skin = 6, hairStyle = 1, hairColor = 0, top = 4, topColor = 5, accent = 4, bottomColor = 0)
        }
    }
}
