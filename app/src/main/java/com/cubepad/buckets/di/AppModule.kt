package com.cubepad.buckets.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.cubepad.buckets.core.DateLabelFormatter
import com.cubepad.buckets.core.TimeSource
import com.cubepad.buckets.data.db.BucketsDao
import com.cubepad.buckets.data.db.BucketsDatabase
import com.cubepad.buckets.game.IdGenerator
import com.cubepad.buckets.game.RandomIdGenerator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SettingsStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ActiveGameStore

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BucketsDatabase =
        Room.databaseBuilder(context, BucketsDatabase::class.java, BucketsDatabase.NAME).build()

    @Provides
    fun provideDao(database: BucketsDatabase): BucketsDao = database.dao()

    @Provides
    @Singleton
    @SettingsStore
    fun provideSettingsStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

    @Provides
    @Singleton
    @ActiveGameStore
    fun provideActiveGameStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("active_game") }
}

@Module
@InstallIn(SingletonComponent::class)
object CoreModule {
    @Provides
    fun provideTimeSource(): TimeSource = TimeSource.Wall

    @Provides
    fun provideDateLabelFormatter(): DateLabelFormatter = DateLabelFormatter.DeviceLocale

    @Provides
    @Singleton
    fun provideIdGenerator(): IdGenerator = RandomIdGenerator()
}
