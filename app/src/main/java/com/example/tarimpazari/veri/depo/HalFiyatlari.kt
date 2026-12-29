package com.example.tarimpazari.veri.depo

import com.example.tarimpazari.ortak.FiyatYardimcisi
import com.example.tarimpazari.ortak.MetinYardimcisi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * İzmir Büyükşehir Belediyesi'nin ücretsiz açık verisinden günlük sebze-meyve hal fiyatları.
 * Kaynak: acikveri.bizizmir.com, "Sebze ve Meyve Hal Fiyatları" (anahtar gerektirmez).
 * Türkiye geneli için ücretsiz ve güvenilir bir hal fiyatı servisi olmadığından İzmir Hali
 * referans alınır; ekranlarda bu açıkça belirtilir.
 */
object HalFiyatlari {

    private const val ADRES = "https://openapi.izmir.bel.tr/api/ibb/halfiyatlari/sebzemeyve/"
    const val KAYNAK = "Kaynak: İzmir Büyükşehir Belediyesi Açık Veri (İzmir Hali)"
    private const val ONBELLEK_SURESI = 60 * 60 * 1000L // 1 saat

    data class HalUrunu(
        val ad: String,
        val tur: String,
        val birim: String,
        val enDusuk: Double,
        val enYuksek: Double,
        val ortalama: Double
    ) {
        /** "20–30 TL/KG, ort. 25 TL" */
        fun fiyatYazisi(): String =
            "${para(enDusuk)}–${para(enYuksek)} TL/${birim.uppercase(Locale.forLanguageTag("tr-TR"))}, ort. ${para(ortalama)} TL"
    }

    data class Bulten(val tarih: String, val urunler: List<HalUrunu>)

    private var onbellek: Bulten? = null
    private var onbellekZamani = 0L

    /** En güncel bülten: bugünün bülteni yoksa (hafta sonu, sabah erken) önceki günlere bakar. */
    suspend fun bultenGetir(zorla: Boolean = false): Bulten? = withContext(Dispatchers.IO) {
        val eldeki = onbellek
        if (!zorla && eldeki != null && System.currentTimeMillis() - onbellekZamani < ONBELLEK_SURESI) {
            return@withContext eldeki
        }
        val gun = Calendar.getInstance()
        val bicim = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        repeat(7) {
            val tarih = bicim.format(gun.time)
            val urunler = gunuGetir(tarih)
            if (urunler.isNotEmpty()) {
                val bulten = Bulten(tarih, urunler)
                onbellek = bulten
                onbellekZamani = System.currentTimeMillis()
                return@withContext bulten
            }
            gun.add(Calendar.DAY_OF_MONTH, -1)
        }
        null
    }

    private val gunOnbellegi = HashMap<String, List<HalUrunu>>()

    /**
     * Ürünün son [gunSayisi] gündeki hal ortalamaları ("yyyyMMdd" -> TL/kg) ve eşleşen hal ürününün
     * adı. Günler paralel indirilir; hafta sonu gibi bülten olmayan günler boş kalır.
     */
    suspend fun gecmisGetir(urunAdi: String, urunCinsi: String, gunSayisi: Int): Pair<Map<String, Double>, String?> =
        withContext(Dispatchers.IO) {
            val bicim = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val gunler = (0 until gunSayisi).map { geri ->
                Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -geri) }.time
            }
            val bultenler = coroutineScope {
                gunler.map { gun ->
                    async {
                        val tarih = bicim.format(gun)
                        val urunler = synchronized(gunOnbellegi) { gunOnbellegi[tarih] } ?: gunuGetir(tarih).also {
                            // Bugünün bülteni gün içinde gelebilir; boş sonuç saklanmaz
                            if (it.isNotEmpty()) synchronized(gunOnbellegi) { gunOnbellegi[tarih] = it }
                        }
                        Bulten(tarih, urunler)
                    }
                }.awaitAll()
            }
            var halAdi: String? = null
            val sonuc = HashMap<String, Double>()
            for (bulten in bultenler) {
                val eslesen = eslesenler(bulten, urunAdi, urunCinsi)
                    .firstOrNull { it.birim.equals("KG", ignoreCase = true) && it.ortalama > 0 && (halAdi == null || it.ad == halAdi) }
                    ?: continue
                if (halAdi == null) halAdi = eslesen.ad
                sonuc[bulten.tarih.replace("-", "")] = eslesen.ortalama
            }
            sonuc to halAdi
        }

    private fun gunuGetir(tarih: String): List<HalUrunu> {
        val baglanti = URL(ADRES + tarih).openConnection() as HttpURLConnection
        return try {
            baglanti.connectTimeout = 10_000
            baglanti.readTimeout = 15_000
            baglanti.setRequestProperty("Accept", "application/json")
            if (baglanti.responseCode != 200) return emptyList()
            val metin = baglanti.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            jsonCoz(metin)
        } catch (e: Exception) {
            emptyList()
        } finally {
            baglanti.disconnect()
        }
    }

    internal fun jsonCoz(metin: String): List<HalUrunu> {
        val liste = JSONObject(metin).optJSONArray("HalFiyatListesi") ?: return emptyList()
        return (0 until liste.length()).mapNotNull { i ->
            val o = liste.optJSONObject(i) ?: return@mapNotNull null
            val ad = o.optString("MalAdi").trim().replace(Regex("\\s+"), " ")
            if (ad.isEmpty()) return@mapNotNull null
            HalUrunu(
                ad = ad,
                tur = o.optString("MalTipAdi").trim(),
                birim = o.optString("Birim").trim(),
                enDusuk = o.optDouble("AsgariUcret", 0.0),
                enYuksek = o.optDouble("AzamiUcret", 0.0),
                ortalama = o.optDouble("OrtalamaUcret", 0.0)
            )
        }.sortedBy { MetinYardimcisi.aramaIcinDuzenle(it.ad) }
    }

    /**
     * İlandaki ürüne karşılık gelen hal ürünleri. "Domates" -> "DOMATES SALKIM", "DOMATES SERA"...
     * Cinsi de eşleşenler ("Salkım") listenin başına gelir.
     */
    fun eslesenler(bulten: Bulten, urunAdi: String, urunCinsi: String = ""): List<HalUrunu> {
        val ilkKelime = MetinYardimcisi.aramaIcinDuzenle(urunAdi).split(" ").firstOrNull { it.length >= 3 }
            ?: return emptyList()
        val cins = MetinYardimcisi.aramaIcinDuzenle(urunCinsi)
        val adaylar = bulten.urunler.filter {
            val halAdi = MetinYardimcisi.aramaIcinDuzenle(it.ad)
            halAdi.split(" ").first().let { ilk -> ilk == ilkKelime || ilk.startsWith(ilkKelime) || ilkKelime.startsWith(ilk) && ilk.length >= 4 }
        }
        return adaylar.sortedByDescending { cins.isNotBlank() && MetinYardimcisi.aramaIcinDuzenle(it.ad).contains(cins) }
    }

    /**
     * İlan fiyatını haldeki ortalamayla karşılaştırır (sadece Kg ve Ton birimlerinde anlamlı).
     * Örn. "Hal ortalamasından %12 daha ucuz". Karşılaştırılamıyorsa null.
     */
    fun karsilastir(halUrunu: HalUrunu, ilanFiyati: String, ilanBirimi: String): String? {
        if (!halUrunu.birim.equals("KG", ignoreCase = true) || halUrunu.ortalama <= 0) return null
        val fiyat = FiyatYardimcisi.sayiyaCevir(ilanFiyati) ?: return null
        val kgFiyati = when (ilanBirimi) {
            "Kg" -> fiyat
            "Ton" -> fiyat / 1000.0
            else -> return null // çuval ve kasanın ağırlığı bilinmiyor
        }
        val fark = ((kgFiyati - halUrunu.ortalama) / halUrunu.ortalama * 100).roundToInt()
        return when {
            fark <= -3 -> "Hal ortalamasından %${-fark} daha ucuz"
            fark >= 3 -> "Hal ortalamasından %$fark daha pahalı"
            else -> "Hal ortalamasıyla hemen hemen aynı"
        }
    }

    fun tarihYazisi(tarih: String): String = try {
        val giris = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(tarih)
        SimpleDateFormat("dd.MM.yyyy", Locale.US).format(giris!!)
    } catch (e: Exception) {
        tarih
    }

    private fun para(deger: Double): String =
        if (deger % 1.0 == 0.0) deger.toInt().toString()
        else String.format(Locale.forLanguageTag("tr-TR"), "%.2f", deger)
}
