package com.example.tarimpazari.ui.istatistik

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tarimpazari.ortak.EkranDurumu
import com.example.tarimpazari.ortak.TarihYardimcisi
import com.example.tarimpazari.veri.IstatistikHesaplayici
import com.example.tarimpazari.veri.IstatistikOzeti
import com.example.tarimpazari.veri.depo.IlanDeposu
import com.example.tarimpazari.veri.depo.IstatistikDeposu
import com.example.tarimpazari.veri.depo.MesajDeposu
import com.example.tarimpazari.veri.depo.TeklifDeposu
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Satıcı istatistikleri: ilanlar, sayaçlar, teklifler ve sohbetler paralel okunur,
 * [IstatistikHesaplayici] ile tek bir özete çevrilir.
 */
class IstatistikViewModel : ViewModel() {

    /** İlanı olmayan satıcı için Hazir(null). */
    private val _durum = MutableStateFlow<EkranDurumu<IstatistikOzeti?>>(EkranDurumu.Yukleniyor)
    val durum: StateFlow<EkranDurumu<IstatistikOzeti?>> = _durum

    /** Yükleme sürüyor mu (aşağı çekip yenilerken de). */
    private val _yenileniyor = MutableStateFlow(false)
    val yenileniyor: StateFlow<Boolean> = _yenileniyor

    private var yuklendi = false

    fun ilkYukleme() {
        if (yuklendi) return
        yuklendi = true
        yenile()
    }

    fun yenile() {
        val ben = FirebaseAuth.getInstance().currentUser?.uid
        if (ben == null) {
            _durum.value = EkranDurumu.Hata("Oturum bulunamadı")
            return
        }
        if (_yenileniyor.value) return
        if (_durum.value !is EkranDurumu.Hazir) _durum.value = EkranDurumu.Yukleniyor
        _yenileniyor.value = true
        viewModelScope.launch {
            _durum.value = try {
                EkranDurumu.Hazir(hesapla(ben))
            } catch (e: Exception) {
                EkranDurumu.Hata("İstatistikler yüklenemedi")
            } finally {
                _yenileniyor.value = false
            }
        }
    }

    private suspend fun hesapla(ben: String): IstatistikOzeti? = coroutineScope {
        val ilanlarIs = async { IlanDeposu.kullanicininIlanlari(ben) }
        val sayaclarIs = async { IstatistikDeposu.sayaclarim() }
        // Teklif ve mesaj okunamazsa istatistiklerin geri kalanı yine gösterilir
        val tekliflerIs = async { runCatching { TeklifDeposu.gelenTeklifleriGetir() }.getOrDefault(emptyList()) }
        val sohbetlerIs = async { runCatching { MesajDeposu.sohbetlerimiGetir() }.getOrDefault(emptyList()) }

        val ilanlar = ilanlarIs.await()
        if (ilanlar.isEmpty()) return@coroutineScope null
        val sayaclar = sayaclarIs.await()
        val gunler = TarihYardimcisi.sonGunler(GUN_SAYISI)
        val ilanIdleri = ilanlar.map { it.ilanId }.toSet()
        val gunluk = runCatching {
            IstatistikDeposu.gunlukGoruntulenmeler(sayaclar.keys.filter { it in ilanIdleri }, GUN_SAYISI)
        }.getOrDefault(emptyMap())

        IstatistikHesaplayici.hesapla(
            ilanlar = ilanlar,
            sayaclar = sayaclar.mapValues { IstatistikHesaplayici.Sayac(it.value.goruntulenme, it.value.favori) },
            gunlukToplam = gunluk,
            gunler = gunler,
            teklifler = tekliflerIs.await(),
            sohbetler = sohbetlerIs.await()
                .filter { it.saticiId == ben }
                .map { IstatistikHesaplayici.SohbetOzeti(it.ilanId, it.aliciId) }
        )
    }

    companion object {
        const val GUN_SAYISI = 14
    }
}
