package com.example.tarimpazari.veri.depo

import com.example.tarimpazari.veri.IlanFiltresi
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Kayıtlı aramalar: kullanicilar/{uid}/kayitliAramalar/{id}
 *   {"aranan", "kategori", "sehir", "olusturma", "sonBakis"}
 * Sadece kullanıcının kendisi görür. "sonBakis"ten sonra verilen ve aramaya uyan ilanlar
 * "yeni ilan" sayılır (bildirim sunucu gerektirdiği için uygulama açılınca gösterilir).
 */
object KayitliAramaDeposu {

    const val EN_FAZLA = 10

    data class KayitliArama(val id: String, val kriter: IlanFiltresi.Kriter, val sonBakis: Long)

    data class YeniIlanSayisi(val arama: KayitliArama, val yeniSayi: Int)

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    private fun koleksiyon() = db.collection("kullanicilar")
        .document(FirebaseAuth.getInstance().currentUser?.uid ?: throw IllegalStateException("Oturum bulunamadı"))
        .collection("kayitliAramalar")

    suspend fun listele(): List<KayitliArama> =
        koleksiyon().get().await().documents.map {
            KayitliArama(
                id = it.id,
                kriter = IlanFiltresi.Kriter(
                    aranan = it.getString("aranan") ?: "",
                    kategori = it.getString("kategori") ?: IlanFiltresi.TUMU,
                    sehir = it.getString("sehir") ?: IlanFiltresi.TUMU
                ),
                sonBakis = it.getLong("sonBakis") ?: 0L
            )
        }.sortedByDescending { it.sonBakis }

    /** Aramayı kaydeder. Aynı arama zaten varsa yeniden eklemez; sınır dolduysa hata verir. */
    suspend fun kaydet(kriter: IlanFiltresi.Kriter): Boolean {
        val mevcut = listele()
        val temiz = kriter.aranan.trim()
        if (mevcut.any { it.kriter.aranan.trim().equals(temiz, ignoreCase = true) && it.kriter.kategori == kriter.kategori && it.kriter.sehir == kriter.sehir }) {
            return false
        }
        if (mevcut.size >= EN_FAZLA) throw IllegalStateException("En fazla $EN_FAZLA arama kaydedebilirsin")
        val simdi = System.currentTimeMillis()
        koleksiyon().document().set(
            mapOf(
                "aranan" to temiz,
                "kategori" to kriter.kategori,
                "sehir" to kriter.sehir,
                "olusturma" to simdi,
                "sonBakis" to simdi
            )
        ).await()
        return true
    }

    suspend fun sil(id: String) {
        koleksiyon().document(id).delete().await()
    }

    /** Arama açıldığında yeni ilanlar "görüldü" sayılır. */
    suspend fun gorulduIsaretle(id: String) {
        koleksiyon().document(id).update(mapOf("sonBakis" to System.currentTimeMillis())).await()
    }

    /** Her kayıtlı arama için son bakıştan sonra gelen uygun ilan sayısı. */
    suspend fun yeniIlanSayilari(): List<YeniIlanSayisi> {
        val aramalar = listele()
        if (aramalar.isEmpty()) return emptyList()
        val enEski = aramalar.minOf { it.sonBakis }
        val yeniler = IlanDeposu.sonrakiIlanlar(enEski)
        return aramalar.map { YeniIlanSayisi(it, IlanFiltresi.yeniIlanlar(yeniler, it.kriter, it.sonBakis).size) }
    }
}
