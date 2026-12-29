package com.example.tarimpazari

import android.app.Application
import com.google.firebase.FirebaseApp

class TarimPazariApp : Application() {

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        // Debug derlemede "debug", yayın derlemesinde "Play Integrity" sağlayıcısı kurulur
        // (src/debug ve src/release klasörlerindeki AppCheckKurulum dosyaları).
        AppCheckKurulum.kur()
    }
}
