package com.example.tarimpazari.veri.depo

import com.example.tarimpazari.veri.TeklifDurumu
import com.example.tarimpazari.veri.Urun
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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

    /** Yönetici istatistikleri için ham veriler. */
    data class IstatistikVerileri(
        val kullaniciSayisi: Int,
        val ilanlar: List<Urun>,
        val teklifDurumlari: List<TeklifDurumu>,
        val sikayetAcikMi: List<Boolean>
    )

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    /**
     * Kullanıcı sayısı sunucuda sayılır (belgeler indirilmez). İlanlar, teklifler ve şikâyetler
     * dağılımları hesaplamak için indirilir. Teklifleri sadece yönetici okuyabilir (bkz. firestore.rules).
     */
    suspend fun istatistikVerileriniGetir(): IstatistikVerileri = coroutineScope {
        val kullanici = async {
            db.collection(SaticiProfili.KOLEKSIYON).count().get(AggregateSource.SERVER).await().count.toInt()
        }
        val ilanlar = async { IlanDeposu.tumIlanlar() }
        val teklifler = async {
            db.collection(TeklifDeposu.KOLEKSIYON).get().await()
                .documents.map { TeklifDurumu.koddan(it.getString("durum")) }
        }
        val sikayetler = async {
            db.collection("sikayetler").get().await()
                .documents.map { it.getString("durum") != "incelendi" }
        }
        IstatistikVerileri(kullanici.await(), ilanlar.await(), teklifler.await(), sikayetler.await())
    }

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
