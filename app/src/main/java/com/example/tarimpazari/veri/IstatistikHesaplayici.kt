package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.TarihYardimcisi

/** Satıcı istatistikleri ekranında gösterilen her şey. */
data class IstatistikOzeti(
    val toplamGoruntulenme: Long,
    val toplamFavori: Long,
    val toplamTeklif: Int,
    val bekleyenTeklif: Int,
    val kabulEdilenTeklif: Int,
    val reddedilenTeklif: Int,
    val geriCekilenTeklif: Int,
    val mesajlasanAlici: Int,
    /** Son günlerin görüntülenmeleri, eskiden yeniye: ("yyyyMMdd", sayı). */
    val gunluk: List<Pair<String, Long>>,
    /** İlan bazında sayılar, en çok görüntülenen en üstte. */
    val ilanlar: List<IlanIstatistigi>
) {
    /** Teklife dönüşme oranı (%), görüntülenme yoksa null. */
    val teklifOrani: Int? get() =
        if (toplamGoruntulenme <= 0L) null else Math.round(toplamTeklif * 100.0 / toplamGoruntulenme).toInt()
}

data class IlanIstatistigi(
    val ilanId: String,
    val urunAdi: String,
    val goruntulenme: Long,
    val favori: Long,
    val teklif: Int,
    val bekleyenTeklif: Int,
    val mesajlasanAlici: Int,
    /** Bekleyen ve kabul edilen tekliflerin en yükseği (TL/birim). */
    val enYuksekTeklif: Double?
)

/**
 * Depolardan gelen ham verileri ekranda gösterilecek özete çevirir.
 * Android'e ve Firebase'e bağlı değildir; birim testleri bilgisayarda çalışır.
 */
object IstatistikHesaplayici {

    data class Sayac(val goruntulenme: Long, val favori: Long)

    /** Mesajlaşma bilgisinden sadece gerekenler: hangi ilan, hangi alıcı. */
    data class SohbetOzeti(val ilanId: String, val aliciId: String)

    fun hesapla(
        ilanlar: List<Urun>,
        sayaclar: Map<String, Sayac>,
        gunlukToplam: Map<String, Long>,
        gunler: List<String>,
        teklifler: List<Teklif>,
        sohbetler: List<SohbetOzeti>
    ): IstatistikOzeti {
        val ilanIdleri = ilanlar.map { it.ilanId }.toSet()
        // Silinmiş ilanlara ait teklif ve sohbetler sayılmaz
        val gecerliTeklifler = teklifler.filter { it.ilanId in ilanIdleri }
        val teklifGruplari = gecerliTeklifler.groupBy { it.ilanId }
        val aliciGruplari = sohbetler.filter { it.ilanId in ilanIdleri }
            .groupBy({ it.ilanId }, { it.aliciId })
            .mapValues { it.value.toSet().size }

        val ilanSatirlari = ilanlar.map { urun ->
            val sayac = sayaclar[urun.ilanId]
            val ilanTeklifleri = teklifGruplari[urun.ilanId].orEmpty()
            IlanIstatistigi(
                ilanId = urun.ilanId,
                urunAdi = urun.urunAdi.ifBlank { "İsimsiz ilan" },
                goruntulenme = sayac?.goruntulenme ?: 0L,
                favori = maxOf(0L, sayac?.favori ?: 0L),
                teklif = ilanTeklifleri.size,
                bekleyenTeklif = ilanTeklifleri.count { it.durum == TeklifDurumu.BEKLIYOR },
                mesajlasanAlici = aliciGruplari[urun.ilanId] ?: 0,
                enYuksekTeklif = ilanTeklifleri
                    .filter { it.durum == TeklifDurumu.BEKLIYOR || it.durum == TeklifDurumu.KABUL }
                    .maxOfOrNull { it.fiyat }
            )
        }.sortedWith(compareByDescending<IlanIstatistigi> { it.goruntulenme }.thenByDescending { it.teklif })

        return IstatistikOzeti(
            toplamGoruntulenme = ilanSatirlari.sumOf { it.goruntulenme },
            toplamFavori = ilanSatirlari.sumOf { it.favori },
            toplamTeklif = gecerliTeklifler.size,
            bekleyenTeklif = gecerliTeklifler.count { it.durum == TeklifDurumu.BEKLIYOR },
            kabulEdilenTeklif = gecerliTeklifler.count { it.durum == TeklifDurumu.KABUL },
            reddedilenTeklif = gecerliTeklifler.count { it.durum == TeklifDurumu.RED },
            geriCekilenTeklif = gecerliTeklifler.count { it.durum == TeklifDurumu.GERI_CEKILDI },
            mesajlasanAlici = ilanSatirlari.sumOf { it.mesajlasanAlici },
            gunluk = gunler.map { it to (gunlukToplam[it] ?: 0L) },
            ilanlar = ilanSatirlari
        )
    }

    /** Grafik etiketleri için: ("20261229", 5) -> ("29 Ara", 5) */
    fun gunEtiketleri(gunluk: List<Pair<String, Long>>): List<Pair<String, Long>> =
        gunluk.map { TarihYardimcisi.anahtardanKisaGun(it.first) to it.second }
}
