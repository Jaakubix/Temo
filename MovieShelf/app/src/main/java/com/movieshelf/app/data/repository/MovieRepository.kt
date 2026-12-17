package com.movieshelf.app.data.repository

import com.movieshelf.app.BuildConfig
import com.movieshelf.app.data.api.RetrofitClient
import com.movieshelf.app.data.api.TmdbApiService
import com.movieshelf.app.data.model.Movie
import com.movieshelf.app.data.model.toMovie
import com.movieshelf.app.network.ApiResult
import com.movieshelf.app.network.NetworkMonitor
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Warstwa między API a ViewModelem.
 * Odpowiada za: sprawdzenie sieci, wywołanie TMDb, mapowanie DTO → Movie, tłumaczenie błędów.
 */
class MovieRepository(
    private val api: TmdbApiService = RetrofitClient.tmdbApi,
    private val networkMonitor: NetworkMonitor
) {

    /**
     * Wyszukuje filmy po tytule.
     * Zwraca [ApiResult] — nigdy nie rzuca wyjątku do UI.
     */
    suspend fun searchMovies(query: String, page: Int = 1): ApiResult<List<Movie>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return ApiResult.Success(emptyList())
        }

        // KROK 1 (szukanie): tu idzie zapytanie do internetu
        return safeApiCall {
            val response = api.searchMovies(
                apiKey = requireApiKey(),
                query = trimmed,
                page = page
            )
            // Film z API (DTO) zamieniamy na nasz model Movie
            response.results.map { it.toMovie() }
        }
    }

    /**
     * Losowy film z TMDb (losowa strona popularnych + losowy wynik).
     * Używane przez Movie Shaker.
     */
    suspend fun getRandomMovie(): ApiResult<Movie> {
        return safeApiCall {
            // TMDb popular: zwykle ~500 stron; bierzemy 1–50 żeby uniknąć pustych
            val page = (1..50).random()
            val response = api.getPopularMovies(
                apiKey = requireApiKey(),
                page = page
            )
            val movies = response.results.map { it.toMovie() }
            movies.randomOrNull()
                ?: error("Brak filmów na stronie $page.")
        }
    }

    /** Pobiera klucz TMDb. Pochodzi z pliku local.properties */
    private fun requireApiKey(): String {
        val key = BuildConfig.TMDB_API_KEY
        if (key.isBlank()) {
            error("Brak klucza TMDB_API_KEY w local.properties.")
        }
        return key
    }

    /**
     * Wspólna obsługa: klucz, offline, HTTP, timeout itd.
     * Dla błędów klucza / pustej listy mapujemy czytelny komunikat.
     */
    private suspend fun <T> safeApiCall(block: suspend () -> T): ApiResult<T> {
        if (BuildConfig.TMDB_API_KEY.isBlank()) {
            return ApiResult.Error(message = "Brak klucza TMDB_API_KEY w local.properties.")
        }
        if (!networkMonitor.isOnline()) {
            return ApiResult.NoConnection
        }
        return try {
            ApiResult.Success(block())
        } catch (e: HttpException) {
            ApiResult.Error(message = mapHttpError(e.code()), code = e.code(), cause = e)
        } catch (e: SocketTimeoutException) {
            ApiResult.Error(
                message = "Przekroczono czas oczekiwania na odpowiedź serwera.",
                cause = e
            )
        } catch (e: UnknownHostException) {
            ApiResult.NoConnection
        } catch (e: IOException) {
            ApiResult.Error(
                message = "Problem z połączeniem sieciowym. Spróbuj ponownie.",
                cause = e
            )
        } catch (e: IllegalStateException) {
            // requireApiKey / pusta strona
            ApiResult.Error(message = e.message ?: "Nie udało się pobrać filmu.")
        } catch (e: Exception) {
            ApiResult.Error(
                message = e.message ?: "Nie udało się pobrać wyników. Spróbuj ponownie.",
                cause = e
            )
        }
    }

    /** Zamienia kod błędu HTTP na zrozumiały komunikat */
    private fun mapHttpError(code: Int): String = when (code) {
        401 -> "Nieprawidłowy klucz API TMDb (401)."
        404 -> "Nie znaleziono zasobu (404)."
        429 -> "Zbyt wiele zapytań — odczekaj chwilę (429)."
        in 500..599 -> "Serwer TMDb ma problemy ($code). Spróbuj później."
        else -> "Błąd serwera (HTTP $code)."
    }
}
