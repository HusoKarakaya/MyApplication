package com.example.tarimpazari.ortak

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Kullanıcının yaklaşık konumu (il düzeyinde yeterli, bu yüzden sadece "yaklaşık konum" izni).
 * Google Play Services gerektirmez; Android'in kendi LocationManager'ı kullanılır.
 */
object KonumYardimcisi {

    const val IZIN = Manifest.permission.ACCESS_COARSE_LOCATION

    fun izinVarMi(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, IZIN) == PackageManager.PERMISSION_GRANTED

    /** Önce son bilinen konuma bakar, yoksa en fazla 15 sn yeni konum bekler. */
    @SuppressLint("MissingPermission")
    suspend fun konumAl(context: Context): SehirKoordinatlari.Konum? {
        if (!izinVarMi(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val saglayicilar = lm.getProviders(true)

        val sonBilinen = saglayicilar.mapNotNull {
            try { lm.getLastKnownLocation(it) } catch (e: SecurityException) { null }
        }.maxByOrNull { it.time }
        if (sonBilinen != null) return SehirKoordinatlari.Konum(sonBilinen.latitude, sonBilinen.longitude)

        val saglayici = when {
            LocationManager.NETWORK_PROVIDER in saglayicilar -> LocationManager.NETWORK_PROVIDER
            LocationManager.GPS_PROVIDER in saglayicilar -> LocationManager.GPS_PROVIDER
            else -> return null
        }
        val yeni = withTimeoutOrNull(15_000) {
            suspendCancellableCoroutine<Location?> { devam ->
                val dinleyici = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        lm.removeUpdates(this)
                        if (devam.isActive) devam.resume(location)
                    }
                    @Deprecated("Eski Android sürümleri için")
                    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                try {
                    lm.requestLocationUpdates(saglayici, 0L, 0f, dinleyici, Looper.getMainLooper())
                } catch (e: SecurityException) {
                    if (devam.isActive) devam.resume(null)
                }
                devam.invokeOnCancellation { lm.removeUpdates(dinleyici) }
            }
        }
        return yeni?.let { SehirKoordinatlari.Konum(it.latitude, it.longitude) }
    }

    /** Verilen konuma en yakın il (il merkezlerine göre). */
    fun enYakinSehir(konum: SehirKoordinatlari.Konum): String? =
        SehirKoordinatlari.KONUMLAR.minByOrNull { SehirKoordinatlari.mesafeKm(konum, it.value) }?.key

    fun sehreUzaklikKm(konum: SehirKoordinatlari.Konum, sehir: String): Double? =
        SehirKoordinatlari.KONUMLAR[sehir]?.let { SehirKoordinatlari.mesafeKm(konum, it) }
}
