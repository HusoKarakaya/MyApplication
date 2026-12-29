package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.FiyatYardimcisi
import com.example.tarimpazari.ortak.MetinYardimcisi
import com.example.tarimpazari.ortak.SehirKoordinatlari

/**
 * Pazar ekranındaki arama, kategori, şehir ve sıralama kuralları.
 * Android'e bağlı değildir; birim testleri bilgisayarda çalışır (bkz. IlanFiltresiTest).
 */
object IlanFiltresi {

    const val TUMU = "Tümü"

    enum class Siralama(val etiket: String, val kisaEtiket: String) {
        EN_YENI("En yeni", "En yeni"),
        FIYAT_ARTAN("Fiyat (düşükten yükseğe)", "Ucuzdan pahalıya"),
        FIYAT_AZALAN("Fiyat (yüksekten düşüğe)", "Pahalıdan ucuza"),
        YAKIN("Bana en yakın", "Bana en yakın")
    }

    data class Kriter(
        val aranan: String = "",
        val kategori: String = TUMU,
        val sehir: String = TUMU,
        val siralama: Siralama = Siralama.EN_YENI,
        /** "Bana en yakın" için kullanıcının konumu. */
        val konum: SehirKoordinatlari.Konum? = null
    )

    /** Süresi dolmuş ilanlar pazarda gösterilmez (satıcı yenileyince geri gelir). */
    fun uygula(ilanlar: List<Urun>, kriter: Kriter, simdi: Long = System.currentTimeMillis()): List<Urun> {
        val aranan = MetinYardimcisi.aramaIcinDuzenle(kriter.aranan)
        val sehir = MetinYardimcisi.aramaIcinDuzenle(kriter.sehir)

        val uygunlar = ilanlar.filter { urun ->
            val aramaUygun = aranan.isBlank() ||
                MetinYardimcisi.aramaIcinDuzenle(urun.urunAdi).contains(aranan) ||
                MetinYardimcisi.aramaIcinDuzenle(urun.urunCinsi).contains(aranan) ||
                MetinYardimcisi.aramaIcinDuzenle(urun.sehir).contains(aranan)
            val kategoriUygun = kriter.kategori == TUMU || urun.kategori == kriter.kategori
            val sehirUygun = kriter.sehir == TUMU || MetinYardimcisi.aramaIcinDuzenle(urun.sehir) == sehir
            urun.aktifMi(simdi) && aramaUygun && kategoriUygun && sehirUygun
        }

        return when (kriter.siralama) {
            Siralama.EN_YENI -> uygunlar.sortedByDescending { it.yayinZamani }
            Siralama.FIYAT_ARTAN -> uygunlar.sortedBy { FiyatYardimcisi.sayiyaCevir(it.fiyat) ?: Double.MAX_VALUE }
            Siralama.FIYAT_AZALAN -> uygunlar.sortedByDescending { FiyatYardimcisi.sayiyaCevir(it.fiyat) ?: -1.0 }
            Siralama.YAKIN -> {
                val konum = kriter.konum
                if (konum == null) uygunlar
                else uygunlar.sortedBy { urun ->
                    SehirKoordinatlari.KONUMLAR[urun.sehir]?.let { SehirKoordinatlari.mesafeKm(konum, it) }
                        ?: Double.MAX_VALUE
                }
            }
        }
    }

    /** Kayıtlı bir aramaya uyan ve [sonBakis] anından sonra verilen ilanlar. */
    fun yeniIlanlar(ilanlar: List<Urun>, kriter: Kriter, sonBakis: Long, simdi: Long = System.currentTimeMillis()): List<Urun> =
        uygula(ilanlar.filter { it.ilanTarihi > sonBakis }, kriter.copy(siralama = Siralama.EN_YENI), simdi)

    /** Kayıtlı arama için kısa başlık: "domates · Sebze · İzmir" */
    fun baslik(kriter: Kriter): String = listOfNotNull(
        kriter.aranan.trim().takeIf { it.isNotEmpty() },
        kriter.kategori.takeIf { it != TUMU },
        kriter.sehir.takeIf { it != TUMU }
    ).joinToString(" · ").ifEmpty { "Tüm ilanlar" }

    fun bosMu(kriter: Kriter): Boolean =
        kriter.aranan.isBlank() && kriter.kategori == TUMU && kriter.sehir == TUMU
}
