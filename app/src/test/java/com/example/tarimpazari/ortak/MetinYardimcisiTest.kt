package com.example.tarimpazari.ortak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetinYardimcisiTest {

    private fun d(s: String) = MetinYardimcisi.aramaIcinDuzenle(s)

    @Test
    fun izmirAramasiHerYazimdaEslesir() {
        assertEquals("izmir", d("İzmir"))
        assertEquals("izmir", d("İZMİR"))
        assertEquals("izmir", d("izmir"))
        assertEquals("izmir", d("IZMIR"))
        assertEquals("izmir", d("Izmır"))
    }

    @Test
    fun turkceHarflerSadelesir() {
        assertEquals("caglayan ilgin", d("Çağlayan Ilgın"))
        assertEquals("sanliurfa", d("Şanlıurfa"))
        assertEquals("gumushane", d("GÜMÜŞHANE"))
        assertEquals("igdir", d("Iğdır"))
    }

    @Test
    fun kelimeIcindeArama() {
        assertTrue(d("Domates (İzmir köyü)").contains(d("izmir")))
        assertTrue(d("Kırmızı Biber").contains(d("BİBER")))
    }

    @Test
    fun bosluklarKirpilir() {
        assertEquals("elma", d("  Elma  "))
    }
}
