package com.example.tarimpazari.veri.depo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

/**
 * Yönetici işlemleri. Bir kullanıcıyı yönetici yapmak için Firebase konsolunda
 * "yoneticiler" koleksiyonuna, belge kimliği o kullanıcının UID'si olan boş bir belge eklenir.
 * Uygulamadan kimse kendini yönetici yapamaz (bkz. firestore.rules).
 */
object YoneticiDeposu {

    data class Sikayet(
        val id: String,
        val ilanId: String,
        val sebep: String,
        val tarih: Long,
        val acik: Boolean
    )

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    suspend fun yoneticiMiyim(): Boolean {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return false
        return try {
            db.collection("yoneticiler").document(uid).get().await().exists()
        } catch (e: Exception) {
            false
        }
    }

    suspend fun sikayetleriGetir(): List<Sikayet> =
        db.collection("sikayetler")
            .orderBy("tarih", Query.Direction.DESCENDING)
            .limit(200)
            .get().await()
            .documents.map {
                Sikayet(
                    id = it.id,
                    ilanId = it.getString("ilanId") ?: "",
                    sebep = it.getString("sebep") ?: "",
                    tarih = it.getLong("tarih") ?: 0L,
                    acik = it.getString("durum") != "incelendi"
                )
            }

    suspend fun sikayetiKapat(sikayetId: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        db.collection("sikayetler").document(sikayetId).update(
            mapOf(
                "durum" to "incelendi",
                "inceleyen" to uid,
                "incelemeTarihi" to System.currentTimeMillis()
            )
        ).await()
    }

    /** İlanı (fotoğraflarıyla) kaldırır ve o ilana ait açık şikâyetleri kapatır. */
    suspend fun ilaniKaldir(ilanId: String, sikayetler: List<Sikayet>) {
        IlanDeposu.ilaniSil(ilanId)
        sikayetler.filter { it.ilanId == ilanId && it.acik }.forEach { sikayetiKapat(it.id) }
    }
}
