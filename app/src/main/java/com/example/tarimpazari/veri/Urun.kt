package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.FotoGosterici
import com.google.firebase.Timestamp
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

        /**
         * Firestore'daki "ilanlar" belgesini Urun nesnesine çevirir (tek yerde).
         * Eski sürümlerde ya da konsoldan elle eklenen belgelerde alan türleri farklı olabilir
         * (fiyat sayı, tarih Timestamp gibi); tek bir bozuk belge bütün listeyi düşürmesin diye
         * değerler türüne bakılmadan okunur.
         */
        fun belgedenOlustur(belge: DocumentSnapshot): Urun = Urun(
            ilanId = belge.id,
            kullaniciId = metin(belge, "kullaniciId"),
            urunAdi = metin(belge, "urunAdi"),
            urunCinsi = metin(belge, "urunCinsi"),
            kategori = metin(belge, "kategori"),
            miktar = metin(belge, "miktar"),
            birim = metin(belge, "birim"),
            sehir = metin(belge, "sehir"),
            fiyat = metin(belge, "fiyat"),
            aciklama = metin(belge, "aciklama"),
            ilanTarihi = sayi(belge, "ilanTarihi"),
            fotoBase64 = metin(belge, "fotoBase64"),
            fotoOnizleme = metin(belge, "fotoOnizleme"),
            fotoSayisi = sayi(belge, "fotoSayisi").toInt(),
            yenilenmeTarihi = sayi(belge, "yenilenmeTarihi")
        )

        private fun metin(belge: DocumentSnapshot, alan: String): String =
            when (val deger = belge.get(alan)) {
                null -> ""
                is String -> deger
                is Long, is Int -> deger.toString()
                is Double -> if (deger % 1.0 == 0.0) deger.toLong().toString() else deger.toString()
                else -> deger.toString()
            }

        private fun sayi(belge: DocumentSnapshot, alan: String): Long =
            when (val deger = belge.get(alan)) {
                is Number -> deger.toLong()
                is String -> deger.trim().toLongOrNull() ?: 0L
                is Timestamp -> deger.toDate().time
                is java.util.Date -> deger.time
                else -> 0L
            }
    }
}
