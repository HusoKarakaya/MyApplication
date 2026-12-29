package com.example.tarimpazari.veri.depo

import com.example.tarimpazari.veri.Teklif
import com.example.tarimpazari.veri.TeklifDurumu
import com.example.tarimpazari.veri.TeklifKurallari
import com.example.tarimpazari.veri.Urun
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Fiyat teklifleri (Firestore: teklifler/{ilanId}_{aliciId}).
 *
 * Akış: alıcı teklif verir (bekliyor) -> satıcı kabul eder ya da reddeder.
 * Alıcı bekleyen teklifini geri çekebilir; reddedilen/geri çekilen teklifi yeni fiyatla
 * tekrar verebilir. Satış ve teslimat uygulama dışında yapılır.
 *
 * Her teklif ve yanıt, iki taraf arasındaki sohbete kısa bir mesaj olarak da yazılır;
 * böylece pazarlık Mesajlarım ekranında devam edebilir.
 */
object TeklifDeposu {

    const val KOLEKSIYON = "teklifler"

    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private fun benimId(): String = FirebaseAuth.getInstance().currentUser?.uid
        ?: throw IllegalStateException("Oturum bulunamadı")

    fun teklifId(ilanId: String, aliciId: String) = "${ilanId}_$aliciId"

    /** Giriş yapan alıcının bu ilana verdiği teklif (yoksa null). */
    suspend fun benimTeklifim(ilanId: String): Teklif? {
        val belge = db.collection(KOLEKSIYON).document(teklifId(ilanId, benimId())).get().await()
        return if (belge.exists()) Teklif.belgedenOlustur(belge) else null
    }

    /**
     * Teklif verir ya da (reddedilmiş/geri çekilmiş/bekleyen) teklifi yeni fiyatla günceller.
     * Kabul edilmiş teklif değiştirilemez (kurallar da izin vermez).
     */
    suspend fun teklifVer(urun: Urun, fiyat: Double, miktar: Double?, aciklama: String): Teklif {
        val ben = benimId()
        require(urun.kullaniciId.isNotBlank() && urun.kullaniciId != ben) { "Kendi ilanına teklif verilemez" }
        val ref = db.collection(KOLEKSIYON).document(teklifId(urun.ilanId, ben))
        val simdi = System.currentTimeMillis()
        val mevcut = ref.get().await()

        if (mevcut.exists()) {
            val alanlar = HashMap<String, Any?>()
            alanlar["fiyat"] = fiyat
            alanlar["miktar"] = miktar ?: FieldValue.delete()
            alanlar["aciklama"] = aciklama
            alanlar["durum"] = TeklifDurumu.BEKLIYOR.kod
            alanlar["tarih"] = simdi
            ref.update(alanlar).await()
        } else {
            val aliciAdi = MesajDeposu.adimiGetir()
            val veri = HashMap<String, Any>()
            veri["ilanId"] = urun.ilanId
            veri["ilanAdi"] = urun.urunAdi
            veri["birim"] = urun.birim
            veri["saticiId"] = urun.kullaniciId
            veri["aliciId"] = ben
            veri["aliciAdi"] = aliciAdi
            veri["fiyat"] = fiyat
            if (miktar != null) veri["miktar"] = miktar
            veri["aciklama"] = aciklama
            veri["durum"] = TeklifDurumu.BEKLIYOR.kod
            veri["tarih"] = simdi
            ref.set(veri).await()
        }

        // Teklifi sohbete de yaz (başarısız olursa teklif yine geçerlidir)
        try {
            val sohbetId = MesajDeposu.sohbetId(urun.ilanId, ben)
            val yeni = if (MesajDeposu.sohbetVarMi(sohbetId)) null
            else MesajDeposu.YeniSohbet(urun.ilanId, urun.urunAdi, urun.kullaniciId)
            MesajDeposu.mesajGonder(sohbetId, teklifMesaji(fiyat, miktar, urun.birim, aciklama), yeni)
        } catch (e: Exception) {
            // sessizce geç
        }

        return Teklif.belgedenOlustur(ref.get().await())
    }

    /** Alıcı bekleyen teklifini geri çeker. */
    suspend fun geriCek(teklif: Teklif) {
        db.collection(KOLEKSIYON).document(teklif.id)
            .update(mapOf("durum" to TeklifDurumu.GERI_CEKILDI.kod)).await()
        sohbeteYaz(teklif, "Teklifimi geri çektim.")
    }

    /** Satıcı teklifi kabul eder ya da reddeder. */
    suspend fun yanitla(teklif: Teklif, kabul: Boolean) {
        val durum = if (kabul) TeklifDurumu.KABUL else TeklifDurumu.RED
        db.collection(KOLEKSIYON).document(teklif.id)
            .update(mapOf("durum" to durum.kod, "yanitTarihi" to System.currentTimeMillis())).await()
        val fiyat = TeklifKurallari.sayiYazisi(teklif.fiyat)
        sohbeteYaz(
            teklif,
            if (kabul) "$fiyat TL/${teklif.birim} teklifini kabul ettim. Teslimatı buradan konuşabiliriz."
            else "$fiyat TL/${teklif.birim} teklifini kabul edemiyorum."
        )
    }

    /** Satıcıya gelen teklifler, anlık güncellenir (en yeni en üstte). */
    fun gelenTeklifler(): Flow<List<Teklif>> = dinle("saticiId")

    /** Alıcının verdiği teklifler, anlık güncellenir (en yeni en üstte). */
    fun verdigimTeklifler(): Flow<List<Teklif>> = dinle("aliciId")

    /** İstatistikler için tek seferlik okuma. */
    suspend fun gelenTeklifleriGetir(): List<Teklif> =
        db.collection(KOLEKSIYON).whereEqualTo("saticiId", benimId()).get().await()
            .documents.map { Teklif.belgedenOlustur(it) }

    private fun dinle(alan: String): Flow<List<Teklif>> = callbackFlow {
        val kayit = db.collection(KOLEKSIYON)
            .whereEqualTo(alan, benimId())
            .addSnapshotListener { sonuc, hata ->
                if (hata != null || sonuc == null) {
                    close(hata ?: IllegalStateException("Teklifler okunamadı"))
                    return@addSnapshotListener
                }
                trySend(sonuc.documents.map { Teklif.belgedenOlustur(it) }.sortedByDescending { it.tarih })
            }
        awaitClose { kayit.remove() }
    }

    private suspend fun sohbeteYaz(teklif: Teklif, metin: String) {
        try {
            val sohbetId = MesajDeposu.sohbetId(teklif.ilanId, teklif.aliciId)
            if (MesajDeposu.sohbetVarMi(sohbetId)) MesajDeposu.mesajGonder(sohbetId, metin)
        } catch (e: Exception) {
            // Mesaj gitmese de teklif durumu kaydedildi
        }
    }

    fun teklifMesaji(fiyat: Double, miktar: Double?, birim: String, aciklama: String): String = buildString {
        append("Teklif: ").append(TeklifKurallari.sayiYazisi(fiyat)).append(" TL/").append(birim)
        if (miktar != null) append(" (").append(TeklifKurallari.sayiYazisi(miktar)).append(' ').append(birim).append(')')
        if (aciklama.isNotBlank()) append("\nNot: ").append(aciklama)
    }
}
