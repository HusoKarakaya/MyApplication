package com.example.tarimpazari

/** Bir ilanın yapay zekaya denetletilecek yazı alanları. */
data class IlanMetni(
    val urunAdi: String,
    val urunCinsi: String,
    val kategori: String,
    val aciklama: String
)
