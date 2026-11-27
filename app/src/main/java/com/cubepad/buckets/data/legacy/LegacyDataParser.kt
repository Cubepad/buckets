package com.cubepad.buckets.data.legacy

import com.cubepad.buckets.data.settings.AppSettings
import com.cubepad.buckets.data.settings.ThemeMode
import com.cubepad.buckets.game.DefaultCategories
import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.ScoreEvent
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.game.epochMsFromId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The AsyncStorage keys used by the RN app (see MIGRATION_PLAN.md §4). */
object LegacyKeys {
    const val SETTINGS = "@buckets/app-settings"
    const val HISTORY = "@buckets/history"
    const val CATEGORIES = "@buckets/categories"
    val ALL = listOf(SETTINGS, HISTORY, CATEGORIES)
}

/**
 * Lenient parser for the RN app's AsyncStorage JSON. Pure Kotlin (no Android), so it's unit tested on the JVM.
 *
 * Every field is optional and type-checked; a missing or wrong-typed field gets the fallback the RN UI used
 * when rendering. A malformed game or log entry is skipped on its own instead of dropping the whole list.
 */
class LegacyDataParser(
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    private val json = Json { isLenient = true }

    /** `@buckets/app-settings`: object merged over the defaults (`{...DEFAULT_APP_SETTINGS, ...parsed}`). */
    fun parseSettings(raw: String): AppSettings? {
        val obj = parse(raw) as? JsonObject ?: return null
        val d = AppSettings()
        return AppSettings(
            themeMode = obj.string("themeMode")?.let { ThemeMode.fromStorage(it) } ?: d.themeMode,
            hapticsEnabled = obj.bool("hapticsEnabled") ?: d.hapticsEnabled,
            soundEnabled = obj.bool("soundEnabled") ?: d.soundEnabled,
            vibrationEnabled = obj.bool("vibrationEnabled") ?: d.vibrationEnabled,
            autoStartTimerOnScore = obj.bool("autoStartTimerOnScore") ?: d.autoStartTimerOnScore,
            showLastScorerSummary = obj.bool("showLastScorerSummary") ?: d.showLastScorerSummary,
            showEditHints = obj.bool("showEditHints") ?: d.showEditHints,
            confirmDestructiveActions = obj.bool("confirmDestructiveActions") ?: d.confirmDestructiveActions,
            showScoreProgress = obj.bool("showScoreProgress") ?: d.showScoreProgress,
            showHistoryCategoryFilters = obj.bool("showHistoryCategoryFilters") ?: d.showHistoryCategoryFilters,
            teamAName = obj.string("teamAName")?.take(GameRules.MAX_TEAM_NAME_LENGTH) ?: d.teamAName,
            teamBName = obj.string("teamBName")?.take(GameRules.MAX_TEAM_NAME_LENGTH) ?: d.teamBName,
        )
    }

    /**
     * `@buckets/categories`: returns null for "not stored / empty / unusable" (the app then shows the defaults,
     * like `loadCategories`). Duplicate ids keep the first entry (what the RN `find` lookups resolved to).
     */
    fun parseCategories(raw: String): List<GameCategory>? {
        val array = parse(raw) as? JsonArray ?: return null
        val categories = array.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj.string("id") ?: return@mapNotNull null
            GameCategory(
                id = id,
                name = obj.string("name") ?: id,
                description = obj.string("description") ?: "",
            )
        }.distinctBy { it.id }
        return categories.ifEmpty { null }
    }

    /**
     * `@buckets/history`: newest-first array. [fallbackNowEpochMs] is only used for games whose creation time
     * cannot be recovered at all; their array order is preserved.
     */
    fun parseGames(raw: String, fallbackNowEpochMs: Long): List<SavedGame> {
        val array = parse(raw) as? JsonArray ?: return emptyList()
        return array.mapIndexedNotNull { index, element ->
            try {
                (element as? JsonObject)?.toGame(index, fallbackNowEpochMs)
            } catch (_: RuntimeException) {
                null
            }
        }
    }

    private fun JsonObject.toGame(index: Int, fallbackNowEpochMs: Long): SavedGame {
        val id = string("id")?.takeIf { it.isNotBlank() } ?: "legacy-$index"
        val dateLabel = string("date") ?: ""
        val scoreLog = (this["scoreLog"] as? JsonArray)
            ?.mapIndexedNotNull { i, e -> (e as? JsonObject)?.toEvent(id, i) }
            .orEmpty()
        val createdAt = epochMsFromId(id)
            ?: parseDateLabel(dateLabel)
            ?: scoreLog.firstNotNullOfOrNull { parseIso(it.timestamp) }
            ?: (fallbackNowEpochMs - index)
        return SavedGame(
            id = id,
            createdAtEpochMs = createdAt,
            dateLabel = dateLabel,
            duration = string("duration") ?: MISSING_DURATION,
            teamAName = GameRules.teamDisplayName(string("teamAName").orEmpty(), Team.A),
            teamBName = GameRules.teamDisplayName(string("teamBName").orEmpty(), Team.B),
            scoreA = int("scoreA")?.coerceAtLeast(0) ?: 0,
            scoreB = int("scoreB")?.coerceAtLeast(0) ?: 0,
            categoryId = string("categoryId") ?: DefaultCategories.FALLBACK_ID,
            categoryName = string("categoryName") ?: DefaultCategories.FALLBACK_NAME,
            scoreLog = scoreLog,
        )
    }

    private fun JsonObject.toEvent(gameId: String, index: Int): ScoreEvent? {
        val team = Team.fromCode(string("team")) ?: return null
        val points = int("points")?.takeIf { it > 0 } ?: return null
        return ScoreEvent(
            id = string("id") ?: "$gameId-event-$index",
            team = team,
            points = points,
            timestamp = string("timestamp") ?: "",
            elapsedSeconds = int("elapsedSeconds")?.coerceAtLeast(0),
        )
    }

    /** RN labels were `toLocaleDateString("en-US", {month: "short", day: "numeric", year: "numeric"})`. */
    private fun parseDateLabel(label: String): Long? = try {
        LocalDate.parse(label.trim(), LEGACY_DATE_FORMAT).atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
    } catch (_: RuntimeException) {
        null
    }

    private fun parseIso(value: String): Long? = try {
        Instant.parse(value).toEpochMilli()
    } catch (_: RuntimeException) {
        null
    }

    private fun parse(raw: String): JsonElement? = try {
        json.parseToJsonElement(raw)
    } catch (_: RuntimeException) {
        null
    }

    private fun JsonObject.primitive(key: String): JsonPrimitive? =
        (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }

    private fun JsonObject.string(key: String): String? = primitive(key)?.takeIf { it.isString }?.content

    private fun JsonObject.bool(key: String): Boolean? = primitive(key)?.takeUnless { it.isString }?.booleanOrNull

    /** JS numbers may be stored as 21, 21.0 or (defensively) "21". */
    private fun JsonObject.int(key: String): Int? {
        val p = primitive(key) ?: return null
        val number = p.longOrNull ?: p.doubleOrNull?.toLong() ?: p.content.trim().toLongOrNull() ?: return null
        return number.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
    }

    private companion object {
        /** Shown by the RN HistoryCard when a game had no duration. */
        const val MISSING_DURATION = "40:00"
        val LEGACY_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    }
}
