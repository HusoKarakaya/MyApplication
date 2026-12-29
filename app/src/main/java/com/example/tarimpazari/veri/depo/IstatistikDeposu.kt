package com.example.tarimpazari.veri.depo

import android.content.Context
import com.example.tarimpazari.ortak.TarihYardimcisi
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * İlan istatistikleri (satıcı istatistikleri ekranı için).
 *
 *   ilanIstatistikleri/{ilanId}              -> {"saticiId", "goruntulenme", "favori"}
 *   ilanIstatistikleri/{ilanId}/gunler/{gün} -> {"sayi"}   (gün: "yyyyMMdd")
 *
 * Görüntülenme: bir kullanıcı bir ilanı aynı gün içinde kaç kez açarsa açsın bir kez
 * sayılır; ilan sahibinin kendi bakışları sayılmaz. Sayaçlar sadece birer birer artabilir
 * (bkz. firestore.rules). Bu sürümden önce eklenmiş favoriler sayıma dahil değildir.
 */
object IstatistikDeposu {

    const val KOLEKSIYON = "ilanIstatistikleri"
    const val GUNLER = "gunler"
    private const val TERCIH_DOSYASI = "goruntulenmeler"

    data class IlanSayaci(val ilanId: String, val goruntulenme: Long, val favori: Long)

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private fun benimId(): String? = FirebaseAuth.getInstance().currentUser?.uid

    /** İlan detayı açıldığında çağrılır. Hata olursa sessizce geçer (ekranı etkilemez). */
    suspend fun goruntulenmeKaydet(context: Context, ilanId: String, saticiId: String) {
        val ben = benimId() ?: return
        if (saticiId.isBlank() || saticiId == ben) return

        val bugun = TarihYardimcisi.gunAnahtari(System.currentTimeMillis())
        val tercihler = context.getSharedPreferences(TERCIH_DOSYASI, Context.MODE_PRIVATE)
        val anahtar = "${ben}_$ilanId"
        if (tercihler.getString(anahtar, null) == bugun) return

        try {
            val ref = db.collection(KOLEKSIYON).document(ilanId)
            val batch = db.batch()
            batch.set(
                ref,
                mapOf("saticiId" to saticiId, "goruntulenme" to FieldValue.increment(1)),
                SetOptions.merge()
            )
            batch.set(ref.collection(GUNLER).document(bugun), mapOf("sayi" to FieldValue.increment(1)), SetOptions.merge())
            batch.commit().await()
            tercihler.edit().putString(anahtar, bugun).apply()
        } catch (e: Exception) {
            // İstatistik yazılamazsa ilan yine gösterilir
        }
    }

    /** Favoriye eklenince +1, çıkarılınca -1. Hata olursa sessizce geçer. */
    suspend fun favoriDegisti(ilanId: String, saticiId: String, eklendi: Boolean) {
        val ben = benimId() ?: return
        if (saticiId.isBlank() || saticiId == ben) return
        try {
            db.collection(KOLEKSIYON).document(ilanId).set(
                mapOf("saticiId" to saticiId, "favori" to FieldValue.increment(if (eklendi) 1L else -1L)),
                SetOptions.merge()
            ).await()
        } catch (e: Exception) {
            // sessizce geç
        }
    }

    /** Giriş yapan satıcının tüm ilanlarının sayaçları (ilanId -> sayaç). */
    suspend fun sayaclarim(): Map<String, IlanSayaci> {
        val ben = benimId() ?: return emptyMap()
        return db.collection(KOLEKSIYON).whereEqualTo("saticiId", ben).get().await()
            .documents.associate {
                it.id to IlanSayaci(
                    ilanId = it.id,
                    goruntulenme = it.getLong("goruntulenme") ?: 0L,
                    favori = maxOf(0L, it.getLong("favori") ?: 0L)
                )
            }
    }

    /**
     * Verilen ilanların son [gunSayisi] gündeki görüntülenmeleri, gün gün toplanmış hâlde
     * ("yyyyMMdd" -> sayı). Sadece istatistik belgesi olan ilanlar sorgulanmalı.
     */
    suspend fun gunlukGoruntulenmeler(ilanIdler: Collection<String>, gunSayisi: Int): Map<String, Long> {
        val baslangic = TarihYardimcisi.gunAnahtari(
            System.currentTimeMillis() - (gunSayisi - 1) * TarihYardimcisi.BIR_GUN_MS
        )
        val toplam = HashMap<String, Long>()
        for (ilanId in ilanIdler) {
            val gunler = db.collection(KOLEKSIYON).document(ilanId).collection(GUNLER)
                .whereGreaterThanOrEqualTo(FieldPath.documentId(), baslangic)
                .get().await()
            for (gun in gunler.documents) {
                toplam[gun.id] = (toplam[gun.id] ?: 0L) + (gun.getLong("sayi") ?: 0L)
            }
        }
        return toplam
    }

    /** İlan silinince istatistikleri de silinir (sadece ilan sahibi). Hata olursa sessizce geçer. */
    suspend fun ilanIstatistikleriniSil(ilanId: String) {
        try {
            val ref = db.collection(KOLEKSIYON).document(ilanId)
            val gunler = ref.collection(GUNLER).get().await()
            val batch = db.batch()
            gunler.documents.forEach { batch.delete(it.reference) }
            batch.delete(ref)
            batch.commit().await()
        } catch (e: Exception) {
            // İstatistik belgesi yoksa ya da silinemezse önemli değil
        }
    }
}
