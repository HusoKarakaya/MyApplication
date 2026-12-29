package com.example.tarimpazari.ortak

/**
 * Bir ekranın veri durumu. ViewModel bunu yayınlar, Activity sadece çizer:
 * yükleniyor göstergesi, içerik ya da hata + tekrar dene.
 */
sealed class EkranDurumu<out T> {
    object Yukleniyor : EkranDurumu<Nothing>()
    data class Hazir<T>(val veri: T) : EkranDurumu<T>()
    data class Hata(val mesaj: String) : EkranDurumu<Nothing>()
}
