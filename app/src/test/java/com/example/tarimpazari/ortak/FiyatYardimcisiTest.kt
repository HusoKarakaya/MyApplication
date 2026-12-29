package com.example.tarimpazari.ortak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FiyatYardimcisiTest {

    @Test
    fun turkceFiyatYazimlari() {
        assertEquals(25.0, FiyatYardimcisi.sayiyaCevir("25")!!, 0.0001)
        assertEquals(25.5, FiyatYardimcisi.sayiyaCevir("25,5")!!, 0.0001)
        assertEquals(25.5, FiyatYardimcisi.sayiyaCevir("25.5")!!, 0.0001)
        assertEquals(1250.0, FiyatYardimcisi.sayiyaCevir("1.250")!!, 0.0001)
        assertEquals(1250.75, FiyatYardimcisi.sayiyaCevir("1.250,75")!!, 0.0001)
        assertEquals(40.0, FiyatYardimcisi.sayiyaCevir(" 40 TL ")!!, 0.0001)
    }

    @Test
    fun gecersizFiyat() {
        assertNull(FiyatYardimcisi.sayiyaCevir(""))
        assertNull(FiyatYardimcisi.sayiyaCevir("pazarlık"))
    }
}
