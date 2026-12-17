package com.movieshelf.app.data.model

/**
 * Status filmu na półce.
 * Ulubione są osobną flagą [ShelfMovie.isFavorite], żeby film mógł być
 * jednocześnie „obejrzany” i „ulubiony”.
 */
enum class MovieStatus {
    /** Do obejrzenia */
    WATCHLIST,
    /** Obejrzany */
    WATCHED
}

/** Nazwa statusu po polsku, do pokazania na ekranie */
fun MovieStatus.toChipLabel(): String = when (this) {
    MovieStatus.WATCHLIST -> "Do obejrzenia"
    MovieStatus.WATCHED -> "Obejrzany"
}
