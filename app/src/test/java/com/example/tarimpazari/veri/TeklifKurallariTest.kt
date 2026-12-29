package com.example.tarimpazari.veri

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeklifKurallariTest {

    private fun gecerli(fiyat: String, miktar: String = "", not: String = "") =
        TeklifKurallari.dogrula(fiyat, miktar, not) as TeklifKurallari.Sonuc.Gecerli

    private fun hataAlani(fiyat: String, miktar: String = "", not: String = "") =
        (TeklifKurallari.dogrula(fiyat, miktar, not) as TeklifKurallari.Sonuc.Gecersiz).alan

    @Test
    fun gecerliTeklif() {
        val sonuc = gecerli("22,5", "100", "  Hafta sonu alırım  ")
        assertEquals(22.5, sonuc.fiyat, 0.0001)
        assertEquals(100.0, sonuc.miktar!!, 0.0001)
        assertEquals("Hafta sonu alırım", sonuc.aciklama)
    }

    @Test
    fun miktarIstegeBagli() {
        assertNull(gecerli("30").miktar)
    }

    @Test
    fun hataliAlanlarBulunur() {
        assertEquals(TeklifKurallari.Alan.FIYAT, hataAlani(""))
        assertEquals(TeklifKurallari.Alan.FIYAT, hataAlani("0"))
        assertEquals(TeklifKurallari.Alan.FIYAT, hataAlani("pazarlık"))
        assertEquals(TeklifKurallari.Alan.FIYAT, hataAlani("20000000"))
        assertEquals(TeklifKurallari.Alan.MIKTAR, hataAlani("20", "çok"))
        assertEquals(TeklifKurallari.Alan.MIKTAR, hataAlani("20", "0"))
        assertEquals(TeklifKurallari.Alan.ACIKLAMA, hataAlani("20", "", "x".repeat(301)))
    }

    @Test
    fun ilanFiyatinaGoreKarsilastirma() {
        assertEquals("İlan fiyatının %10 altında", TeklifKurallari.ilanFiyatinaGore(45.0, "50"))
        assertEquals("İlan fiyatının %20 üstünde", TeklifKurallari.ilanFiyatinaGore(60.0, "50"))
        assertEquals("İlan fiyatıyla aynı", TeklifKurallari.ilanFiyatinaGore(50.0, "50"))
        assertNull(TeklifKurallari.ilanFiyatinaGore(50.0, "pazarlıklı"))
    }

    @Test
    fun turkceSayiYazisi() {
        assertEquals("25", TeklifKurallari.sayiYazisi(25.0))
        assertEquals("25,5", TeklifKurallari.sayiYazisi(25.5))
        assertEquals("1.250,75", TeklifKurallari.sayiYazisi(1250.75))
        assertEquals("1.000", TeklifKurallari.sayiYazisi(1000.0))
        assertTrue(TeklifKurallari.sayiYazisi(0.333).startsWith("0,33"))
    }
}
