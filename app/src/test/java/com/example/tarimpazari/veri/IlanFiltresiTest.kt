package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.SehirKoordinatlari
import com.example.tarimpazari.veri.IlanFiltresi.Kriter
import com.example.tarimpazari.veri.IlanFiltresi.Siralama
import org.junit.Assert.assertEquals
import org.junit.Test

class IlanFiltresiTest {

    private val ilanlar = listOf(
        TestVerisi.ilan("1", ad = "Domates", sehir = "İzmir", fiyat = "25", tarih = 3),
        TestVerisi.ilan("2", ad = "Elma", kategori = "Meyve", sehir = "Isparta", fiyat = "18,5", tarih = 2),
        TestVerisi.ilan("3", ad = "Biber", cins = "İnce sivri", sehir = "Antalya", fiyat = "pazarlık", tarih = 1),
        TestVerisi.ilan("4", ad = "Buğday", kategori = "Tahıl", sehir = "Konya", fiyat = "1.250", tarih = 4)
    )

    private fun idler(kriter: Kriter) = IlanFiltresi.uygula(ilanlar, kriter, simdi = 10L).map { it.ilanId }

    @Test
    fun varsayilanEnYeniOnce() {
        assertEquals(listOf("4", "1", "2", "3"), idler(Kriter()))
    }

    @Test
    fun turkceHarflerleArama() {
        // "izmir" araması "İzmir" ilanını bulmalı; "ince" araması cinste geçen "İnce"yi
        assertEquals(listOf("1"), idler(Kriter(aranan = "izmir")))
        assertEquals(listOf("3"), idler(Kriter(aranan = "ince")))
        assertEquals(listOf("4"), idler(Kriter(aranan = "BUĞDAY")))
    }

    @Test
    fun kategoriVeSehirFiltresi() {
        assertEquals(listOf("2"), idler(Kriter(kategori = "Meyve")))
        assertEquals(listOf("2"), idler(Kriter(sehir = "Isparta")))
        assertEquals(emptyList<String>(), idler(Kriter(kategori = "Meyve", sehir = "İzmir")))
    }

    @Test
    fun fiyataGoreSiralama() {
        // Okunamayan fiyat ("pazarlık") ucuzdan pahalıya sıralamada sona gider
        assertEquals(listOf("2", "1", "4", "3"), idler(Kriter(siralama = Siralama.FIYAT_ARTAN)))
        assertEquals(listOf("4", "1", "2", "3"), idler(Kriter(siralama = Siralama.FIYAT_AZALAN)))
    }

    @Test
    fun yakinlikSiralamasi() {
        val izmir = SehirKoordinatlari.KONUMLAR.getValue("İzmir")
        assertEquals("1", idler(Kriter(siralama = Siralama.YAKIN, konum = izmir)).first())
        // Konum yoksa sıra değişmez
        assertEquals(ilanlar.map { it.ilanId }, idler(Kriter(siralama = Siralama.YAKIN)))
    }

    @Test
    fun suresiDolanIlanGosterilmez() {
        val gun = 24L * 60 * 60 * 1000
        val simdi = 100 * gun
        val eski = TestVerisi.ilan("eski", tarih = simdi - 31 * gun)
        val yenilenen = TestVerisi.ilan("yenilenen", tarih = simdi - 60 * gun).apply { yenilenmeTarihi = simdi - 2 * gun }
        val taze = TestVerisi.ilan("taze", tarih = simdi - 5 * gun)
        val sonuc = IlanFiltresi.uygula(listOf(eski, yenilenen, taze), Kriter(), simdi).map { it.ilanId }
        // Yenilenen ilan en yeni sayılır
        assertEquals(listOf("yenilenen", "taze"), sonuc)
        assertEquals(0, eski.kalanGun(simdi))
        assertEquals(25, taze.kalanGun(simdi))
    }

    @Test
    fun kayitliAramaninYeniIlanlari() {
        val kriter = Kriter(aranan = "domates", sehir = "İzmir")
        val liste = listOf(
            TestVerisi.ilan("eski", tarih = 5),
            TestVerisi.ilan("yeni", tarih = 20),
            TestVerisi.ilan("baska-sehir", sehir = "Ankara", tarih = 30)
        )
        assertEquals(listOf("yeni"), IlanFiltresi.yeniIlanlar(liste, kriter, sonBakis = 10, simdi = 40).map { it.ilanId })
        assertEquals("domates · İzmir", IlanFiltresi.baslik(kriter))
        assertEquals("Tüm ilanlar", IlanFiltresi.baslik(Kriter()))
    }
}
