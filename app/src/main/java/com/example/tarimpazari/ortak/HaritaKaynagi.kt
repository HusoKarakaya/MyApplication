package com.example.tarimpazari.ortak

import android.content.Context
import android.content.pm.PackageManager
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.MapTileIndex

/**
 * Harita görüntüleri CARTO'nun "Voyager" altlığından gelir (OpenStreetMap verisi).
 *
 * OpenStreetMap'in kendi sunucuları gönüllülerce işletilir ve uygulamalardan gelen istekleri
 * sık sık engelliyor ("403 Access blocked"). CARTO ticari olmayan projelerde ayda 5 milyon
 * istek ücretsizdir. Anahtar olmadan da çalışır ama haritada "API key required" filigranı
 * çıkar; filigranı kaldırmak için carto.com'dan ücretsiz anahtar alınıp local.properties
 * dosyasına `carto.anahtar=...` satırı eklenir (anahtar GitHub'a gitmez).
 */
class HaritaKaynagi private constructor(private val anahtar: String) : OnlineTileSourceBase(
    "CartoVoyager",
    0,
    20,
    256,
    ".png",
    arrayOf("https://basemaps.cartocdn.com/rastertiles/voyager/"),
    "© OpenStreetMap katkıda bulunanlar © CARTO"
) {

    override fun getTileURLString(pMapTileIndex: Long): String {
        val adres = getBaseUrl() + MapTileIndex.getZoom(pMapTileIndex) + "/" +
            MapTileIndex.getX(pMapTileIndex) + "/" + MapTileIndex.getY(pMapTileIndex) + ".png"
        return if (anahtar.isBlank()) adres else "$adres?key=$anahtar"
    }

    companion object {
        /** Manifest'e local.properties'ten yazılan CARTO anahtarıyla (yoksa anahtarsız) kaynak. */
        fun olustur(context: Context): HaritaKaynagi = HaritaKaynagi(anahtar(context))

        fun anahtarVarMi(context: Context): Boolean = anahtar(context).isNotBlank()

        private fun anahtar(context: Context): String = try {
            context.packageManager
                .getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
                .metaData?.get("carto_anahtari")?.toString()
                ?.trim().orEmpty()
        } catch (e: Exception) {
            ""
        }
    }
}
