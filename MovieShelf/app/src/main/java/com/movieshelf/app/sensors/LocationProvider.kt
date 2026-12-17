package com.movieshelf.app.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

/** Wynik odczytu GPS z opcjonalną etykietą z Geocodera */
data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String?
)

/**
 * Pobiera aktualną lokalizację urządzenia (Fused Location Provider).
 * Wymaga uprawnienia ACCESS_FINE_LOCATION / COARSE_LOCATION.
 */
class LocationProvider(private val context: Context) {

    private val fused = LocationServices.getFusedLocationProviderClient(context)

    /** Czy mamy zgodę na lokalizację (dokładną lub przybliżoną) */
    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * Jednorazowy odczyt pozycji.
     * Najpierw currentLocation (wysoka dokładność), potem awaryjnie lastLocation.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Result<DeviceLocation> {
        if (!hasPermission()) {
            return Result.failure(SecurityException("Brak uprawnienia do lokalizacji."))
        }

        return try {
            val cancellation = CancellationTokenSource()
            val current = fused.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellation.token
            ).await()

            val location = current ?: fused.lastLocation.await()
            if (location == null) {
                Result.failure(IllegalStateException("Nie udało się pobrać lokalizacji. Sprawdź GPS / lokalizację emulatora."))
            } else {
                // Zamiana współrzędnych na nazwę miejsca
                val label = reverseGeocode(location.latitude, location.longitude)
                Result.success(
                    DeviceLocation(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        label = label
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Próba zamiany współrzędnych na czytelną nazwę miejsca (może zwrócić null offline) */
    private suspend fun reverseGeocode(lat: Double, lng: Double): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!Geocoder.isPresent()) return@runCatching null
                val geocoder = Geocoder(context, Locale.getDefault())
                // Android 13+ oddaje adres przez callback, starsze wersje od razu
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { addresses ->
                            val a = addresses.firstOrNull()
                            cont.resume(formatAddress(a?.thoroughfare, a?.locality, a?.adminArea))
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val a = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                    formatAddress(a?.thoroughfare, a?.locality, a?.adminArea)
                }
            }.getOrNull()
        }

    /** Skleja ulicę i miasto, np. „Długa · Gdańsk” */
    private fun formatAddress(street: String?, city: String?, region: String?): String? {
        val parts = listOfNotNull(
            street?.takeIf { it.isNotBlank() },
            city?.takeIf { it.isNotBlank() } ?: region?.takeIf { it.isNotBlank() }
        )
        return parts.joinToString(" · ").ifBlank { null }
    }
}
