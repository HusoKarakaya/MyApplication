package com.example.tarimpazari.veri

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrunKataloguTest {

    @Test
    fun ilaniOlanUrunlerEnUstte() {
        val ilanlar = listOf(
            TestVerisi.ilan("1", ad = "Biber"),
            TestVerisi.ilan("2", ad = "biber sivri"),
            TestVerisi.ilan("3", ad = "Domates"),
            TestVerisi.ilan("4", ad = "Elma", kategori = "Meyve")
        )
        val kalemler = UrunKatalogu.kalemler("Sebze", ilanlar)
        assertEquals(UrunKatalogu.Kalem("Biber", 2), kalemler[0])
        assertEquals(UrunKatalogu.Kalem("Domates", 1), kalemler[1])
        assertTrue(kalemler.drop(2).all { it.ilanSayisi == 0 })
    }

    @Test
    fun katalogdaOlmayanUrunEklenir() {
        val ilanlar = listOf(TestVerisi.ilan("1", ad = "enginar"), TestVerisi.ilan("2", ad = "Enginar"))
        val kalemler = UrunKatalogu.kalemler("Sebze", ilanlar)
        assertEquals(UrunKatalogu.Kalem("Enginar", 2), kalemler.first())
        assertEquals(1, kalemler.count { it.ad == "Enginar" })
    }
}
