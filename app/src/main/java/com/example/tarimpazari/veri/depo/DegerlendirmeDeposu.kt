package com.example.tarimpazari.veri.depo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Satıcı değerlendirmeleri: degerlendirmeler/{saticiId}_{puanlayanId}
 * Bir kullanıcı bir satıcıya tek değerlendirme yapar; tekrar yaparsa öncekinin üzerine yazılır.
 */
object DegerlendirmeDeposu {

    const val KOLEKSIYON = "degerlendirmeler"

    data class Degerlendirme(
        val puanlayanId: String,
        val puanlayanAdi: String,
        val puan: Int,
        val yorum: String,
        val tarih: Long
    )

    data class Ozet(val ortalama: Double, val sayi: Int, val liste: List<Degerlendirme>)

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    fun belgeId(saticiId: String, puanlayanId: String) = "${saticiId}_$puanlayanId"

    suspend fun ozetGetir(saticiId: String): Ozet {
        val sonuc = db.collection(KOLEKSIYON).whereEqualTo("saticiId", saticiId).get().await()
        val liste = sonuc.documents.map {
            Degerlendirme(
                puanlayanId = it.getString("puanlayanId") ?: "",
                puanlayanAdi = it.getString("puanlayanAdi") ?: "Kullanıcı",
                puan = (it.getLong("puan") ?: 0L).toInt(),
                yorum = it.getString("yorum") ?: "",
                tarih = it.getLong("tarih") ?: 0L
            )
        }.sortedByDescending { it.tarih }
        val ortalama = if (liste.isEmpty()) 0.0 else liste.map { it.puan }.average()
        return Ozet(ortalama, liste.size, liste)
    }

    suspend fun kaydet(saticiId: String, puan: Int, yorum: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("Oturum bulunamadı")
        // Yorumda adının görünmesi için kendi profilindeki ad soyad kullanılır
        val ad = try {
            db.collection("kullanicilar").document(uid).get().await().getString("adSoyad")
        } catch (e: Exception) {
            null
        }
        db.collection(KOLEKSIYON).document(belgeId(saticiId, uid)).set(
            mapOf(
                "saticiId" to saticiId,
                "puanlayanId" to uid,
                "puanlayanAdi" to (ad?.takeIf { it.isNotBlank() } ?: "Kullanıcı"),
                "puan" to puan,
                "yorum" to yorum,
                "tarih" to System.currentTimeMillis()
            )
        ).await()
    }

    /** 4.5 -> "★★★★½" yerine sade gösterim: "4,5 ★ (12)" */
    fun yaziyaCevir(ozet: Ozet): String =
        if (ozet.sayi == 0) "Henüz değerlendirme yok"
        else String.format(java.util.Locale.forLanguageTag("tr-TR"), "%.1f ★  (%d değerlendirme)", ozet.ortalama, ozet.sayi)
}
