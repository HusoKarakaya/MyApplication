package com.example.tarimpazari.veri

import com.google.firebase.firestore.DocumentSnapshot

/** Teklifin hangi aşamada olduğu. [kod] Firestore'da saklanan değerdir. */
enum class TeklifDurumu(val kod: String, val etiket: String) {
    BEKLIYOR("bekliyor", "Yanıt bekleniyor"),
    KABUL("kabul", "Kabul edildi"),
    RED("red", "Reddedildi"),
    GERI_CEKILDI("geri_cekildi", "Geri çekildi");

    companion object {
        fun koddan(kod: String?): TeklifDurumu = values().firstOrNull { it.kod == kod } ?: BEKLIYOR
    }
}

/**
 * Alıcının bir ilana verdiği fiyat teklifi.
 *
 * Firestore: teklifler/{ilanId}_{aliciId}. Bir alıcının bir ilan için tek teklifi olur;
 * reddedilen ya da geri çekilen teklif yeni fiyatla tekrar verilebilir.
 * Satış uygulama dışında (yüz yüze, telefonla) yapılır; teklif sadece fiyatta anlaşmayı sağlar.
 */
data class Teklif(
    val id: String,
    val ilanId: String,
    val ilanAdi: String,
    val birim: String,
    val saticiId: String,
    val aliciId: String,
    val aliciAdi: String,
    /** Birim başına teklif edilen fiyat (TL). */
    val fiyat: Double,
    /** Alıcının almak istediği miktar (isteğe bağlı). */
    val miktar: Double?,
    val aciklama: String,
    val durum: TeklifDurumu,
    val tarih: Long,
    val yanitTarihi: Long
) {
    val bekliyor: Boolean get() = durum == TeklifDurumu.BEKLIYOR

    /** Miktar girildiyse toplam tutar. */
    val toplamTutar: Double? get() = miktar?.let { it * fiyat }

    companion object {
        fun belgedenOlustur(belge: DocumentSnapshot): Teklif = Teklif(
            id = belge.id,
            ilanId = belge.getString("ilanId") ?: "",
            ilanAdi = belge.getString("ilanAdi") ?: "",
            birim = belge.getString("birim") ?: "",
            saticiId = belge.getString("saticiId") ?: "",
            aliciId = belge.getString("aliciId") ?: "",
            aliciAdi = belge.getString("aliciAdi") ?: "Alıcı",
            fiyat = belge.getDouble("fiyat") ?: 0.0,
            miktar = belge.getDouble("miktar"),
            aciklama = belge.getString("aciklama") ?: "",
            durum = TeklifDurumu.koddan(belge.getString("durum")),
            tarih = belge.getLong("tarih") ?: 0L,
            yanitTarihi = belge.getLong("yanitTarihi") ?: 0L
        )
    }
}
