package com.movieshelf.app.ui.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movieshelf.app.data.model.MovieStatus
import com.movieshelf.app.data.model.ShelfMovie
import com.movieshelf.app.data.repository.ShelfRepository
import com.movieshelf.app.network.NetworkMonitor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * Globalny stan półki — obserwuje Room Flow.
 * Wszystkie ekrany widzą te same dane po Create/Update/Delete.
 */
class ShelfViewModel(
    shelfRepository: ShelfRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    /** KROK 3 (półka): aktualna lista wszystkich filmów z bazy */
    val movies: StateFlow<List<ShelfMovie>> = shelfRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Czy jest internet */
    val isOnline: StateFlow<Boolean> = networkMonitor.connectivityFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), networkMonitor.isOnline())

    /** Wybiera filmy do zakładki: 0 = Do obejrzenia, 1 = Obejrzane, 2 = Ulubione */
    fun filter(tabIndex: Int, all: List<ShelfMovie>): List<ShelfMovie> = when (tabIndex) {
        1 -> all.filter { it.status == MovieStatus.WATCHED }
        2 -> all.filter { it.isFavorite }
        else -> all.filter { it.status == MovieStatus.WATCHLIST }
    }
}
