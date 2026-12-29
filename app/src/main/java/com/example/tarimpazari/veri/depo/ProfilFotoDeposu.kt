package com.example.tarimpazari.veri.depo

import com.example.tarimpazari.ortak.FotoGosterici
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Profil fotoğrafları: profilFotolari/{uid} -> {"veri": küçük JPEG (Base64), "tarih"}.
 * Firebase Storage kartlı plan istediği için ilan fotoğrafları gibi Firestore'da tutulur.
 * Giriş yapan herkes görebilir (satıcı profili, ilan detayı); sadece sahibi değiştirir.
 */
object ProfilFotoDeposu {

    const val KOLEKSIYON = "profilFotolari"

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    /** Aynı ekranda aynı kişinin fotoğrafı tekrar tekrar indirilmesin (uid -> fotoğraf ya da yok). */
    private val onbellek = HashMap<String, ByteArray?>()

    private fun benimId(): String = FirebaseAuth.getInstance().currentUser?.uid
        ?: throw IllegalStateException("Oturum bulunamadı")

    /** Kişinin profil fotoğrafı; yoksa null. */
    suspend fun getir(uid: String, onbellektenOku: Boolean = true): ByteArray? {
        if (uid.isBlank()) return null
        if (onbellektenOku && onbellek.containsKey(uid)) return onbellek[uid]
        val belge = db.collection(KOLEKSIYON).document(uid).get().await()
        val foto = if (belge.exists()) FotoGosterici.base64Coz(belge.getString("veri") ?: "") else null
        onbellek[uid] = foto
        return foto
    }

    suspend fun kaydet(base64: String) {
        val ben = benimId()
        db.collection(KOLEKSIYON).document(ben)
            .set(mapOf("veri" to base64, "tarih" to System.currentTimeMillis())).await()
        onbellek[ben] = FotoGosterici.base64Coz(base64)
    }

    suspend fun kaldir() {
        val ben = benimId()
        db.collection(KOLEKSIYON).document(ben).delete().await()
        onbellek[ben] = null
    }
}
