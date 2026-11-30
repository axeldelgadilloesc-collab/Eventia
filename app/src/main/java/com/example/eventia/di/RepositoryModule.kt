package com.example.eventia.di

import com.example.eventia.data.location.FusedLocationProvider
import com.example.eventia.data.location.LocationProvider
import com.example.eventia.data.network.ConnectivityObserver
import com.example.eventia.data.network.NetworkConnectivityObserver
import com.example.eventia.data.repository.AuthRepositoryImpl
import com.example.eventia.data.repository.EventRepositoryImpl
import com.example.eventia.data.repository.VenueRepositoryImpl
import com.example.eventia.domain.repository.AuthRepository
import com.example.eventia.domain.repository.EventRepository
import com.example.eventia.domain.repository.VenueRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindEventRepository(
        impl: EventRepositoryImpl
    ): EventRepository

    @Binds
    @Singleton
    abstract fun bindVenueRepository(
        impl: VenueRepositoryImpl
    ): VenueRepository

    @Binds
    @Singleton
    abstract fun bindConnectivityObserver(
        impl: NetworkConnectivityObserver
    ): ConnectivityObserver

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindLocationProvider(
        impl: FusedLocationProvider
    ): LocationProvider
}
