package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.TarihYardimcisi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FiyatGecmisiTest {

    private val gun = TarihYardimcisi.BIR_GUN_MS
    private val simdi = 1_767_000_000_000L // Aralık 2025

    @Test
    fun ayniUrunAdlariEslesir() {
        assertTrue(FiyatGecmisi.ayniUrunMu("Domates", "domates salkım"))
        assertTrue(FiyatGecmisi.ayniUrunMu("biber", "Biber Sivri"))
        assertFalse(FiyatGecmisi.ayniUrunMu("Domates", "Biber"))
        assertFalse(FiyatGecmisi.ayniUrunMu("ay", "ayva"))
    }

    @Test
    fun kgFiyatiBirimeGoreHesaplanir() {
        assertEquals(25.0, FiyatGecmisi.kgFiyati(TestVerisi.ilan("1", fiyat = "25"))!!, 0.001)
        assertEquals(12.5, FiyatGecmisi.kgFiyati(TestVerisi.ilan("2", fiyat = "12500").copy(birim = "Ton"))!!, 0.001)
        assertNull(FiyatGecmisi.kgFiyati(TestVerisi.ilan("3").copy(birim = "Çuval")))
        assertNull(FiyatGecmisi.kgFiyati(TestVerisi.ilan("4", fiyat = "abc")))
    }

    @Test
    fun gunlukOrtalamalarVeOzet() {
        val bugun = TarihYardimcisi.gunAnahtari(simdi)
        val dun = TarihYardimcisi.gunAnahtari(simdi - gun)
        val ilanlar = listOf(
            TestVerisi.ilan("a", fiyat = "20", tarih = simdi),
            TestVerisi.ilan("b", fiyat = "30", tarih = simdi),
            TestVerisi.ilan("c", fiyat = "10", tarih = simdi - gun),
            TestVerisi.ilan("eski", fiyat = "99", tarih = simdi - 100 * gun),
            TestVerisi.ilan("baska", ad = "Biber", fiyat = "50", tarih = simdi)
        )
        val ozet = FiyatGecmisi.hesapla(
            "Domates", ilanlar, mapOf(dun to 18.0, bugun to 22.0), "DOMATES", listOf(dun, bugun), simdi
        )
        assertEquals(3, ozet.ilanSayisi)
        assertEquals(20.0, ozet.ilanOrtalamasi!!, 0.001)
        assertEquals(10.0, ozet.enDusukIlan!!, 0.001)
        assertEquals(30.0, ozet.enYuksekIlan!!, 0.001)
        assertEquals(22.0, ozet.sonHal!!, 0.001)
        assertEquals(10.0, ozet.gunler[0].ilanOrtalamasi!!, 0.001)
        assertEquals(25.0, ozet.gunler[1].ilanOrtalamasi!!, 0.001)
        assertEquals(18.0, ozet.gunler[0].halOrtalamasi!!, 0.001)
    }

    @Test
    fun veriYoksaBosOzet() {
        val ozet = FiyatGecmisi.hesapla("Domates", emptyList(), emptyMap(), null, listOf("20251229"), simdi)
        assertEquals(0, ozet.ilanSayisi)
        assertNull(ozet.ilanOrtalamasi)
        assertNull(ozet.sonHal)
        assertNull(ozet.gunler.single().ilanOrtalamasi)
    }
}
