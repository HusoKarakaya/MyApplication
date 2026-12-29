package com.example.tarimpazari.veri

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuvenilirSaticiTest {

    @Test
    fun enAzUcDegerlendirmeVeDortPuanGerekir() {
        assertTrue(GuvenilirSatici.mi(4.0, 3))
        assertTrue(GuvenilirSatici.mi(4.8, 20))
        assertFalse(GuvenilirSatici.mi(5.0, 2))
        assertFalse(GuvenilirSatici.mi(3.9, 10))
        assertFalse(GuvenilirSatici.mi(0.0, 0))
    }
}
