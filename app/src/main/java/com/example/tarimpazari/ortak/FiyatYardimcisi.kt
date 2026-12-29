package com.example.tarimpazari.ortak

object FiyatYardimcisi {

    /**
     * Fiyatlar Firestore'da metin olarak tutuluyor ("25", "25,5", "1.250"). Sıralama için sayıya çevirir.
     * Türkçe yazımda virgül ondalık ayırıcıdır; nokta binlik ayırıcı kabul edilir.
     */
    fun sayiyaCevir(fiyat: String): Double? {
        val temiz = fiyat.trim().replace(" ", "").replace("TL", "", ignoreCase = true)
        if (temiz.isEmpty()) return null
        val normal = when {
            temiz.contains(',') -> temiz.replace(".", "").replace(',', '.')
            // "1.250" gibi tam üç haneli gruplar binlik ayırıcıdır
            Regex("""^\d{1,3}(\.\d{3})+$""").matches(temiz) -> temiz.replace(".", "")
            else -> temiz
        }
        return normal.toDoubleOrNull()
    }
}
