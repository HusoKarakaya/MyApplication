package com.example.tarimpazari.veri.depo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Kullanıcıların uygunsuz bulduğu ilanları bildirmesi: sikayetler/{otomatikId}.
 * Şikâyetleri sadece Firebase konsolundan (yönetici) görebilir; uygulama içinden okunamaz.
 */
object SikayetDeposu {

    val SEBEPLER = listOf(
        "Uygunsuz veya alakasız fotoğraf",
        "Yanıltıcı ya da sahte ilan",
        "Dolandırıcılık şüphesi",
        "Hakaret veya uygunsuz yazı",
        "Diğer"
    )

    suspend fun sikayetEt(ilanId: String, sebep: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("Oturum bulunamadı")
        FirebaseFirestore.getInstance().collection("sikayetler").add(
            mapOf(
                "ilanId" to ilanId,
                "sikayetEden" to uid,
                "sebep" to sebep,
                "tarih" to System.currentTimeMillis()
            )
        ).await()
    }
}
