package com.movieshelf.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Operacje CRUD na lokalnej półce.
 * Flow = automatyczne odświeżanie UI przy każdej zmianie w bazie (globalny stan).
 */
@Dao
interface MovieDao {

    // Flow = wynik na żywo: po każdej zmianie w tabeli przychodzi nowa lista.
    // WHERE ownerId = tylko filmy tego konta
    @Query("SELECT * FROM movies WHERE ownerId = :ownerId ORDER BY updatedAt DESC")
    fun observeAll(ownerId: String): Flow<List<MovieEntity>>

    /** Jeden film na żywo */
    @Query("SELECT * FROM movies WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<MovieEntity?>

    /** Jeden film, odczyt jednorazowy. suspend = nie blokuje ekranu */
    @Query("SELECT * FROM movies WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MovieEntity?

    /** Szuka filmu na półce danego konta po numerze z TMDb, żeby nie dodać go dwa razy */
    @Query("SELECT * FROM movies WHERE tmdbId = :tmdbId AND ownerId = :ownerId LIMIT 1")
    suspend fun getByTmdbId(tmdbId: Int, ownerId: String): MovieEntity?

    /** Filmy o podanym statusie */
    @Query("SELECT * FROM movies WHERE status = :status AND ownerId = :ownerId ORDER BY updatedAt DESC")
    fun observeByStatus(status: String, ownerId: String): Flow<List<MovieEntity>>

    /** Tylko ulubione */
    @Query("SELECT * FROM movies WHERE isFavorite = 1 AND ownerId = :ownerId ORDER BY updatedAt DESC")
    fun observeFavorites(ownerId: String): Flow<List<MovieEntity>>

    /** Filmy „Do obejrzenia”, odczyt jednorazowy */
    @Query("SELECT * FROM movies WHERE status = 'WATCHLIST' AND ownerId = :ownerId ORDER BY updatedAt DESC")
    suspend fun getWatchlist(ownerId: String): List<MovieEntity>

    /** Dodaje film i zwraca jego nowe id */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MovieEntity): Long

    /** Zapisuje zmiany w istniejącym filmie */
    @Update
    suspend fun update(entity: MovieEntity)

    /** Usuwa film */
    @Query("DELETE FROM movies WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** Liczba filmów w bazie */
    @Query("SELECT COUNT(*) FROM movies")
    suspend fun count(): Int
}
