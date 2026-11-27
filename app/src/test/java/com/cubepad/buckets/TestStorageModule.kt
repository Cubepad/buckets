package com.cubepad.buckets

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.cubepad.buckets.data.db.BucketsDao
import com.cubepad.buckets.data.db.BucketsDatabase
import com.cubepad.buckets.di.ActiveGameStore
import com.cubepad.buckets.di.SettingsStore
import com.cubepad.buckets.di.StorageModule
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.io.File
import java.util.UUID
import javax.inject.Singleton

/** In-memory Room and throwaway DataStore files, so every UI test starts from a fresh install. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [StorageModule::class])
object TestStorageModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BucketsDatabase =
        Room.inMemoryDatabaseBuilder(context, BucketsDatabase::class.java).build()

    @Provides
    fun provideDao(database: BucketsDatabase): BucketsDao = database.dao()

    @Provides
    @Singleton
    @SettingsStore
    fun provideSettingsStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { File(context.cacheDir, "settings-${UUID.randomUUID()}.preferences_pb") }

    @Provides
    @Singleton
    @ActiveGameStore
    fun provideActiveGameStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { File(context.cacheDir, "game-${UUID.randomUUID()}.preferences_pb") }
}
