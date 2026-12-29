package com.example.tarimpazari.ui.pazar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tarimpazari.ortak.EkranDurumu
import com.example.tarimpazari.ortak.TarihYardimcisi
import com.example.tarimpazari.veri.FiyatGecmisi
import com.example.tarimpazari.veri.depo.HalFiyatlari
import com.example.tarimpazari.veri.depo.IlanDeposu
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Bir ürünün son 14 günlük fiyat geçmişi: uygulamadaki ilanlar + İzmir Hali. */
class FiyatGecmisiViewModel : ViewModel() {

    private val _durum = MutableStateFlow<EkranDurumu<FiyatGecmisi.Ozet>>(EkranDurumu.Yukleniyor)
    val durum: StateFlow<EkranDurumu<FiyatGecmisi.Ozet>> = _durum

    private var urunAdi: String? = null
    private var urunCinsi = ""

    fun yukle(yeniUrunAdi: String, yeniUrunCinsi: String) {
        if (urunAdi != null) return
        urunAdi = yeniUrunAdi
        urunCinsi = yeniUrunCinsi
        tekrarDene()
    }

    fun tekrarDene() {
        val ad = urunAdi ?: return
        _durum.value = EkranDurumu.Yukleniyor
        viewModelScope.launch {
            _durum.value = try {
                val halIsi = async {
                    runCatching { HalFiyatlari.gecmisGetir(ad, urunCinsi, GUN_SAYISI) }
                        .getOrDefault(emptyMap<String, Double>() to null)
                }
                val ilanlar = IlanDeposu.tumIlanlar()
                val (hal, halAdi) = halIsi.await()
                EkranDurumu.Hazir(
                    FiyatGecmisi.hesapla(ad, ilanlar, hal, halAdi, TarihYardimcisi.sonGunler(GUN_SAYISI))
                )
            } catch (e: Exception) {
                EkranDurumu.Hata("Fiyat geçmişi yüklenemedi")
            }
        }
    }

    companion object {
        const val GUN_SAYISI = 14
    }
}
