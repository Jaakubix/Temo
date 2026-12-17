package com.movieshelf.app.di

import android.content.Context
import com.movieshelf.app.data.local.MovieDatabase
import com.movieshelf.app.data.repository.AuthRepository
import com.movieshelf.app.data.repository.MovieRepository
import com.movieshelf.app.data.repository.ShelfRepository
import com.movieshelf.app.network.NetworkMonitor
import com.movieshelf.app.sensors.LocationProvider

/**
 * Prosty kontener zależności (bez Hilt).
 * Tworzony raz w [com.movieshelf.app.MovieShelfApplication] —
 * wspólne repozytoria = wspólny globalny stan danych.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    // by lazy = obiekt powstaje dopiero przy pierwszym użyciu
    val networkMonitor: NetworkMonitor by lazy {
        NetworkMonitor(appContext)
    }

    private val database: MovieDatabase by lazy {
        MovieDatabase.getInstance(appContext)
    }

    /** Półka zapisana w telefonie (Room) */
    val shelfRepository: ShelfRepository by lazy {
        ShelfRepository(database.movieDao(), authRepository)
    }

    /** Filmy z internetu (TMDb) */
    val movieRepository: MovieRepository by lazy {
        MovieRepository(networkMonitor = networkMonitor)
    }

    /** Logowanie (Firebase) */
    val authRepository: AuthRepository by lazy {
        AuthRepository()
    }

    /** Lokalizacja (GPS) */
    val locationProvider: LocationProvider by lazy {
        LocationProvider(appContext)
    }
}
