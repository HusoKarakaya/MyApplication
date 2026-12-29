package com.example.tarimpazari

import android.app.Application
import com.google.firebase.FirebaseApp

class TarimPazariApp : Application() {

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        // App Check şimdilik kapalı: Firebase konsolunda kayıtlı olmadığı için jeton alınamıyor
        // ve yapay zeka isteklerini bozabiliyor. Konsolda App Check kurulunca true yapılır.
        // Debug derlemede "debug", yayın derlemesinde "Play Integrity" sağlayıcısı kurulur
        // (src/debug ve src/release klasörlerindeki AppCheckKurulum dosyaları).
        if (APP_CHECK_KULLAN) AppCheckKurulum.kur()
    }

    companion object {
        const val APP_CHECK_KULLAN = false
    }
}
