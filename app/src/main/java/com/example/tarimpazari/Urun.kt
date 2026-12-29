package com.example.tarimpazari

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

)