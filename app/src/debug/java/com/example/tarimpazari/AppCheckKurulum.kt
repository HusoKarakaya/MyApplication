package com.example.tarimpazari

import android.content.Context
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Geliştirme sırasında App Check "debug" sağlayıcısı.
 * Uygulamayı ilk çalıştırdığında Logcat'te şu satırı ara:
 *   "DebugAppCheckProvider: Enter this debug secret into the allow list ..."
 * Oradaki kodu Firebase konsolu > App Check > Uygulamalar > Debug token'ları yönet kısmına ekle.
 * Bu kodu kimseyle paylaşma ve GitHub'a koyma.
 */
object AppCheckKurulum {
    fun kur() {
        FirebaseAppCheck.getInstance()
            .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }

    /**
     * Bu telefonun App Check debug kodu (Bağlantı testi ekranında kopyalanabilsin diye).
     * Debug sağlayıcısı kodu ilk token isteğinde üretip kendi ayar dosyasına yazar.
     * Bulunamazsa null döner; o zaman kod Logcat'teki "DebugAppCheckProvider" satırındadır.
     */
    fun debugKodu(context: Context): String? {
        val klasor = java.io.File(context.applicationInfo.dataDir, "shared_prefs")
        val dosyalar = klasor.listFiles { f -> f.name.startsWith("com.google.firebase.appcheck.debug.store") } ?: return null
        for (dosya in dosyalar) {
            val ayar = context.getSharedPreferences(dosya.name.removeSuffix(".xml"), Context.MODE_PRIVATE)
            ayar.all.forEach { (anahtar, deger) ->
                if (anahtar.contains("DEBUG_SECRET", ignoreCase = true) && deger is String && deger.isNotBlank()) return deger
            }
        }
        return null
    }
}
