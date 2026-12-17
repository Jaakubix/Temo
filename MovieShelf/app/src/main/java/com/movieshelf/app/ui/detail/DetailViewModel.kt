package com.movieshelf.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movieshelf.app.data.model.ShelfMovie
import com.movieshelf.app.data.repository.ShelfRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Logika ekranu szczegółów jednego filmu */
class DetailViewModel(
    private val movieId: Long,
    private val shelfRepository: ShelfRepository
) : ViewModel() {

    /** Film z bazy na żywo: po kliknięciu przycisku ekran sam się odświeża */
    val movie: StateFlow<ShelfMovie?> = shelfRepository.observeById(movieId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** KROK 4: przycisk „Oznacz jako obejrzany” */
    fun markWatched() {
        viewModelScope.launch { shelfRepository.markWatched(movieId) }
    }

    /** KROK 4: przycisk ulubionych */
    fun toggleFavorite() {
        viewModelScope.launch { shelfRepository.toggleFavorite(movieId) }
    }
}
