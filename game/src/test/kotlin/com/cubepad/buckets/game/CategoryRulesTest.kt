package com.cubepad.buckets.game

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CategoryRulesTest {

    private val defaults = DefaultCategories.all

    @Test
    fun `slug matches the RN implementation`() {
        assertThat(CategoryRules.slug("Pickup Games")).isEqualTo("pickup-games")
        assertThat(CategoryRules.slug("  3v3   Run! ")).isEqualTo("-3v3-run-")
        assertThat(CategoryRules.slug("Café Ball")).isEqualTo("caf-ball")
    }

    @Test
    fun `unique id avoids duplicates and empty ids (B4)`() {
        assertThat(CategoryRules.uniqueId("League", defaults.map { it.id })).isEqualTo("league-2")
        assertThat(CategoryRules.uniqueId("League", listOf("league", "league-2"))).isEqualTo("league-3")
        assertThat(CategoryRules.uniqueId("🏀", emptyList())).isEqualTo("category")
        assertThat(CategoryRules.uniqueId("Summer", defaults.map { it.id })).isEqualTo("summer")
    }

    @Test
    fun `add prepends, trims, limits to 22 chars and defaults the description`() {
        val result = CategoryRules.add(defaults, "  Summer Night League Finals  ", "  ")!!
        assertThat(result).hasSize(5)
        val added = result.first()
        assertThat(added.name).isEqualTo("Summer Night League Fi")
        assertThat(added.description).isEqualTo("Custom category")
        assertThat(added.id).isEqualTo("summer-night-league-fi")
    }

    @Test
    fun `add and update with a blank name are no-ops`() {
        assertThat(CategoryRules.add(defaults, "   ", "x")).isNull()
        assertThat(CategoryRules.update(defaults, "league", " ", "x")).isNull()
    }

    @Test
    fun `update keeps the id`() {
        val result = CategoryRules.update(defaults, "league", "Rec League", "Thursdays")!!
        assertThat(result.first { it.id == "league" })
            .isEqualTo(GameCategory("league", "Rec League", "Thursdays"))
        assertThat(result.map { it.id }).isEqualTo(defaults.map { it.id })
    }

    @Test
    fun `replacement prefers the chosen category, then the first other, then pickup`() {
        assertThat(CategoryRules.replacementFor(defaults, "duel", "league").id).isEqualTo("league")
        assertThat(CategoryRules.replacementFor(defaults, "pickup", null).id).isEqualTo("tournament")
        assertThat(CategoryRules.replacementFor(defaults, "duel", "duel").id).isEqualTo("pickup")
        val single = listOf(GameCategory("solo", "Solo", ""))
        assertThat(CategoryRules.replacementFor(single, "solo", null)).isEqualTo(DefaultCategories.fallback)
        assertThat(CategoryRules.defaultReplacementId(single, "solo")).isNull()
    }

    @Test
    fun `save target is pickup when present, otherwise the first category`() {
        assertThat(CategoryRules.saveTarget(defaults).id).isEqualTo("pickup")
        val custom = listOf(GameCategory("summer", "Summer", ""), GameCategory("league", "League", ""))
        assertThat(CategoryRules.saveTarget(custom).id).isEqualTo("summer")
        assertThat(CategoryRules.saveTarget(emptyList())).isEqualTo(DefaultCategories.fallback)
    }

    @Test
    fun `empty stored list falls back to the defaults`() {
        assertThat(CategoryRules.effective(emptyList())).isEqualTo(defaults)
        val one = listOf(GameCategory("x", "X", ""))
        assertThat(CategoryRules.effective(one)).isEqualTo(one)
    }
}
