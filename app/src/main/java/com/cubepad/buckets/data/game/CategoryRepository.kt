package com.cubepad.buckets.data.game

import com.cubepad.buckets.data.db.BucketsDao
import com.cubepad.buckets.data.db.toDomain
import com.cubepad.buckets.data.db.toEntities
import com.cubepad.buckets.game.CategoryRules
import com.cubepad.buckets.game.GameCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Game categories (the `@buckets/categories` key in the RN app). An empty table means "use the defaults".
 * Every change rewrites the list and cascades into games in one transaction.
 */
@Singleton
class CategoryRepository @Inject constructor(
    private val dao: BucketsDao,
) {
    private val mutex = Mutex()

    val categories: Flow<List<GameCategory>> =
        dao.observeCategories().map { rows -> CategoryRules.effective(rows.map { it.toDomain() }) }

    private suspend fun current(): List<GameCategory> = CategoryRules.effective(dao.getCategories().map { it.toDomain() })

    /** Returns false (nothing saved) when the name is blank. */
    suspend fun add(name: String, description: String): Boolean = mutex.withLock {
        val next = CategoryRules.add(current(), name, description) ?: return false
        dao.replaceCategories(next.toEntities())
        true
    }

    /** Rename / re-describe and update the category name shown on its games. */
    suspend fun update(id: String, name: String, description: String): Boolean = mutex.withLock {
        val next = CategoryRules.update(current(), id, name, description) ?: return false
        val newName = next.first { it.id == id }.name
        dao.replaceCategoriesAndRename(next.toEntities(), id, newName)
        true
    }

    /** Delete [id] and move its games to [replacementId] (or the default fallback). */
    suspend fun delete(id: String, replacementId: String?) = mutex.withLock {
        val categories = current()
        val replacement = CategoryRules.replacementFor(categories, id, replacementId)
        dao.replaceCategoriesAndReassign(
            categories = CategoryRules.remove(categories, id).toEntities(),
            fromId = id,
            toId = replacement.id,
            toName = replacement.name,
        )
    }
}
