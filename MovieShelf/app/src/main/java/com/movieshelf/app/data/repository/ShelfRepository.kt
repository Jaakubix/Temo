package com.movieshelf.app.data.repository

import com.movieshelf.app.data.local.MovieDao
import com.movieshelf.app.data.local.toEntity
import com.movieshelf.app.data.local.toShelfMovie
import com.movieshelf.app.data.model.Movie
import com.movieshelf.app.data.model.MovieStatus
import com.movieshelf.app.data.model.ShelfMovie
import com.movieshelf.app.data.model.toShelfMovie
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * CRUD lokalnej półki (Room).
 * Wszystkie operacje działają offline — nie wymagają internetu.
 * Każde konto (i gość) ma osobną półkę — filmy rozdziela kolumna ownerId.
 * Flow z DAO = wspólne źródło prawdy dla całego UI (globalny stan listy).
 */
class ShelfRepository(
    private val dao: MovieDao,
    private val authRepository: AuthRepository
) {

    /** Cała półka aktualnego konta — obserwowana na żywo */
    // KROK 3 (półka): każda zmiana w bazie sama trafia na ekran
    fun observeAll(): Flow<List<ShelfMovie>> =
        dao.observeAll(authRepository.ownerId).map { list -> list.map { it.toShelfMovie() } }

    /** Jeden film obserwowany na żywo (ekran szczegółów) */
    fun observeById(id: Long): Flow<ShelfMovie?> =
        dao.observeById(id).map { it?.toShelfMovie() }

    /** Jednorazowy odczyt filmu (ekran edycji) */
    suspend fun getById(id: Long): ShelfMovie? =
        dao.getById(id)?.toShelfMovie()

    /**
     * Dodaje wynik z TMDb na półkę.
     * Jeśli film o tym tmdbId już istnieje — zwraca istniejące id (bez duplikatu).
     */
    suspend fun addFromTmdb(movie: Movie): Long {
        val ownerId = authRepository.ownerId
        // KROK 2 (dodanie): najpierw sprawdzamy, czy film już jest na półce
        movie.tmdbId.let { tmdbId ->
            val existing = dao.getByTmdbId(tmdbId, ownerId)
            if (existing != null) return existing.id
        }
        // id = 0 oznacza, że Room sam nada nowy numer
        val entity = movie.toShelfMovie().copy(
            updatedAt = System.currentTimeMillis()
        ).toEntity(ownerId).copy(id = 0)
        return dao.insert(entity)
    }

    /** Ręczne dodanie pustego wpisu (bez API) */
    suspend fun addManual(title: String = "Nowy film"): Long {
        val entity = ShelfMovie(
            title = title,
            status = MovieStatus.WATCHLIST,
            updatedAt = System.currentTimeMillis()
        ).toEntity(authRepository.ownerId).copy(id = 0)
        return dao.insert(entity)
    }

    /** KROK 5 (edycja): zapisuje zmieniony film i datę zmiany */
    suspend fun update(movie: ShelfMovie) {
        dao.update(
            movie.copy(updatedAt = System.currentTimeMillis()).toEntity(authRepository.ownerId)
        )
    }

    /** KROK 4: oznacza film jako obejrzany */
    suspend fun markWatched(id: Long) {
        val current = dao.getById(id) ?: return
        dao.update(
            current.copy(
                status = MovieStatus.WATCHED.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /** KROK 4: dodaje do ulubionych albo z nich usuwa */
    suspend fun toggleFavorite(id: Long) {
        val current = dao.getById(id) ?: return
        dao.update(
            current.copy(
                // ! odwraca wartość: true na false i odwrotnie
                isFavorite = !current.isFavorite,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /** KROK 5: usuwa film z półki */
    suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    /** Lista „Do obejrzenia” — do Movie Shakera */
    suspend fun getWatchlist(): List<ShelfMovie> =
        dao.getWatchlist(authRepository.ownerId).map { it.toShelfMovie() }
}
