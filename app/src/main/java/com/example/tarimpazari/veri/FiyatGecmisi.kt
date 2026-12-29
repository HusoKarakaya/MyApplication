package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.FiyatYardimcisi
import com.example.tarimpazari.ortak.MetinYardimcisi
import com.example.tarimpazari.ortak.TarihYardimcisi

/**
 * Bir ürünün fiyat geçmişi: uygulamadaki ilanların ve İzmir Hali'nin günlük kilogram
 * fiyatları. Android'e bağlı değildir; birim testleri bilgisayarda çalışır.
 */
object FiyatGecmisi {

    /** Bir günün değeri: null ise o gün veri yok. */
    data class Gun(val anahtar: String, val ilanOrtalamasi: Double?, val halOrtalamasi: Double?)

    data class Ozet(
        val gunler: List<Gun>,
        /** Son 90 gündeki eşleşen ilanların kg fiyatları. */
        val ilanSayisi: Int,
        val ilanOrtalamasi: Double?,
        val enDusukIlan: Double?,
        val enYuksekIlan: Double?,
        /** En son hal günü ortalaması. */
        val sonHal: Double?,
        val halUrunAdi: String?
    )

    /** "Domates" ve "domates salkım" aynı ürün sayılır (ilk kelimeye bakılır, Türkçe harf duyarlı). */
    fun ayniUrunMu(aranan: String, urunAdi: String): Boolean {
        val a = MetinYardimcisi.aramaIcinDuzenle(aranan).split(" ").firstOrNull { it.length >= 3 } ?: return false
        val b = MetinYardimcisi.aramaIcinDuzenle(urunAdi).split(" ").firstOrNull { it.isNotEmpty() } ?: return false
        return a == b || (a.length >= 4 && b.startsWith(a)) || (b.length >= 4 && a.startsWith(b))
    }

    /** İlan fiyatını kilogram fiyatına çevirir; çuval ve kasanın ağırlığı bilinmediği için null. */
    fun kgFiyati(urun: Urun): Double? {
        val fiyat = FiyatYardimcisi.sayiyaCevir(urun.fiyat) ?: return null
        if (fiyat <= 0) return null
        return when (urun.birim) {
            "Kg" -> fiyat
            "Ton" -> fiyat / 1000.0
            else -> null
        }
    }

    fun hesapla(
        urunAdi: String,
        ilanlar: List<Urun>,
        halGunluk: Map<String, Double>,
        halUrunAdi: String?,
        gunler: List<String>,
        simdi: Long = System.currentTimeMillis()
    ): Ozet {
        val sinir = simdi - 90 * TarihYardimcisi.BIR_GUN_MS
        val eslesenler = ilanlar
            .filter { ayniUrunMu(urunAdi, it.urunAdi) && it.ilanTarihi >= sinir }
            .mapNotNull { urun -> kgFiyati(urun)?.let { TarihYardimcisi.gunAnahtari(urun.ilanTarihi) to it } }
        val gunlukIlan = eslesenler.groupBy({ it.first }, { it.second }).mapValues { it.value.average() }
        val fiyatlar = eslesenler.map { it.second }
        val sonHalGunu = halGunluk.keys.maxOrNull()
        return Ozet(
            gunler = gunler.map { Gun(it, gunlukIlan[it], halGunluk[it]) },
            ilanSayisi = fiyatlar.size,
            ilanOrtalamasi = if (fiyatlar.isEmpty()) null else fiyatlar.average(),
            enDusukIlan = fiyatlar.minOrNull(),
            enYuksekIlan = fiyatlar.maxOrNull(),
            sonHal = sonHalGunu?.let { halGunluk[it] },
            halUrunAdi = halUrunAdi
        )
    }
}
