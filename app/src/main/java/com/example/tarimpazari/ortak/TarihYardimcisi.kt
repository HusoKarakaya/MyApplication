package com.example.tarimpazari.ortak

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Tarih biçimleri tek yerde. */
object TarihYardimcisi {

    const val BIR_GUN_MS = 24L * 60 * 60 * 1000

    private val TURKCE = Locale.forLanguageTag("tr-TR")

    /** İstatistiklerde gün anahtarı: "20261229" (cihazın saat dilimine göre). */
    fun gunAnahtari(zaman: Long): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(zaman))

    /** "20261229" -> "29 Ara" */
    fun anahtardanKisaGun(anahtar: String): String = try {
        val tarih = SimpleDateFormat("yyyyMMdd", Locale.US).parse(anahtar)
        if (tarih == null) anahtar else SimpleDateFormat("d MMM", TURKCE).format(tarih)
    } catch (e: Exception) {
        anahtar
    }

    /** Bugünden geriye [gunSayisi] günün anahtarları, eskiden yeniye. */
    fun sonGunler(gunSayisi: Int, simdi: Long = System.currentTimeMillis()): List<String> =
        (gunSayisi - 1 downTo 0).map { gunAnahtari(simdi - it * BIR_GUN_MS) }

    fun tarih(zaman: Long): String =
        if (zaman <= 0L) "" else SimpleDateFormat("dd.MM.yyyy", TURKCE).format(Date(zaman))

    fun tarihSaat(zaman: Long): String =
        if (zaman <= 0L) "" else SimpleDateFormat("dd.MM.yyyy HH:mm", TURKCE).format(Date(zaman))
}
