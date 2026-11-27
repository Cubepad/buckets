package com.cubepad.buckets.game

import kotlinx.serialization.Serializable

/** The two sides of every Buckets game. Serialized as "A" / "B", same as the RN app. */
@Serializable
enum class Team {
    A,
    B,
    ;

    companion object {
        fun fromCode(code: String?): Team? = entries.firstOrNull { it.name == code }
    }
}
