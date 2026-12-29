package com.example.tarimpazari.ui.pazar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tarimpazari.ortak.SehirKoordinatlari
import com.example.tarimpazari.veri.IlanFiltresi
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.depo.IlanDeposu
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Pazar ana sayfası (MVVM): tüm ilanlar bir kez indirilir; arama, kategori, şehir ve
 * sıralama değiştikçe liste [IlanFiltresi] ile yeniden hesaplanır.
 */
class AnaSayfaViewModel : ViewModel() {

    data class Durum(
        val yukleniyor: Boolean = true,
        val hata: Boolean = false,
        /** Filtreden önceki ilan sayısı. */
        val toplamIlan: Int = 0,
        val ilanlar: List<Urun> = emptyList(),
        val kriter: IlanFiltresi.Kriter = IlanFiltresi.Kriter()
    )

    private val tumIlanlar = MutableStateFlow<List<Urun>>(emptyList())
    private val kriter = MutableStateFlow(IlanFiltresi.Kriter())
    private val yukleniyor = MutableStateFlow(false)
    private val hata = MutableStateFlow(false)
    private var ilkYuklemeYapildi = false

    /** Geçerli arama ölçütleri (anında; [durum] bir sonraki çizimde güncellenir). */
    val guncelKriter: IlanFiltresi.Kriter get() = kriter.value

    val durum: StateFlow<Durum> = combine(tumIlanlar, kriter, yukleniyor, hata) { ilanlar, k, y, h ->
        Durum(
            yukleniyor = y,
            hata = h && ilanlar.isEmpty(),
            toplamIlan = ilanlar.size,
            ilanlar = IlanFiltresi.uygula(ilanlar, k),
            kriter = k
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Durum())

    fun ilkYukleme() {
        if (ilkYuklemeYapildi) return
        ilkYuklemeYapildi = true
        yenile()
    }

    fun yenile() {
        if (yukleniyor.value) return
        yukleniyor.value = true
        viewModelScope.launch {
            try {
                tumIlanlar.value = IlanDeposu.tumIlanlar()
                hata.value = false
            } catch (e: Exception) {
                hata.value = true
            } finally {
                yukleniyor.value = false
            }
        }
    }

    fun aramaDegisti(metin: String) = kriter.update { it.copy(aranan = metin) }
    fun kategoriSec(kategori: String) = kriter.update { it.copy(kategori = kategori) }
    fun sehirSec(sehir: String) = kriter.update { it.copy(sehir = sehir) }
    fun siralamaSec(siralama: IlanFiltresi.Siralama) = kriter.update { it.copy(siralama = siralama) }
    fun yakinaGoreSirala(konum: SehirKoordinatlari.Konum) =
        kriter.update { it.copy(siralama = IlanFiltresi.Siralama.YAKIN, konum = konum) }
}
