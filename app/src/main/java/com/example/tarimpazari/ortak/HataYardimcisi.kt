package com.example.tarimpazari.ortak

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Hataları kullanıcıya dürüst ve anlaşılır Türkçe açıklamalara çevirir.
 * Her şeye "internet yok" demek yerine gerçek sebebi (izin, kota, App Check, kapalı servis...)
 * söyler; teknik ayrıntı Logcat'e "TarimPazari" etiketiyle yazılır.
 */
object HataYardimcisi {

    const val ETIKET = "TarimPazari"

    /** Firestore ve genel hatalar. */
    fun aciklama(e: Throwable, islem: String = "İşlem"): String {
        Log.e(ETIKET, "$islem başarısız", e)
        agHatasi(e)?.let { return it }
        if (e is FirebaseFirestoreException) {
            return when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Firebase güvenlik kuralları buna izin vermedi. Firebase konsolunda en güncel firestore.rules yayınlanmalı."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Firebase sunucusuna şu an ulaşılamıyor. Biraz sonra tekrar dene."
                FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                    "Firestore bu sorgu için bir dizin (index) istiyor: ${kisa(e.message)}"
                else -> "$islem yapılamadı: ${kisa(e.message)}"
            }
        }
        return "$islem yapılamadı: ${kisa(e.message ?: e::class.simpleName)}"
    }

    /** Firebase AI Logic (Gemini) hataları. */
    fun yapayZekaHatasi(e: Throwable): String {
        Log.e(ETIKET, "Yapay zeka kontrolü başarısız", e)
        val teknik = "\n\nTeknik ayrıntı: ${e::class.simpleName}: ${kisa(e.message)}" +
            (e.cause?.let { " / ${it::class.simpleName}: ${kisa(it.message)}" } ?: "")
        return yapayZekaSebebi(e) + teknik
    }

    private fun yapayZekaSebebi(e: Throwable): String {
        agHatasi(e)?.let { return it }
        val tur = e::class.simpleName ?: ""
        val ileti = (e.message ?: "") + " " + (e.cause?.message ?: "")
        val kucuk = ileti.lowercase()
        return when {
            tur == "ServiceDisabledException" || "has not been used" in kucuk || "is disabled" in kucuk ->
                "Firebase AI Logic projede açık değil. Firebase konsolu > AI Logic > Başlayın ile Gemini Developer API'yi aç."
            "app check" in kucuk || "appcheck" in kucuk || "app_check" in kucuk || "attestation" in kucuk ->
                "App Check isteği reddetti. Firebase konsolu > App Check > APIs'te Firebase AI Logic için zorunlu kılma kapalı olmalı."
            "unauthenticated" in kucuk || "401" in kucuk || "permission_denied" in kucuk || "403" in kucuk ->
                "Yapay zeka isteği yetki hatası aldı. Firebase konsolunda AI Logic > Başlayın ile Gemini Developer API kurulmuş olmalı; API anahtarı kısıtlıysa \"Firebase AI Logic API\" izinli listede olmalı."
            tur == "InvalidAPIKeyException" || "api key" in kucuk || "api_key" in kucuk || "blocked" in kucuk ->
                "Firebase API anahtarı bu isteği engelledi. Google Cloud konsolunda anahtarın kısıtlamalarını (paket adı ve SHA-1) kontrol et."
            tur == "QuotaExceededException" || "quota" in kucuk || "resource_exhausted" in kucuk || "429" in kucuk ->
                "Yapay zekanın ücretsiz kotası şu an dolu. Birkaç dakika sonra tekrar dene."
            tur == "UnsupportedUserLocationException" || "location" in kucuk && "not supported" in kucuk ->
                "Gemini bu bölgede kullanılamıyor."
            "not found" in kucuk || "404" in kucuk ->
                "Yapay zeka modeli bulunamadı. Moderasyon.MODEL_ADI içindeki model adı güncellenmeli."
            tur == "RequestTimeoutException" ->
                "Yapay zeka zamanında yanıt vermedi. Tekrar dene."
            tur == "ServiceConnectionHandshakeFailedException" ->
                "Yapay zeka sunucusuyla güvenli bağlantı kurulamadı. Telefonun tarih ve saati doğru mu?"
            else -> "Yapay zeka kontrolü yapılamadı ($tur): ${kisa(ileti)}"
        }
    }

    /** Gerçekten internet sorunu ise açıklama, değilse null. */
    private fun agHatasi(e: Throwable): String? {
        var h: Throwable? = e
        while (h != null) {
            when (h) {
                is UnknownHostException, is ConnectException ->
                    return "İnternete bağlanılamadı. Telefonun internet bağlantısını kontrol et."
                is SocketTimeoutException -> return "Sunucu zamanında yanıt vermedi. Tekrar dene."
                is SSLException -> return "Güvenli bağlantı kurulamadı. Telefonun tarih ve saati doğru mu?"
                is IOException -> if (h.message?.contains("unexpected end", true) == true) {
                    return "Bağlantı yarıda kesildi. Tekrar dene."
                }
            }
            h = h.cause
        }
        return null
    }

    private fun kisa(metin: String?): String = (metin ?: "bilinmeyen hata").trim().take(200)
}
