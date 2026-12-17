package com.movieshelf.app.ui.shaker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.movieshelf.app.data.model.Movie
import com.movieshelf.app.data.repository.MovieRepository
import com.movieshelf.app.data.repository.ShelfRepository
import com.movieshelf.app.network.ApiResult
import com.movieshelf.app.sensors.ShakeDetector
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Stan UI Shakera — wynik losowania z TMDb */
sealed class ShakerUiState {
    data object Idle : ShakerUiState()
    data object Loading : ShakerUiState()
    data class Success(val movie: Movie) : ShakerUiState()
    data class Error(val message: String) : ShakerUiState()
    data object NoConnection : ShakerUiState()
}

/**
 * Movie Shaker — losowy film z TMDb + akcelerometr + dodanie na półkę.
 */
class ShakerViewModel(
    application: Application,
    private val movieRepository: MovieRepository,
    private val shelfRepository: ShelfRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<ShakerUiState>(ShakerUiState.Idle)
    val uiState: StateFlow<ShakerUiState> = _uiState.asStateFlow()

    /** Czy wylosowany film jest już dodany na półkę */
    private val _addedToShelf = MutableStateFlow(false)
    val addedToShelf: StateFlow<Boolean> = _addedToShelf.asStateFlow()

    /** Po dodaniu — nawigacja do szczegółów (opcjonalnie) */
    private val _addedMovieId = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val addedMovieId: SharedFlow<Long> = _addedMovieId.asSharedFlow()

    /** Sygnał dla ekranu, żeby pokazał animację */
    private val _shakeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val shakeEvents: SharedFlow<Unit> = _shakeEvents.asSharedFlow()

    /** Po wykryciu potrząśnięcia wysyła sygnał i losuje film */
    private val shakeDetector = ShakeDetector(application) {
        viewModelScope.launch {
            _shakeEvents.emit(Unit)
            shake()
        }
    }

    val accelerometerAvailable: Boolean
        get() = shakeDetector.isAvailable

    /** Włącza akcelerometr (wejście na ekran) */
    fun startListening() {
        shakeDetector.start()
    }

    /** Wyłącza akcelerometr (wyjście z ekranu), oszczędza baterię */
    fun stopListening() {
        shakeDetector.stop()
    }

    /** Losuje film z API TMDb */
    fun shake() {
        viewModelScope.launch {
            _addedToShelf.value = false
            _uiState.value = ShakerUiState.Loading
            when (val result = movieRepository.getRandomMovie()) {
                is ApiResult.Success -> _uiState.value = ShakerUiState.Success(result.data)
                is ApiResult.Error -> _uiState.value = ShakerUiState.Error(result.message)
                ApiResult.NoConnection -> _uiState.value = ShakerUiState.NoConnection
            }
        }
    }

    /** Zapisuje aktualnie wylosowany film do Room (Do obejrzenia) */
    fun addPickedToShelf() {
        val movie = (_uiState.value as? ShakerUiState.Success)?.movie ?: return
        viewModelScope.launch {
            val id = shelfRepository.addFromTmdb(movie)
            _addedToShelf.value = true
            _addedMovieId.emit(id)
        }
    }

    override fun onCleared() {
        shakeDetector.stop()
        super.onCleared()
    }
}
