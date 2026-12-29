package com.example.tarimpazari.ui.teklif

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tarimpazari.ortak.EkranDurumu
import com.example.tarimpazari.veri.Teklif
import com.example.tarimpazari.veri.depo.TeklifDeposu
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Teklifler ekranının durumu. İki kullanım:
 *  - GELEN: satıcıya gelen teklifler (kabul et / reddet)
 *  - VERDIGIM: alıcının verdiği teklifler (geri çek)
 * Liste Firestore'dan anlık dinlenir; ekran döndürülünce yeniden yüklenmez.
 */
class TekliflerViewModel : ViewModel() {

    enum class Mod { GELEN, VERDIGIM }

    data class Liste(val teklifler: List<Teklif>, val bekleyenSayisi: Int, val toplamSayi: Int)

    private val _durum = MutableStateFlow<EkranDurumu<Liste>>(EkranDurumu.Yukleniyor)
    val durum: StateFlow<EkranDurumu<Liste>> = _durum

    /** İşlemi süren tekliflerin kimlikleri (o kartın butonları pasif olur). */
    private val _islemde = MutableStateFlow<Set<String>>(emptySet())
    val islemde: StateFlow<Set<String>> = _islemde

    /** Bir kez gösterilecek kısa mesajlar (Toast). */
    private val _mesajlar = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val mesajlar: SharedFlow<String> = _mesajlar

    private val sadeceBekleyenler = MutableStateFlow(true)
    private var mod: Mod? = null
    private var dinleme: Job? = null

    fun baslat(yeniMod: Mod) {
        if (mod != null) return
        mod = yeniMod
        dinle()
    }

    fun tekrarDene() {
        _durum.value = EkranDurumu.Yukleniyor
        dinle()
    }

    fun filtreyiDegistir(sadeceBekleyen: Boolean) {
        sadeceBekleyenler.value = sadeceBekleyen
    }

    private fun dinle() {
        val kaynak = when (mod) {
            Mod.GELEN -> TeklifDeposu.gelenTeklifler()
            Mod.VERDIGIM -> TeklifDeposu.verdigimTeklifler()
            null -> return
        }
        dinleme?.cancel()
        dinleme = viewModelScope.launch {
            combine(kaynak, sadeceBekleyenler) { tumu, sadeceBekleyen ->
                Liste(
                    teklifler = if (sadeceBekleyen) tumu.filter { it.bekliyor } else tumu,
                    bekleyenSayisi = tumu.count { it.bekliyor },
                    toplamSayi = tumu.size
                )
            }
                .catch { _durum.value = EkranDurumu.Hata("Teklifler yüklenemedi") }
                .collect { _durum.value = EkranDurumu.Hazir(it) }
        }
    }

    fun kabulEt(teklif: Teklif) = islem(teklif, "Teklif kabul edildi. Alıcıya mesaj gönderildi.") {
        TeklifDeposu.yanitla(teklif, kabul = true)
    }

    fun reddet(teklif: Teklif) = islem(teklif, "Teklif reddedildi") {
        TeklifDeposu.yanitla(teklif, kabul = false)
    }

    fun geriCek(teklif: Teklif) = islem(teklif, "Teklifin geri çekildi") {
        TeklifDeposu.geriCek(teklif)
    }

    private fun islem(teklif: Teklif, basariMesaji: String, yap: suspend () -> Unit) {
        if (teklif.id in _islemde.value) return
        _islemde.value = _islemde.value + teklif.id
        viewModelScope.launch {
            try {
                yap()
                _mesajlar.tryEmit(basariMesaji)
            } catch (e: Exception) {
                _mesajlar.tryEmit("İşlem yapılamadı, tekrar dene")
            } finally {
                _islemde.value = _islemde.value - teklif.id
            }
        }
    }
}
