package com.example.tarimpazari.veri

import com.example.tarimpazari.veri.IstatistikHesaplayici.Sayac
import com.example.tarimpazari.veri.IstatistikHesaplayici.SohbetOzeti
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IstatistikHesaplayiciTest {

    private val ilanlar = listOf(TestVerisi.ilan("a", ad = "Domates"), TestVerisi.ilan("b", ad = "Biber"))
    private val gunler = listOf("20261227", "20261228", "20261229")

    @Test
    fun toplamlarVeIlanSatirlari() {
        val ozet = IstatistikHesaplayici.hesapla(
            ilanlar = ilanlar,
            sayaclar = mapOf("a" to Sayac(10, 2), "b" to Sayac(40, -1)),
            gunlukToplam = mapOf("20261229" to 7L, "20261227" to 3L),
            gunler = gunler,
            teklifler = listOf(
                TestVerisi.teklif("a", "veli", TeklifDurumu.BEKLIYOR, 22.0),
                TestVerisi.teklif("a", "ayse", TeklifDurumu.KABUL, 24.0),
                TestVerisi.teklif("b", "can", TeklifDurumu.RED),
                TestVerisi.teklif("silinmis", "can", TeklifDurumu.BEKLIYOR)
            ),
            sohbetler = listOf(
                SohbetOzeti("a", "veli"), SohbetOzeti("a", "veli"), SohbetOzeti("a", "ayse"),
                SohbetOzeti("silinmis", "can")
            )
        )
        assertEquals(50L, ozet.toplamGoruntulenme)
        // Negatif favori sayacı (eski favoriler) sıfır sayılır
        assertEquals(2L, ozet.toplamFavori)
        // Silinmiş ilanın teklifi sayılmaz
        assertEquals(3, ozet.toplamTeklif)
        assertEquals(1, ozet.bekleyenTeklif)
        assertEquals(1, ozet.kabulEdilenTeklif)
        assertEquals(1, ozet.reddedilenTeklif)
        assertEquals(2, ozet.mesajlasanAlici)
        assertEquals(listOf(3L, 0L, 7L), ozet.gunluk.map { it.second })
        // En çok görüntülenen en üstte
        assertEquals(listOf("b", "a"), ozet.ilanlar.map { it.ilanId })
        val domates = ozet.ilanlar.first { it.ilanId == "a" }
        assertEquals(2, domates.teklif)
        assertEquals(24.0, domates.enYuksekTeklif!!, 0.0001)
        assertEquals(6, ozet.teklifOrani)
    }

    @Test
    fun bosVeri() {
        val ozet = IstatistikHesaplayici.hesapla(ilanlar, emptyMap(), emptyMap(), gunler, emptyList(), emptyList())
        assertEquals(0L, ozet.toplamGoruntulenme)
        assertNull(ozet.teklifOrani)
        assertNull(ozet.ilanlar.first().enYuksekTeklif)
        assertEquals(3, ozet.gunluk.size)
    }
}
