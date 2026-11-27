package com.cubepad.buckets.game

import kotlin.random.Random

/** Creates IDs shaped like the RN app's `${Date.now()}-${Math.random().toString(16).slice(2)}`. */
fun interface IdGenerator {
    fun newId(nowEpochMs: Long): String
}

class RandomIdGenerator(private val random: Random = Random.Default) : IdGenerator {
    override fun newId(nowEpochMs: Long): String {
        val hex = random.nextLong(0, Long.MAX_VALUE).toString(16).padStart(HEX_LENGTH, '0').takeLast(HEX_LENGTH)
        return "$nowEpochMs-$hex"
    }

    private companion object {
        const val HEX_LENGTH = 13
    }
}

/** Epoch-millis prefix of an RN-style ID, or null if the ID doesn't start with a plausible timestamp. */
fun epochMsFromId(id: String): Long? {
    val prefix = id.substringBefore('-', missingDelimiterValue = "")
    val value = prefix.toLongOrNull() ?: return null
    // 2001-09-09 .. 2286-11-20: anything outside is not a Date.now() value.
    return value.takeIf { it in 1_000_000_000_000L..9_999_999_999_999L }
}
