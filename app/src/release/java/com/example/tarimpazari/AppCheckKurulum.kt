package com.example.tarimpazari

import android.content.Context
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/** Yayın derlemesinde App Check, Google Play Integrity ile çalışır. */
object AppCheckKurulum {
    fun kur() {
        FirebaseAppCheck.getInstance()
            .installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
    }

    /** Yayın sürümünde debug kodu yoktur. */
    @Suppress("UNUSED_PARAMETER")
    fun debugKodu(context: Context): String? = null
}
