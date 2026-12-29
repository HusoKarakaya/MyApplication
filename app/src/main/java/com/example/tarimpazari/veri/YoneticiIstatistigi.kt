package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.TarihYardimcisi
import java.util.Locale

/** Yönetici istatistikleri ekranında gösterilen her şey. */
data class YoneticiOzeti(
    /** Kayıtlı kullanıcı (satıcı profili olan herkes). */
    val kullaniciSayisi: Int,
    val toplamIlan: Int,
    /** 30 günü dolmamış, pazarda görünen ilanlar. */
    val aktifIlan: Int,
    val suresiDolanIlan: Int,
    /** Son 7 günde verilen ilanlar. */
    val sonHaftaIlan: Int,
    val toplamTeklif: Int,
    /** Yanıt bekleyen, kabul, red, geri çekilen (halka grafikle aynı sıra). */
    val teklifDurumlari: List<Int>,
    val toplamSikayet: Int,
    val acikSikayet: Int,
    /** Pazardaki ilanların kategorilere göre dağılımı (çoktan aza). */
    val kategoriler: List<Pair<String, Long>>,
    /** En çok ilan verilen ürünler (ilk 5). */
    val urunler: List<Pair<String, Long>>,
    /** En çok ilan olan şehirler (ilk 5). */
    val sehirler: List<Pair<String, Long>>,
    /** Son günlerde verilen ilan sayıları, eskiden yeniye: ("yyyyMMdd", sayı). */
    val gunlukIlan: List<Pair<String, Long>>
) {
    /** Kabul edilen tekliflerin, yanıtlanan tekliflere oranı (%); yanıt yoksa null. */
    val kabulOrani: Int? get() {
        val yanitlanan = teklifDurumlari[1] + teklifDurumlari[2]
        return if (yanitlanan == 0) null else Math.round(teklifDurumlari[1] * 100.0 / yanitlanan).toInt()
    }
}

/**
 * Ham sayıları yönetici özetine çevirir. Android'e ve Firebase'e bağlı değildir;
 * birim testleri bilgisayarda çalışır.
 */
object YoneticiIstatistigi {

    const val ILK_KAC = 5
    private const val GUN_MS = 24L * 60 * 60 * 1000
    private val tr = Locale.forLanguageTag("tr-TR")

    fun hesapla(
        kullaniciSayisi: Int,
        ilanlar: List<Urun>,
        teklifDurumlari: List<TeklifDurumu>,
        sikayetAcikMi: List<Boolean>,
        gunler: List<String>,
        simdi: Long = System.currentTimeMillis()
    ): YoneticiOzeti {
        val aktifler = ilanlar.filter { it.aktifMi(simdi) }
        val gunlukSayilar = ilanlar.groupingBy { TarihYardimcisi.gunAnahtari(it.ilanTarihi) }.eachCount()
        return YoneticiOzeti(
            kullaniciSayisi = kullaniciSayisi,
            toplamIlan = ilanlar.size,
            aktifIlan = aktifler.size,
            suresiDolanIlan = ilanlar.size - aktifler.size,
            sonHaftaIlan = ilanlar.count { it.ilanTarihi > simdi - 7 * GUN_MS },
            toplamTeklif = teklifDurumlari.size,
            teklifDurumlari = listOf(
                TeklifDurumu.BEKLIYOR, TeklifDurumu.KABUL, TeklifDurumu.RED, TeklifDurumu.GERI_CEKILDI
            ).map { d -> teklifDurumlari.count { it == d } },
            toplamSikayet = sikayetAcikMi.size,
            acikSikayet = sikayetAcikMi.count { it },
            kategoriler = sirala(aktifler.map { it.kategori.ifBlank { "Diğer" } }, Int.MAX_VALUE),
            urunler = sirala(aktifler.map { it.urunAdi }, ILK_KAC),
            sehirler = sirala(aktifler.map { it.sehir }, ILK_KAC),
            gunlukIlan = gunler.map { it to (gunlukSayilar[it] ?: 0).toLong() }
        )
    }

    /**
     * Adları büyük/küçük harf ve boşluk farkı gözetmeden sayar ("domates" ile "Domates " aynı),
     * çoktan aza sıralar. Ekranda en sık yazılış biçimi gösterilir.
     */
    fun sirala(adlar: List<String>, kac: Int): List<Pair<String, Long>> =
        adlar.map { it.trim() }
            .filter { it.isNotEmpty() }
            .groupBy { it.lowercase(tr) }
            .map { (_, yazilislar) ->
                val gosterilen = yazilislar.groupingBy { it }.eachCount().maxByOrNull { it.value }!!.key
                gosterilen.replaceFirstChar { it.titlecase(tr) } to yazilislar.size.toLong()
            }
            .sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first })
            .take(kac)
}
