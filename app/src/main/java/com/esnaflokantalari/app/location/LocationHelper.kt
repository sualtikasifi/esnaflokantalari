package com.esnaflokantalari.app.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.esnaflokantalari.app.model.GeoPoint
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

sealed interface LocationResult {
    data class Success(val point: GeoPoint) : LocationResult
    data object PermissionMissing : LocationResult
    data object ServiceDisabled : LocationResult
    data object Unavailable : LocationResult
}

/**
 * Cihazın yaklaşık konumunu bir kez okur. Yalnızca yaklaşık konum izni istenir:
 * çevredeki lokantaları bulmaya yeter, Google Play'de ayrıca gerekçe istemez.
 */
object LocationHelper {

    const val PERMISSION = Manifest.permission.ACCESS_COARSE_LOCATION

    private const val TIMEOUT_MS = 8_000L

    /** Bu kadar yeni bir ölçüm varsa yenisi beklenmez. */
    private const val RECENT_MS = 60_000L

    /** Yeni ölçüm alınamazsa kabul edilecek en eski konum. Daha eskisi başka bir semte ait olabilir. */
    private const val MAX_FALLBACK_AGE_MS = 10 * 60_000L

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, PERMISSION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun currentLocation(context: Context): LocationResult {
        if (!hasPermission(context)) return LocationResult.PermissionMissing

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
        if (providers.none { manager.isProviderEnabled(it) }) return LocationResult.ServiceDisabled

        val client = LocationServices.getFusedLocationProviderClient(context)
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setMaxUpdateAgeMillis(RECENT_MS)
            .setDurationMillis(TIMEOUT_MS)
            .build()
        val location = withTimeoutOrNull(TIMEOUT_MS + 1_000) {
            client.getCurrentLocation(request, null).awaitOrNull()
                ?: client.lastLocation.awaitOrNull()?.takeIf(::isUsable)
        }
            // Google Play hizmetleri olmayan ya da yanıt vermeyen telefonda sistemin kendi kaydı.
            ?: providers.firstNotNullOfOrNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()?.takeIf(::isUsable)
            }

        return location
            ?.let { LocationResult.Success(GeoPoint(it.latitude, it.longitude)) }
            ?: LocationResult.Unavailable
    }

    private fun isUsable(location: Location): Boolean =
        SystemClock.elapsedRealtime() - location.elapsedRealtimeNanos / 1_000_000 <= MAX_FALLBACK_AGE_MS

    /** Hata olursa null; arama iptal edildiyse (ör. kullanıcı elle yer seçti) gerçekten durur. */
    private suspend fun <T> Task<T>.awaitOrNull(): T? = try {
        await()
    } catch (e: CancellationException) {
        currentCoroutineContext().ensureActive()
        null
    } catch (e: Exception) {
        null
    }
}
