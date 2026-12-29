package com.example.tarimpazari

import com.google.firebase.firestore.DocumentSnapshot

data class Urun(

    var ilanId: String,
    var kullaniciId: String,
    val urunAdi : String,
    val urunCinsi : String,
    val kategori : String,
    var miktar : String,
    var birim : String,
    var sehir : String,
    var fiyat : String,
    var aciklama : String,
    var ilanTarihi : Long,
    var fotoBase64: String = ""

) {
    companion object {
        /** Firestore'daki "ilanlar" belgesini Urun nesnesine çevirir (tek yerde). */
        fun belgedenOlustur(belge: DocumentSnapshot): Urun = Urun(
            ilanId = belge.id,
            kullaniciId = belge.getString("kullaniciId") ?: "",
            urunAdi = belge.getString("urunAdi") ?: "",
            urunCinsi = belge.getString("urunCinsi") ?: "",
            kategori = belge.getString("kategori") ?: "",
            miktar = belge.getString("miktar") ?: "",
            birim = belge.getString("birim") ?: "",
            sehir = belge.getString("sehir") ?: "",
            fiyat = belge.getString("fiyat") ?: "",
            aciklama = belge.getString("aciklama") ?: "",
            ilanTarihi = belge.getLong("ilanTarihi") ?: 0L,
            fotoBase64 = belge.getString("fotoBase64") ?: ""
        )
    }
}
