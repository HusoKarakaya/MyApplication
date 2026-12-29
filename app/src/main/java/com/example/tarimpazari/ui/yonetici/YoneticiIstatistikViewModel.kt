package com.example.tarimpazari.ui.yonetici

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tarimpazari.ortak.EkranDurumu
import com.example.tarimpazari.ortak.TarihYardimcisi
import com.example.tarimpazari.veri.YoneticiIstatistigi
import com.example.tarimpazari.veri.YoneticiOzeti
import com.example.tarimpazari.veri.depo.YoneticiDeposu
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Yönetici istatistikleri: kullanıcı, ilan, teklif ve şikâyet sayıları ile dağılımlar. */
class YoneticiIstatistikViewModel : ViewModel() {

    private val _durum = MutableStateFlow<EkranDurumu<YoneticiOzeti>>(EkranDurumu.Yukleniyor)
    val durum: StateFlow<EkranDurumu<YoneticiOzeti>> = _durum

    /** Ekran ilk kez yüklenirken yönetici olmayan biri gelirse true olur, ekran kapanır. */
    private val _yetkisiz = MutableStateFlow(false)
    val yetkisiz: StateFlow<Boolean> = _yetkisiz

    private var yuklendi = false

    fun ilkYukleme() {
        if (yuklendi) return
        yuklendi = true
        yenile()
    }

    fun yenile() {
        _durum.value = EkranDurumu.Yukleniyor
        viewModelScope.launch {
            if (!YoneticiDeposu.yoneticiMiyim()) {
                _yetkisiz.value = true
                return@launch
            }
            _durum.value = try {
                val v = YoneticiDeposu.istatistikVerileriniGetir()
                EkranDurumu.Hazir(
                    YoneticiIstatistigi.hesapla(
                        kullaniciSayisi = v.kullaniciSayisi,
                        ilanlar = v.ilanlar,
                        teklifDurumlari = v.teklifDurumlari,
                        sikayetAcikMi = v.sikayetAcikMi,
                        gunler = TarihYardimcisi.sonGunler(GUN_SAYISI)
                    )
                )
            } catch (e: Exception) {
                EkranDurumu.Hata("İstatistikler yüklenemedi. Güncel güvenlik kurallarının yayınlandığından emin ol.")
            }
        }
    }

    companion object {
        const val GUN_SAYISI = 14
    }
}
