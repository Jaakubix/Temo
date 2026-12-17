package com.movieshelf.app.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movieshelf.app.data.model.MovieStatus
import com.movieshelf.app.data.model.ShelfMovie
import com.movieshelf.app.data.repository.ShelfRepository
import com.movieshelf.app.sensors.LocationProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Stany pobierania lokalizacji */
sealed class GpsUiState {
    data object Idle : GpsUiState()
    data object Loading : GpsUiState()
    data class Success(
        val lat: Double,
        val lng: Double,
        val label: String?
    ) : GpsUiState()

    data class Error(val message: String) : GpsUiState()
    data object NeedsPermission : GpsUiState()
}

/** Logika ekranu edycji: zapis, usuwanie i GPS */
class EditViewModel(
    private val movieId: Long,
    private val shelfRepository: ShelfRepository,
    private val locationProvider: LocationProvider
) : ViewModel() {

    private val _movie = MutableStateFlow<ShelfMovie?>(null)
    val movie: StateFlow<ShelfMovie?> = _movie.asStateFlow()

    /** true = zapisano, ekran może się zamknąć */
    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    /** true = usunięto, wracamy na półkę */
    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    private val _gpsState = MutableStateFlow<GpsUiState>(GpsUiState.Idle)
    val gpsState: StateFlow<GpsUiState> = _gpsState.asStateFlow()

    init {
        viewModelScope.launch {
            // Jednorazowe wczytanie filmu do formularza
            _movie.value = shelfRepository.getById(movieId)
        }
    }

    /** Wywołanie po kliknięciu „Pobierz GPS” (po sprawdzeniu uprawnień w UI) */
    fun fetchGps() {
        if (!locationProvider.hasPermission()) {
            _gpsState.value = GpsUiState.NeedsPermission
            return
        }
        viewModelScope.launch {
            _gpsState.value = GpsUiState.Loading
            val result = locationProvider.getCurrentLocation()
            _gpsState.value = result.fold(
                onSuccess = { loc ->
                    GpsUiState.Success(loc.latitude, loc.longitude, loc.label)
                },
                onFailure = { e ->
                    GpsUiState.Error(
                        e.message ?: "Nie udało się pobrać lokalizacji."
                    )
                }
            )
        }
    }

    /** Nie udzielono zgody na lokalizację */
    fun onPermissionDenied() {
        _gpsState.value = GpsUiState.Error("Odmówiono dostępu do lokalizacji.")
    }

    /**
     * KROK 5: zapisuje formularz w bazie.
     * @param statusIndex 0 = Do obejrzenia, 1 = Obejrzany, 2 = Ulubiony
     */
    fun save(
        statusIndex: Int,
        rating: Float,
        note: String,
        locationLabel: String,
        lat: Double?,
        lng: Double?
    ) {
        val current = _movie.value ?: return
        val updated = when (statusIndex) {
            1 -> current.copy(
                status = MovieStatus.WATCHED,
                isFavorite = false
            )
            // „Ulubiony” nie zmienia statusu, tylko zaznacza serduszko
            2 -> current.copy(isFavorite = true)
            else -> current.copy(
                status = MovieStatus.WATCHLIST,
                isFavorite = false
            )
        }.copy(
            rating = rating,
            // Puste pole zapisujemy jako null, czyli brak wartości
            note = note.ifBlank { null },
            locationLabel = locationLabel.ifBlank { null },
            locationLat = lat,
            locationLng = lng
        )

        viewModelScope.launch {
            shelfRepository.update(updated)
            _saved.value = true
        }
    }

    /** KROK 5: usuwa film z półki */
    fun delete() {
        viewModelScope.launch {
            shelfRepository.delete(movieId)
            _deleted.value = true
        }
    }
}
