package com.cubepad.buckets.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CategoryEntity::class, GameEntity::class, ScoreEventEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class BucketsDatabase : RoomDatabase() {
    abstract fun dao(): BucketsDao

    companion object {
        /** Must never be "RKStorage": that is the legacy AsyncStorage database we migrate from. */
        const val NAME = "buckets.db"
    }
}
