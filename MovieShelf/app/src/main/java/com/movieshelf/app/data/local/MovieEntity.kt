package com.movieshelf.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.movieshelf.app.data.model.MovieStatus
import com.movieshelf.app.data.model.ShelfMovie

/**
 * Wiersz tabeli `movies` w SQLite (Room).
 * Indeks na tmdbId — szybkie sprawdzanie „czy film już jest na półce”.
 */
@Entity(
    tableName = "movies",
    indices = [Index(value = ["tmdbId"], unique = false)]
)
data class MovieEntity(
    /** Klucz główny, Room nadaje go sam */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Numer filmu w TMDb. null = film dodany ręcznie */
    val tmdbId: Int? = null,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val year: String?,
    val genre: String,
    /** Nazwa enuma [MovieStatus] */
    val status: String,
    val isFavorite: Boolean,
    val rating: Float,
    val note: String?,
    val locationLabel: String?,
    val locationLat: Double?,
    val locationLng: Double?,
    val updatedAt: Long,
    /** Czyj to film: id konta z Firebase albo [GUEST_ID] dla gościa */
    @ColumnInfo(defaultValue = GUEST_ID) val ownerId: String
)

/** Właściciel filmów dodanych w trybie gościa */
const val GUEST_ID = "guest"

/** Wiersz z bazy → film używany w aplikacji */
fun MovieEntity.toShelfMovie(): ShelfMovie = ShelfMovie(
    id = id,
    tmdbId = tmdbId,
    title = title,
    overview = overview,
    posterPath = posterPath,
    year = year,
    genre = genre,
    // Nieznany status w bazie traktujemy jako „Do obejrzenia”
    status = runCatching { MovieStatus.valueOf(status) }.getOrDefault(MovieStatus.WATCHLIST),
    isFavorite = isFavorite,
    rating = rating,
    note = note,
    locationLabel = locationLabel,
    locationLat = locationLat,
    locationLng = locationLng,
    updatedAt = updatedAt
)

/** Film używany w aplikacji → wiersz do zapisania w bazie, razem z właścicielem */
fun ShelfMovie.toEntity(ownerId: String): MovieEntity = MovieEntity(
    id = id,
    tmdbId = tmdbId,
    title = title,
    overview = overview,
    posterPath = posterPath,
    year = year,
    genre = genre,
    status = status.name,
    isFavorite = isFavorite,
    rating = rating,
    note = note,
    locationLabel = locationLabel,
    locationLat = locationLat,
    locationLng = locationLng,
    updatedAt = updatedAt,
    ownerId = ownerId
)
