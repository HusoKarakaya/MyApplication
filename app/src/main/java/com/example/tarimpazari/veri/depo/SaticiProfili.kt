package com.example.tarimpazari.veri.depo

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Satıcının alıcılara gösterilen herkese açık bilgileri (ad soyad + telefon).
 *
 * Kişinin tüm bilgileri (adres, e-posta) "kullanicilar/{uid}" belgesinde durur ve güvenlik
 * kuralları gereği sadece kişinin kendisi okuyabilir. İlan detayında alıcıya gereken kısım
 * "saticilar/{uid}" belgesine kopyalanır.
 */
object SaticiProfili {

    const val KOLEKSIYON = "saticilar"

    data class Bilgi(val adSoyad: String, val telefon: String)

    /** Satıcının herkese açık bilgileri; belge yoksa null. */
    suspend fun getir(uid: String): Bilgi? {
        val belge = FirebaseFirestore.getInstance().collection(KOLEKSIYON).document(uid).get().await()
        if (!belge.exists()) return null
        return Bilgi(
            adSoyad = belge.getString("adSoyad")?.takeIf { it.isNotBlank() } ?: "Belirtilmemiş",
            telefon = belge.getString("telefon") ?: ""
        )
    }

    fun veri(adSoyad: String, telefon: String): Map<String, Any> =
        mapOf("adSoyad" to adSoyad, "telefon" to telefon)

    /**
     * Giriş yapan kullanıcının "kullanicilar" belgesindeki ad ve telefonu "saticilar"
     * belgesine kopyalar. Bu sürümden önce kayıt olan kullanıcıların satıcı profili
     * böylece ilk girişte otomatik oluşur. Hata olursa sessizce geçer (giriş engellenmez).
     */
    fun senkronizeEt(uid: String) {
        val db = FirebaseFirestore.getInstance()
        db.collection("kullanicilar").document(uid).get()
            .addOnSuccessListener { belge ->
                val adSoyad = belge.getString("adSoyad")
                val telefon = belge.getString("telefon")
                if (!adSoyad.isNullOrBlank() && !telefon.isNullOrBlank()) {
                    db.collection(KOLEKSIYON).document(uid).set(veri(adSoyad, telefon))
                }
            }
    }
}
