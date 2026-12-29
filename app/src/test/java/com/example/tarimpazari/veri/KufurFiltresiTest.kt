package com.example.tarimpazari.veri

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KufurFiltresiTest {

    @Test
    fun acikKufurlerYakalanir() {
        listOf(
            "amk ne biçim fiyat bu", "Siktir git", "s.i.k.t.i.r", "SİİİKTİR", "seni gerizekalı",
            "şerefsiz adam", "aq", "0r0spu", "salak mısın", "Pezevenk"
        ).forEach { assertTrue(it, KufurFiltresi.kufurVarMi(it)) }
    }

    @Test
    fun masumTarimMesajlariGecer() {
        listOf(
            "Domatesin kilosu kaç?", "Sık sık ilan veriyor musunuz?", "Kasalar sıkıştı, yarın gelirim",
            "Hava puslu, hasat cumartesi", "Hıyar ve biber de var mı?", "Eşek arısı çok bu sene",
            "Malınız çok güzel", "Şikâyetim yok, teşekkürler", "Amin, kolay gelsin", "Piknik dönüşü uğrarım",
            "15 kasa alırım, 300 TL olur mu?", "Ananın tarlası mı orası?"
        ).forEach { assertFalse(it, KufurFiltresi.kufurVarMi(it)) }
    }

    @Test
    fun kisaZararsizMesajlarYapayZekayaGitmez() {
        assertTrue(KufurFiltresi.denetimGereksiz("ok"))
        assertTrue(KufurFiltresi.denetimGereksiz("Tamam!"))
        assertTrue(KufurFiltresi.denetimGereksiz("Teşekkürler."))
        assertTrue(KufurFiltresi.denetimGereksiz("250"))
        assertFalse(KufurFiltresi.denetimGereksiz("Kartının arkasındaki 3 haneyi yazar mısın"))
    }
}
