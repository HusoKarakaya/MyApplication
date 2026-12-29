package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.MetinYardimcisi
import java.util.Locale

/**
 * "Ürünler" ekranındaki kategori ve ürün listesi: her kategoride ilk akla gelen ürünler.
 * Pazarda bu listede olmayan bir ürün varsa o da kendi kategorisine eklenir.
 */
object UrunKatalogu {

    val URUNLER: Map<String, List<String>> = linkedMapOf(
        "Sebze" to listOf(
            "Domates", "Biber", "Patlıcan", "Salatalık", "Kabak", "Patates", "Soğan", "Sarımsak",
            "Havuç", "Lahana", "Karnabahar", "Brokoli", "Ispanak", "Marul", "Fasulye", "Bamya",
            "Pırasa", "Turp", "Bezelye", "Maydanoz"
        ),
        "Meyve" to listOf(
            "Elma", "Armut", "Portakal", "Mandalina", "Limon", "Muz", "Üzüm", "Çilek", "Kiraz",
            "Vişne", "Şeftali", "Kayısı", "Erik", "Karpuz", "Kavun", "İncir", "Nar", "Ayva",
            "Zeytin", "Fındık"
        ),
        "Tahıl" to listOf("Buğday", "Arpa", "Mısır", "Çavdar", "Yulaf", "Pirinç", "Çeltik"),
        "Bakliyat" to listOf("Nohut", "Kuru Fasulye", "Mercimek", "Barbunya", "Bakla", "Börülce"),
        "Diğer" to listOf("Bal", "Yumurta", "Zeytinyağı", "Süt", "Peynir", "Fide", "Saman", "Yem")
    )

    private val TURKCE = Locale.forLanguageTag("tr-TR")

    data class Kalem(val ad: String, val ilanSayisi: Int)

    /**
     * Bir kategorinin ürünleri: katalogdakiler ve pazardaki ilanlardan gelenler; ilanı olanlar
     * en üstte (çoktan aza), sonra kataloğun kendi sırası.
     */
    fun kalemler(kategori: String, ilanlar: List<Urun>): List<Kalem> {
        val kategorideki = ilanlar.filter { it.kategori == kategori }
        val katalog = URUNLER[kategori].orEmpty()
        fun sayi(ad: String) = kategorideki.count { FiyatGecmisi.ayniUrunMu(ad, it.urunAdi) }
        val ekstra = kategorideki
            .map { it.urunAdi.trim().replaceFirstChar { c -> c.titlecase(TURKCE) } }
            .filter { ad -> ad.isNotBlank() && katalog.none { FiyatGecmisi.ayniUrunMu(it, ad) } }
            .distinctBy { MetinYardimcisi.aramaIcinDuzenle(it) }
        val hepsi = (katalog + ekstra).map { Kalem(it, sayi(it)) }
        return hepsi.withIndex()
            .sortedWith(compareByDescending<IndexedValue<Kalem>> { it.value.ilanSayisi }.thenBy { it.index })
            .map { it.value }
    }
}
