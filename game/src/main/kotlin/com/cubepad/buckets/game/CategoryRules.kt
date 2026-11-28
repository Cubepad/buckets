package com.cubepad.buckets.game

/** Category add / edit / delete rules from `app/(tabs)/categories.tsx`. */
object CategoryRules {
    // Unicode whitespace without the (?U) flag: Android's ICU regex engine rejects (?U) (it crashed History and
    // Categories on devices), while \p{Z} works on both ICU and the JVM.
    private val whitespace = Regex("[\\s\\p{Z}]+")
    private val invalidSlugChars = Regex("[^a-z0-9-]+")

    /** Same as the RN slug: lowercase, whitespace → "-", strip everything except a-z, 0-9 and "-". */
    fun slug(name: String): String = name.lowercase().replace(whitespace, "-").replace(invalidSlugChars, "")

    /**
     * Slug made unique among [existingIds] (B4). An empty slug (e.g. only emoji) becomes "category",
     * and collisions get "-2", "-3", ….
     */
    fun uniqueId(name: String, existingIds: Collection<String>): String {
        val base = slug(name).ifEmpty { "category" }
        if (base !in existingIds) return base
        var n = 2
        while ("$base-$n" in existingIds) n++
        return "$base-$n"
    }

    fun normalizeName(draft: String): String = draft.trim().take(GameRules.MAX_CATEGORY_NAME_LENGTH)

    fun normalizeDescription(draft: String): String = draft.trim().ifEmpty { DefaultCategories.CUSTOM_DESCRIPTION }

    /** Stored list, or the defaults when nothing is stored / everything was deleted (`loadCategories`). */
    fun effective(stored: List<GameCategory>): List<GameCategory> = stored.ifEmpty { DefaultCategories.all }

    /** Returns the new list with the category prepended, or null when the name is blank (no-op in RN). */
    fun add(categories: List<GameCategory>, name: String, description: String): List<GameCategory>? {
        val cleanName = normalizeName(name)
        if (cleanName.isEmpty()) return null
        val category = GameCategory(
            id = uniqueId(cleanName, categories.map { it.id }),
            name = cleanName,
            description = normalizeDescription(description),
        )
        return listOf(category) + categories
    }

    /** Rename / re-describe. The ID never changes. Returns null when the name is blank. */
    fun update(categories: List<GameCategory>, id: String, name: String, description: String): List<GameCategory>? {
        val cleanName = normalizeName(name)
        if (cleanName.isEmpty()) return null
        return categories.map {
            if (it.id == id) it.copy(name = cleanName, description = normalizeDescription(description)) else it
        }
    }

    fun remove(categories: List<GameCategory>, id: String): List<GameCategory> = categories.filterNot { it.id == id }

    /** Pre-selected target in the "Move saved games?" dialog: the first other category. */
    fun defaultReplacementId(categories: List<GameCategory>, deletingId: String): String? =
        categories.firstOrNull { it.id != deletingId }?.id

    /** Where games of a deleted category go: chosen → first other → "Pickup Games" default. */
    fun replacementFor(categories: List<GameCategory>, deletingId: String, chosenId: String?): GameCategory =
        categories.firstOrNull { it.id == chosenId && it.id != deletingId }
            ?: categories.firstOrNull { it.id != deletingId }
            ?: DefaultCategories.fallback

    /**
     * Category used when saving from the scoreboard. There is no picker (B7, kept): it's "pickup" if it
     * exists, otherwise the first category.
     */
    fun saveTarget(categories: List<GameCategory>, preferredId: String = DefaultCategories.FALLBACK_ID): GameCategory =
        categories.firstOrNull { it.id == preferredId } ?: categories.firstOrNull() ?: DefaultCategories.fallback
}
