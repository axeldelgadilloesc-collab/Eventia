package com.example.eventia.di

import android.content.Context
import androidx.room3.Room.databaseBuilder
import com.example.eventia.data.local.EventiaDatabase
import com.example.eventia.data.local.dao.CatalogCacheDao
import com.example.eventia.data.local.dao.FavoriteEventDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideEventiaDatabase(@ApplicationContext context: Context): EventiaDatabase {
        return databaseBuilder<EventiaDatabase>(
            context = context,
            name = EventiaDatabase.DB_NAME
        ).build()
    }

    @Provides
    fun provideFavoriteEventDao(database: EventiaDatabase): FavoriteEventDao {
        return database.favoriteEventDao()
    }

    @Provides
    fun provideCatalogCacheDao(database: EventiaDatabase): CatalogCacheDao {
        return database.catalogCacheDao()
    }
}
