package com.example.tarimpazari.veri

/** Testlerde kullanılan örnek ilan ve teklifler. */
internal object TestVerisi {

    fun ilan(
        id: String,
        ad: String = "Domates",
        cins: String = "Salkım",
        kategori: String = "Sebze",
        sehir: String = "İzmir",
        fiyat: String = "25",
        tarih: Long = 1L
    ) = Urun(
        ilanId = id, kullaniciId = "ali", urunAdi = ad, urunCinsi = cins, kategori = kategori,
        miktar = "100", birim = "Kg", sehir = sehir, fiyat = fiyat, aciklama = "", ilanTarihi = tarih
    )

    fun teklif(
        ilanId: String,
        alici: String,
        durum: TeklifDurumu = TeklifDurumu.BEKLIYOR,
        fiyat: Double = 20.0
    ) = Teklif(
        id = "${ilanId}_$alici", ilanId = ilanId, ilanAdi = "Domates", birim = "Kg", saticiId = "ali",
        aliciId = alici, aliciAdi = alici, fiyat = fiyat, miktar = null, aciklama = "", durum = durum,
        tarih = 1L, yanitTarihi = 0L
    )
}
