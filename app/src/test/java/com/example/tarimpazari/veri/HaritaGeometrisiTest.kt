package com.example.tarimpazari.veri

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HaritaGeometrisiTest {

    // 0..10 kare ve içinde girintili bir "L" şekli
    private val kare = floatArrayOf(0f, 0f, 10f, 0f, 10f, 10f, 0f, 10f)
    private val lSekli = floatArrayOf(0f, 0f, 10f, 0f, 10f, 3f, 3f, 3f, 3f, 10f, 0f, 10f)

    @Test
    fun noktaIcindeMi() {
        assertTrue(HaritaGeometrisi.icindeMi(5f, 5f, kare))
        assertFalse(HaritaGeometrisi.icindeMi(11f, 5f, kare))
        assertTrue(HaritaGeometrisi.icindeMi(1f, 8f, lSekli))
        assertFalse(HaritaGeometrisi.icindeMi(7f, 7f, lSekli))
    }

    @Test
    fun alanVeAgirlikMerkezi() {
        assertEquals(100f, HaritaGeometrisi.alan(kare), 0.001f)
        val (x, y) = HaritaGeometrisi.agirlikMerkezi(kare)
        assertEquals(5f, x, 0.001f)
        assertEquals(5f, y, 0.001f)
    }

    @Test
    fun kuzeyYukaridaKalir() {
        // Enlem büyüdükçe ekranda yukarı (y küçülür); Ankara İzmir'den doğuda
        assertTrue(HaritaGeometrisi.y(41.0) < HaritaGeometrisi.y(37.0))
        assertTrue(HaritaGeometrisi.x(32.85) > HaritaGeometrisi.x(27.14))
    }
}
