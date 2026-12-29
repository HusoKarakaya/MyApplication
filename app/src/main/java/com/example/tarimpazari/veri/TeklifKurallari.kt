package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.FiyatYardimcisi
import java.util.Locale

/**
 * Teklif formunun kuralları. Android'e bağlı değildir; birim testleri bilgisayarda çalışır
 * (bkz. TeklifKurallariTest). Aynı sınırlar firestore.rules dosyasında da denetlenir.
 */
object TeklifKurallari {

    const val EN_YUKSEK_FIYAT = 10_000_000.0
    const val EN_YUKSEK_MIKTAR = 1_000_000.0
    const val EN_UZUN_ACIKLAMA = 300

    sealed class Sonuc {
        data class Gecerli(val fiyat: Double, val miktar: Double?, val aciklama: String) : Sonuc()
        data class Gecersiz(val alan: Alan, val mesaj: String) : Sonuc()
    }

    enum class Alan { FIYAT, MIKTAR, ACIKLAMA }

    fun dogrula(fiyatYazisi: String, miktarYazisi: String, aciklama: String): Sonuc {
        val fiyat = FiyatYardimcisi.sayiyaCevir(fiyatYazisi)
            ?: return Sonuc.Gecersiz(Alan.FIYAT, "Geçerli bir fiyat yaz (ör. 25 ya da 25,5)")
        if (fiyat <= 0.0) return Sonuc.Gecersiz(Alan.FIYAT, "Fiyat sıfırdan büyük olmalı")
        if (fiyat > EN_YUKSEK_FIYAT) return Sonuc.Gecersiz(Alan.FIYAT, "Fiyat çok yüksek")

        var miktar: Double? = null
        if (miktarYazisi.isNotBlank()) {
            miktar = FiyatYardimcisi.sayiyaCevir(miktarYazisi)
                ?: return Sonuc.Gecersiz(Alan.MIKTAR, "Miktarı sayı olarak yaz ya da boş bırak")
            if (miktar <= 0.0) return Sonuc.Gecersiz(Alan.MIKTAR, "Miktar sıfırdan büyük olmalı")
            if (miktar > EN_YUKSEK_MIKTAR) return Sonuc.Gecersiz(Alan.MIKTAR, "Miktar çok yüksek")
        }

        val temizAciklama = aciklama.trim()
        if (temizAciklama.length > EN_UZUN_ACIKLAMA) {
            return Sonuc.Gecersiz(Alan.ACIKLAMA, "Not en fazla $EN_UZUN_ACIKLAMA karakter olabilir")
        }
        return Sonuc.Gecerli(fiyat, miktar, temizAciklama)
    }

    /**
     * Teklifin ilan fiyatına göre durumu, ör. "İlan fiyatının %12 altında".
     * İlan fiyatı okunamazsa null.
     */
    fun ilanFiyatinaGore(teklifFiyati: Double, ilanFiyatiYazisi: String): String? {
        val ilanFiyati = FiyatYardimcisi.sayiyaCevir(ilanFiyatiYazisi) ?: return null
        if (ilanFiyati <= 0.0) return null
        val fark = (teklifFiyati - ilanFiyati) / ilanFiyati * 100.0
        val yuzde = Math.round(kotlin.math.abs(fark))
        return when {
            yuzde == 0L -> "İlan fiyatıyla aynı"
            fark < 0 -> "İlan fiyatının %$yuzde altında"
            else -> "İlan fiyatının %$yuzde üstünde"
        }
    }

    /** 25.0 -> "25", 25.5 -> "25,5", 1250.75 -> "1.250,75" (Türkçe yazım). */
    fun sayiYazisi(sayi: Double): String {
        val yuvarlak = Math.round(sayi * 100) / 100.0
        val tam = yuvarlak == Math.floor(yuvarlak)
        val bicim = if (tam) "%,.0f" else "%,.2f"
        return String.format(Locale.forLanguageTag("tr-TR"), bicim, yuvarlak).let {
            if (!tam) it.trimEnd('0').trimEnd(',') else it
        }
    }
}
