package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.TarihYardimcisi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YoneticiIstatistigiTest {

    private val gun = TarihYardimcisi.BIR_GUN_MS
    private val simdi = 1_767_000_000_000L

    @Test
    fun sayilarVeDagilimlar() {
        val ilanlar = listOf(
            TestVerisi.ilan("1", ad = "Domates", sehir = "İzmir", tarih = simdi),
            TestVerisi.ilan("2", ad = "domates ", sehir = "İzmir", tarih = simdi - gun),
            TestVerisi.ilan("3", ad = "Elma", kategori = "Meyve", sehir = "Isparta", tarih = simdi - 2 * gun),
            TestVerisi.ilan("eski", ad = "Biber", sehir = "Antalya", tarih = simdi - 40 * gun)
        )
        val gunler = TarihYardimcisi.sonGunler(3, simdi)
        val o = YoneticiIstatistigi.hesapla(
            kullaniciSayisi = 7,
            ilanlar = ilanlar,
            teklifDurumlari = listOf(TeklifDurumu.BEKLIYOR, TeklifDurumu.KABUL, TeklifDurumu.KABUL, TeklifDurumu.RED),
            sikayetAcikMi = listOf(true, false, true),
            gunler = gunler,
            simdi = simdi
        )
        assertEquals(7, o.kullaniciSayisi)
        assertEquals(4, o.toplamIlan)
        assertEquals(3, o.aktifIlan)
        assertEquals(1, o.suresiDolanIlan)
        assertEquals(3, o.sonHaftaIlan)
        assertEquals(listOf(1, 2, 1, 0), o.teklifDurumlari)
        assertEquals(67, o.kabulOrani)
        assertEquals(2, o.acikSikayet)
        assertEquals(3, o.toplamSikayet)
        // Süresi dolan ilan dağılımlara girmez; "domates " ile "Domates" aynı ürün
        assertEquals(listOf("Sebze" to 2L, "Meyve" to 1L), o.kategoriler)
        assertEquals(listOf("Domates" to 2L, "Elma" to 1L), o.urunler)
        assertEquals(listOf("İzmir" to 2L, "Isparta" to 1L), o.sehirler)
        assertEquals(listOf(1L, 1L, 1L), o.gunlukIlan.map { it.second })
    }

    @Test
    fun yanitYoksaKabulOraniYok() {
        val o = YoneticiIstatistigi.hesapla(0, emptyList(), listOf(TeklifDurumu.BEKLIYOR), emptyList(), emptyList(), simdi)
        assertNull(o.kabulOrani)
        assertEquals(emptyList<Pair<String, Long>>(), o.urunler)
    }

    @Test
    fun enFazlaBesKalemGosterilir() {
        val adlar = listOf("a", "b", "c", "d", "e", "f", "a")
        val sonuc = YoneticiIstatistigi.sirala(adlar, 5)
        assertEquals(5, sonuc.size)
        assertEquals("A" to 2L, sonuc.first())
    }
}
