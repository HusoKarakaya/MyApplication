package com.example.tarimpazari.ortak

import java.util.Locale

object MetinYardimcisi {

    private val TURKCE = Locale.forLanguageTag("tr-TR")

    /**
     * Aramada karşılaştırmak için metni sadeleştirir: Türkçe kurallarıyla küçük harfe çevirir
     * ve Türkçe harfleri Latin karşılıklarına indirir.
     *
     * Eski sürümde `lowercase()` Türkçe kuralları kullanmadığı için "İzmir" -> "i̇zmir"
     * (i + birleşik nokta) oluyordu ve "izmir" araması "İzmir" ilanlarını bulamıyordu.
     *
     * Örnek: "İZMİR", "izmir", "Izmır" -> "izmir";  "Çağlayan Ilgın" -> "caglayan ilgin"
     */
    fun aramaIcinDuzenle(metin: String): String {
        return metin
            .trim()
            .lowercase(TURKCE)
            .replace("\u0307", "") // olası birleşik nokta (i̇) kalıntısı
            .replace('ı', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')
            .replace('â', 'a')
            .replace('î', 'i')
            .replace('û', 'u')
    }
}
