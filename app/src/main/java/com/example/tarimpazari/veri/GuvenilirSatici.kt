package com.example.tarimpazari.veri

/**
 * "Güvenilir satıcı" rozeti. Sunucu olmadığı için sadece herkesin okuyabildiği
 * değerlendirmelere bakılır: en az 3 değerlendirme ve 4,0 ya da üzeri ortalama.
 */
object GuvenilirSatici {

    const val EN_AZ_DEGERLENDIRME = 3
    const val EN_AZ_ORTALAMA = 4.0

    const val ROZET_YAZISI = "✓ Güvenilir satıcı"
    const val ACIKLAMA = "En az $EN_AZ_DEGERLENDIRME değerlendirme ve 4,0 üzeri ortalama puan"

    fun mi(ortalama: Double, sayi: Int): Boolean =
        sayi >= EN_AZ_DEGERLENDIRME && ortalama >= EN_AZ_ORTALAMA
}
