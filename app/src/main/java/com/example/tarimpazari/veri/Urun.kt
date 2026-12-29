package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.FotoGosterici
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
    var fotoBase64: String = "",
    /** Yeni ilanlarda ilk fotoğrafın küçük hâli (Base64). */
    var fotoOnizleme: String = "",
    var fotoSayisi: Int = 0,
    /** Satıcı ilanı yenilediğinde (30 günlük süre baştan başlar). 0: hiç yenilenmedi. */
    var yenilenmeTarihi: Long = 0L

) {
    /** İlanın süresinin başladığı an: ilk yayın ya da son yenileme. */
    val yayinZamani: Long get() = maxOf(ilanTarihi, yenilenmeTarihi)

    /** Süresi dolmamış mı? Tarihi bilinmeyen eski ilanlar yayında sayılır. */
    fun aktifMi(simdi: Long = System.currentTimeMillis()): Boolean =
        yayinZamani <= 0L || simdi - yayinZamani < ILAN_SURESI_MS

    /** Süresinin bitmesine kalan tam gün (dolduysa 0). */
    fun kalanGun(simdi: Long = System.currentTimeMillis()): Int {
        if (yayinZamani <= 0L) return ILAN_SURESI_GUN
        val kalan = ILAN_SURESI_MS - (simdi - yayinZamani)
        return if (kalan <= 0) 0 else ((kalan + BIR_GUN_MS - 1) / BIR_GUN_MS).toInt()
    }

    /** Kartlarda gösterilecek fotoğraf: önce önizleme, yoksa eski sürümün fotoğrafı.
     *  Bir kez çözülür; aynı dizi kullanıldığı için Glide bellekten tekrar gösterebilir. */
    val kartFotoBytes: ByteArray? by lazy {
        FotoGosterici.base64Coz(fotoOnizleme.ifBlank { fotoBase64 })
    }

    companion object {
        /** İlanlar 30 gün yayında kalır; sonra satıcı tek dokunuşla yeniler. */
        const val ILAN_SURESI_GUN = 30
        private const val BIR_GUN_MS = 24L * 60 * 60 * 1000
        const val ILAN_SURESI_MS = ILAN_SURESI_GUN * BIR_GUN_MS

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
            fotoBase64 = belge.getString("fotoBase64") ?: "",
            fotoOnizleme = belge.getString("fotoOnizleme") ?: "",
            fotoSayisi = (belge.getLong("fotoSayisi") ?: 0L).toInt(),
            yenilenmeTarihi = belge.getLong("yenilenmeTarihi") ?: 0L
        )
    }
}
