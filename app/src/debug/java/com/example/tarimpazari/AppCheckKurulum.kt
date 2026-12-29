package com.example.tarimpazari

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
}
