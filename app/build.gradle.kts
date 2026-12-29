import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.tarimpazari"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.tarimpazari"
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "1.3"

        // Harita için isteğe bağlı CARTO anahtarı: local.properties dosyasına
        // carto.anahtar=... satırı eklenir (bu dosya GitHub'a gönderilmez).
        val yerel = Properties()
        val yerelDosya = rootProject.file("local.properties")
        if (yerelDosya.exists()) yerelDosya.inputStream().use { yerel.load(it) }
        manifestPlaceholders["cartoAnahtari"] = yerel.getProperty("carto.anahtar", "")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    // Firebase (sürümleri BoM belirler).
    // 33.16.0 bilerek seçildi: daha yeni BoM'lar (34+/35+) yeni AndroidX ve Kotlin sürümleri
    // getiriyor; projedeki Android Gradle eklentisi (8.7.3) ve Kotlin 2.2 ile derlenmiyor.
    // Bu sürüm Firebase AI Logic'i (firebase-ai 16.2.0) de içeriyor.
    implementation(platform("com.google.firebase:firebase-bom:33.16.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    // Yapay zeka ile ilan denetimi (Firebase AI Logic, Gemini Developer API)
    implementation("com.google.firebase:firebase-ai")
    // App Check: Gemini'yi sadece bu uygulamanın kullanabilmesi için
    implementation("com.google.firebase:firebase-appcheck-playintegrity")
    debugImplementation("com.google.firebase:firebase-appcheck-debug")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.coordinatorlayout:coordinatorlayout:1.2.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.viewpager2:viewpager2:1.1.0")
    // MVVM: ViewModel (viewModelScope) ve ekranlarda lifecycleScope/repeatOnLifecycle.
    // 2.6.2 bilerek seçildi: AGP 8.7.3 ve Kotlin 2.0 ile uyumlu, eski ama kararlı sürüm.
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // Coroutine'ler ve Firebase Task'larını await() ile beklemek için
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    // Fotoğrafları arka planda çözüp önbellekleyen resim kütüphanesi
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // Harita: OpenStreetMap (API anahtarı ve faturalandırma gerektirmez)
    implementation("org.osmdroid:osmdroid-android:6.1.20")

    testImplementation("junit:junit:4.13.2")
}
