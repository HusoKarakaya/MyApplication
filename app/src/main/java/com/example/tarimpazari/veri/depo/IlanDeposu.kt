package com.example.tarimpazari.veri.depo

import com.example.tarimpazari.ortak.FotoGosterici
import com.example.tarimpazari.veri.Urun
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

/**
 * İlanlarla ilgili Firestore işlemleri tek yerde.
 *
 * Veri yapısı:
 *   ilanlar/{ilanId}                 -> ilan bilgileri + "fotoOnizleme" (küçük, Base64) + "fotoSayisi"
 *   ilanlar/{ilanId}/fotolar/{0..4}  -> {"veri": büyük fotoğraf (Base64), "sira": 0..4}
 * Eski sürümde eklenen ilanlarda fotoğraf "fotoBase64" alanında durur; o ilanlar da gösterilir.
 */
object IlanDeposu {

    const val ILANLAR = "ilanlar"
    const val FOTOLAR = "fotolar"

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    fun yeniIlanId(): String = db.collection(ILANLAR).document().id

    /** Tüm ilanlar, en yeni en üstte (pazar ana sayfası). */
    suspend fun tumIlanlar(): List<Urun> =
        db.collection(ILANLAR).orderBy("ilanTarihi", Query.Direction.DESCENDING).get().await()
            .documents.map { Urun.belgedenOlustur(it) }

    /** Bir satıcının ilanları, en yeni en üstte (sıralama cihazda; ek dizin gerekmez). */
    suspend fun kullanicininIlanlari(kullaniciId: String): List<Urun> =
        db.collection(ILANLAR).whereEqualTo("kullaniciId", kullaniciId).get().await()
            .documents.map { Urun.belgedenOlustur(it) }
            .sortedByDescending { it.ilanTarihi }

    suspend fun ilanGetir(ilanId: String): Urun? {
        val belge = db.collection(ILANLAR).document(ilanId).get().await()
        return if (belge.exists()) Urun.belgedenOlustur(belge) else null
    }

    /** İlan ve büyük fotoğrafları tek seferde (batch) yazılır: ya hepsi kaydedilir ya hiçbiri. */
    suspend fun ilanEkle(ilanId: String, ilan: Map<String, Any>, fotolar: List<String>) {
        val ref = db.collection(ILANLAR).document(ilanId)
        val batch = db.batch()
        batch.set(ref, ilan)
        fotolar.forEachIndexed { sira, veri ->
            batch.set(
                ref.collection(FOTOLAR).document(sira.toString()),
                mapOf("veri" to veri, "sira" to sira)
            )
        }
        batch.commit().await()
    }

    /** İlanın 30 günlük süresini bugünden yeniden başlatır (sadece ilan sahibi). */
    suspend fun yenile(ilanId: String) {
        val simdi = System.currentTimeMillis()
        db.collection(ILANLAR).document(ilanId)
            .update(mapOf("yenilenmeTarihi" to simdi, "guncellemeTarihi" to simdi)).await()
    }

    /** [zaman]dan sonra verilen ilanlar (kayıtlı aramalardaki yeni ilanlar için). */
    suspend fun sonrakiIlanlar(zaman: Long): List<Urun> =
        db.collection(ILANLAR).whereGreaterThan("ilanTarihi", zaman).get().await()
            .documents.map { Urun.belgedenOlustur(it) }

    /** İlanın büyük fotoğrafları (sırayla). Eski ilanlarda boş liste döner. */
    suspend fun fotolariGetir(ilanId: String): List<ByteArray> {
        val sonuc = db.collection(ILANLAR).document(ilanId).collection(FOTOLAR)
            .orderBy("sira", Query.Direction.ASCENDING)
            .get().await()
        return sonuc.documents.mapNotNull { FotoGosterici.base64Coz(it.getString("veri") ?: "") }
    }

    /** İlanı fotoğraflarıyla birlikte siler (alt koleksiyon kendiliğinden silinmez). */
    suspend fun ilaniSil(ilanId: String) {
        val ref = db.collection(ILANLAR).document(ilanId)
        val fotolar = ref.collection(FOTOLAR).get().await()
        val batch = db.batch()
        fotolar.documents.forEach { batch.delete(it.reference) }
        batch.delete(ref)
        batch.commit().await()
        IstatistikDeposu.ilanIstatistikleriniSil(ilanId)
    }
}
