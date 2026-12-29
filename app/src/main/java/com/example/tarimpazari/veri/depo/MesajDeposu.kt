package com.example.tarimpazari.veri.depo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

/**
 * Uygulama içi mesajlaşma (telefon numarası paylaşmadan).
 *
 *   sohbetler/{ilanId}_{aliciId}          -> sohbetin özeti (taraflar, ilan, son mesaj)
 *   sohbetler/{sohbetId}/mesajlar/{otoId}  -> {"gonderen", "metin", "tarih"}
 *
 * Bir alıcı bir ilan için tek sohbet açar. Sohbet, ilk mesaj gönderilince oluşturulur
 * (boş sohbetler birikmesin). Sohbeti ve mesajları sadece iki taraf görebilir.
 */
object MesajDeposu {

    const val SOHBETLER = "sohbetler"
    const val MESAJLAR = "mesajlar"
    const val EN_UZUN_MESAJ = 1000

    data class Sohbet(
        val id: String,
        val ilanId: String,
        val ilanAdi: String,
        val saticiId: String,
        val aliciId: String,
        val saticiAdi: String,
        val aliciAdi: String,
        val sonMesaj: String,
        val sonTarih: Long,
        val sonGonderen: String
    ) {
        fun karsiTarafAdi(benimId: String) = if (benimId == saticiId) aliciAdi else saticiAdi
        fun saticiBenMiyim(benimId: String) = benimId == saticiId
    }

    data class Mesaj(val id: String, val gonderen: String, val metin: String, val tarih: Long)

    /** Yeni bir sohbet için gereken bilgiler (alıcı ilk mesajı gönderirken). */
    data class YeniSohbet(val ilanId: String, val ilanAdi: String, val saticiId: String)

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private fun benimId(): String = FirebaseAuth.getInstance().currentUser?.uid
        ?: throw IllegalStateException("Oturum bulunamadı")

    fun sohbetId(ilanId: String, aliciId: String) = "${ilanId}_$aliciId"

    suspend fun sohbetVarMi(sohbetId: String): Boolean =
        db.collection(SOHBETLER).document(sohbetId).get().await().exists()

    /** Mesaj gönderir. [yeni] verilirse sohbet bu mesajla birlikte oluşturulur. */
    suspend fun mesajGonder(sohbetId: String, metin: String, yeni: YeniSohbet? = null) {
        val ben = benimId()
        val simdi = System.currentTimeMillis()
        val sohbetRef = db.collection(SOHBETLER).document(sohbetId)
        val batch = db.batch()

        if (yeni != null) {
            val benimAdim = adGetir("kullanicilar", ben)
            val saticiAdi = adGetir(SaticiProfili.KOLEKSIYON, yeni.saticiId)
            batch.set(
                sohbetRef, mapOf(
                    "ilanId" to yeni.ilanId,
                    "ilanAdi" to yeni.ilanAdi,
                    "saticiId" to yeni.saticiId,
                    "aliciId" to ben,
                    "saticiAdi" to saticiAdi,
                    "aliciAdi" to benimAdim,
                    "katilimcilar" to listOf(yeni.saticiId, ben),
                    "sonMesaj" to metin,
                    "sonTarih" to simdi,
                    "sonGonderen" to ben
                )
            )
        } else {
            batch.update(
                sohbetRef, mapOf(
                    "sonMesaj" to metin,
                    "sonTarih" to simdi,
                    "sonGonderen" to ben
                )
            )
        }
        batch.set(
            sohbetRef.collection(MESAJLAR).document(),
            mapOf("gonderen" to ben, "metin" to metin, "tarih" to simdi)
        )
        batch.commit().await()
    }

    /** Giriş yapan kullanıcının adı (bulunamazsa "Kullanıcı"). */
    suspend fun adimiGetir(): String = adGetir("kullanicilar", benimId())

    /** Kullanıcının tüm sohbetleri, tek seferlik (istatistikler için). */
    suspend fun sohbetlerimiGetir(): List<Sohbet> =
        db.collection(SOHBETLER).whereArrayContains("katilimcilar", benimId()).get().await()
            .documents.map { sohbeteCevir(it) }

    private fun sohbeteCevir(it: DocumentSnapshot) = Sohbet(
        id = it.id,
        ilanId = it.getString("ilanId") ?: "",
        ilanAdi = it.getString("ilanAdi") ?: "",
        saticiId = it.getString("saticiId") ?: "",
        aliciId = it.getString("aliciId") ?: "",
        saticiAdi = it.getString("saticiAdi") ?: "Satıcı",
        aliciAdi = it.getString("aliciAdi") ?: "Alıcı",
        sonMesaj = it.getString("sonMesaj") ?: "",
        sonTarih = it.getLong("sonTarih") ?: 0L,
        sonGonderen = it.getString("sonGonderen") ?: ""
    )

    private suspend fun adGetir(koleksiyon: String, uid: String): String = try {
        db.collection(koleksiyon).document(uid).get().await().getString("adSoyad")
            ?.takeIf { it.isNotBlank() } ?: "Kullanıcı"
    } catch (e: Exception) {
        "Kullanıcı"
    }

    fun mesajlariDinle(
        sohbetId: String,
        onDegisti: (List<Mesaj>) -> Unit,
        onHata: () -> Unit
    ): ListenerRegistration =
        db.collection(SOHBETLER).document(sohbetId).collection(MESAJLAR)
            .orderBy("tarih", Query.Direction.ASCENDING)
            .addSnapshotListener { sonuc, hata ->
                if (hata != null || sonuc == null) {
                    onHata()
                    return@addSnapshotListener
                }
                onDegisti(sonuc.documents.map {
                    Mesaj(
                        id = it.id,
                        gonderen = it.getString("gonderen") ?: "",
                        metin = it.getString("metin") ?: "",
                        tarih = it.getLong("tarih") ?: 0L
                    )
                })
            }

    /** Kullanıcının dahil olduğu tüm sohbetler, en son yazışılan en üstte. */
    fun sohbetleriDinle(
        onDegisti: (List<Sohbet>) -> Unit,
        onHata: () -> Unit
    ): ListenerRegistration =
        db.collection(SOHBETLER)
            .whereArrayContains("katilimcilar", benimId())
            .addSnapshotListener { sonuc, hata ->
                if (hata != null || sonuc == null) {
                    onHata()
                    return@addSnapshotListener
                }
                onDegisti(sonuc.documents.map { sohbeteCevir(it) }.sortedByDescending { it.sonTarih })
            }
}
