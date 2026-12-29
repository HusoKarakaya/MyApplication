package com.example.tarimpazari.veri.depo

import com.example.tarimpazari.veri.Urun
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Favori ilanlar: kullanicilar/{uid}/favoriler/{ilanId} -> {"eklenmeTarihi": ...}
 * Her kullanıcı sadece kendi favorilerini görür (bkz. firestore.rules).
 */
object FavoriDeposu {

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    private fun favoriler() = FirebaseAuth.getInstance().currentUser?.uid?.let {
        db.collection("kullanicilar").document(it).collection("favoriler")
    }

    suspend fun favorideMi(ilanId: String): Boolean =
        favoriler()?.document(ilanId)?.get()?.await()?.exists() ?: false

    suspend fun ekle(ilanId: String) {
        favoriler()?.document(ilanId)
            ?.set(mapOf("eklenmeTarihi" to System.currentTimeMillis()))?.await()
    }

    suspend fun cikar(ilanId: String) {
        favoriler()?.document(ilanId)?.delete()?.await()
    }

    /** Favori ilanları (silinmiş ilanlar atlanır), en son eklenen en üstte. */
    suspend fun favoriIlanlar(): List<Urun> {
        val koleksiyon = favoriler() ?: return emptyList()
        val favoriBelgeleri = koleksiyon.get().await().documents
            .sortedByDescending { it.getLong("eklenmeTarihi") ?: 0L }
        val idler = favoriBelgeleri.map { it.id }
        if (idler.isEmpty()) return emptyList()

        // Firestore "in" sorgusu en fazla 30 değer alır; 30'arlı gruplar hâlinde oku
        val ilanlar = HashMap<String, Urun>()
        for (grup in idler.chunked(30)) {
            val sonuc = db.collection(IlanDeposu.ILANLAR)
                .whereIn(FieldPath.documentId(), grup)
                .get().await()
            sonuc.documents.forEach { ilanlar[it.id] = Urun.belgedenOlustur(it) }
        }
        return idler.mapNotNull { ilanlar[it] }
    }
}
