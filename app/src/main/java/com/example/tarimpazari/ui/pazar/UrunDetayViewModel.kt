package com.example.tarimpazari.ui.pazar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tarimpazari.veri.GuvenilirSatici
import com.example.tarimpazari.veri.Teklif
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.depo.DegerlendirmeDeposu
import com.example.tarimpazari.veri.depo.FavoriDeposu
import com.example.tarimpazari.veri.depo.HalFiyatlari
import com.example.tarimpazari.veri.depo.IlanDeposu
import com.example.tarimpazari.veri.depo.IstatistikDeposu
import com.example.tarimpazari.veri.depo.ProfilFotoDeposu
import com.example.tarimpazari.veri.depo.SaticiProfili
import com.example.tarimpazari.veri.depo.SikayetDeposu
import com.example.tarimpazari.veri.depo.TeklifDeposu
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * İlan detayı ekranının verisi (MVVM). İlan, fotoğraflar, satıcı, hal fiyatı, favori ve
 * teklif durumu burada yüklenir; ekran döndürülünce tekrar indirilmez.
 */
class UrunDetayViewModel(uygulama: Application) : AndroidViewModel(uygulama) {

    data class Durum(
        val yukleniyor: Boolean = true,
        val urun: Urun? = null,
        /** İlan silinmiş ya da okunamadı: ekran kapanır. */
        val bulunamadi: Boolean = false,
        val fotolar: List<ByteArray> = emptyList(),
        val satici: SaticiProfili.Bilgi? = null,
        val saticiFoto: ByteArray? = null,
        val saticiYazisi: String = "Satıcı bilgileri yükleniyor...",
        val puanYazisi: String? = null,
        val guvenilirSatici: Boolean = false,
        val halYazisi: String? = null,
        val favoride: Boolean = false,
        val favoriMesgul: Boolean = false,
        val teklif: Teklif? = null,
        val teklifYuklendi: Boolean = false,
        val teklifMesgul: Boolean = false,
        /** Giriş yapan kişi ilanın sahibi mi (Ürünlerim'den açılmasa da). */
        val benimIlanim: Boolean = false
    )

    private val _durum = MutableStateFlow(Durum())
    val durum: StateFlow<Durum> = _durum

    private val _mesajlar = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val mesajlar: SharedFlow<String> = _mesajlar

    private var ilanId: String? = null

    fun yukle(yeniIlanId: String, kendiIlani: Boolean) {
        if (ilanId != null) return
        ilanId = yeniIlanId
        viewModelScope.launch {
            val urun = try {
                IlanDeposu.ilanGetir(yeniIlanId)
            } catch (e: Exception) {
                null
            }
            if (urun == null) {
                _durum.update { it.copy(yukleniyor = false, bulunamadi = true) }
                return@launch
            }
            val benimId = FirebaseAuth.getInstance().currentUser?.uid
            val benimIlanim = kendiIlani || (benimId != null && urun.kullaniciId == benimId)
            _durum.update {
                it.copy(
                    yukleniyor = false,
                    urun = urun,
                    benimIlanim = benimIlanim,
                    fotolar = urun.kartFotoBytes?.let { foto -> listOf(foto) } ?: emptyList()
                )
            }

            launch { IstatistikDeposu.goruntulenmeKaydet(getApplication(), urun.ilanId, urun.kullaniciId) }
            launch { buyukFotolariYukle(urun) }
            launch { saticiyiYukle(urun.kullaniciId) }
            launch { saticiFotosunuYukle(urun.kullaniciId) }
            launch { halFiyatiniYukle(urun) }
            if (!benimIlanim) {
                launch { favoriyiYukle(urun.ilanId) }
                launch { teklifiYukle(urun.ilanId) }
            }
        }
    }

    private suspend fun buyukFotolariYukle(urun: Urun) {
        if (urun.fotoSayisi <= 0) return
        try {
            val fotolar = IlanDeposu.fotolariGetir(urun.ilanId)
            if (fotolar.isNotEmpty()) _durum.update { it.copy(fotolar = fotolar) }
        } catch (e: Exception) {
            // Büyük fotoğraflar gelmezse önizleme ekranda kalır
        }
    }

    private suspend fun saticiyiYukle(kullaniciId: String) {
        if (kullaniciId.isBlank()) {
            _durum.update { it.copy(saticiYazisi = "Satıcı bilgisi bulunamadı") }
            return
        }
        // Satıcının sadece herkese açık bilgileri okunur (ad soyad + telefon).
        // Adres ve e-posta "kullanicilar" belgesinde kalır; güvenlik kuralları onları korur.
        try {
            val bilgi = SaticiProfili.getir(kullaniciId)
            if (bilgi == null) {
                _durum.update { it.copy(saticiYazisi = "Satıcının iletişim bilgisi henüz yok") }
                return
            }
            _durum.update {
                it.copy(
                    satici = bilgi,
                    saticiYazisi = "${bilgi.adSoyad}\nTelefon: ${bilgi.telefon.ifBlank { "Belirtilmemiş" }}"
                )
            }
            try {
                val ozet = DegerlendirmeDeposu.ozetGetir(kullaniciId)
                _durum.update { it.copy(
                    puanYazisi = DegerlendirmeDeposu.yaziyaCevir(ozet),
                    guvenilirSatici = GuvenilirSatici.mi(ozet.ortalama, ozet.sayi)
                )  }
            } catch (e: Exception) {
                // Puan gelmezse sadece iletişim bilgisi kalır
            }
        } catch (e: Exception) {
            _durum.update { it.copy(saticiYazisi = "Satıcı bilgileri yüklenemedi") }
        }
    }

    private suspend fun saticiFotosunuYukle(kullaniciId: String) {
        val foto = try { ProfilFotoDeposu.getir(kullaniciId) } catch (e: Exception) { null }
        if (foto != null) _durum.update { it.copy(saticiFoto = foto) }
    }

    /** İzmir Hali'ndeki fiyatla karşılaştırma (ücretsiz açık veri). Bulunamazsa gösterilmez. */
    private suspend fun halFiyatiniYukle(urun: Urun) {
        try {
            val bulten = HalFiyatlari.bultenGetir() ?: return
            val eslesen = HalFiyatlari.eslesenler(bulten, urun.urunAdi, urun.urunCinsi).firstOrNull() ?: return
            val karsilastirma = HalFiyatlari.karsilastir(eslesen, urun.fiyat, urun.birim)
            val yazi = buildString {
                append("İzmir Hali (${HalFiyatlari.tarihYazisi(bulten.tarih)}): ${eslesen.ad}\n")
                append(eslesen.fiyatYazisi())
                if (karsilastirma != null) append("\n").append(karsilastirma)
            }
            _durum.update { it.copy(halYazisi = yazi) }
        } catch (e: Exception) {
            // Hal verisi gelmezse bölüm gizli kalır
        }
    }

    private suspend fun favoriyiYukle(ilanId: String) {
        val favoride = try { FavoriDeposu.favorideMi(ilanId) } catch (e: Exception) { false }
        _durum.update { it.copy(favoride = favoride) }
    }

    private suspend fun teklifiYukle(ilanId: String) {
        val teklif = try { TeklifDeposu.benimTeklifim(ilanId) } catch (e: Exception) { null }
        _durum.update { it.copy(teklif = teklif, teklifYuklendi = true) }
    }

    fun favoriDegistir() {
        val simdiki = _durum.value
        val urun = simdiki.urun ?: return
        if (simdiki.favoriMesgul) return
        _durum.update { it.copy(favoriMesgul = true) }
        viewModelScope.launch {
            try {
                val ekle = !simdiki.favoride
                if (ekle) FavoriDeposu.ekle(urun.ilanId) else FavoriDeposu.cikar(urun.ilanId)
                IstatistikDeposu.favoriDegisti(urun.ilanId, urun.kullaniciId, ekle)
                _durum.update { it.copy(favoride = ekle, favoriMesgul = false) }
            } catch (e: Exception) {
                _durum.update { it.copy(favoriMesgul = false) }
                _mesajlar.tryEmit("Favoriler güncellenemedi")
            }
        }
    }

    fun teklifVer(fiyat: Double, miktar: Double?, aciklama: String) {
        val urun = _durum.value.urun ?: return
        if (_durum.value.teklifMesgul) return
        _durum.update { it.copy(teklifMesgul = true) }
        viewModelScope.launch {
            try {
                val teklif = TeklifDeposu.teklifVer(urun, fiyat, miktar, aciklama)
                _durum.update { it.copy(teklif = teklif, teklifMesgul = false) }
                _mesajlar.tryEmit("Teklifin satıcıya iletildi")
            } catch (e: Exception) {
                _durum.update { it.copy(teklifMesgul = false) }
                _mesajlar.tryEmit("Teklif gönderilemedi, tekrar dene")
            }
        }
    }

    fun teklifiGeriCek() {
        val teklif = _durum.value.teklif ?: return
        if (_durum.value.teklifMesgul) return
        _durum.update { it.copy(teklifMesgul = true) }
        viewModelScope.launch {
            try {
                TeklifDeposu.geriCek(teklif)
                val guncel = try { TeklifDeposu.benimTeklifim(teklif.ilanId) } catch (e: Exception) { null }
                _durum.update { it.copy(teklif = guncel, teklifMesgul = false) }
                _mesajlar.tryEmit("Teklifin geri çekildi")
            } catch (e: Exception) {
                _durum.update { it.copy(teklifMesgul = false) }
                _mesajlar.tryEmit("Teklif geri çekilemedi")
            }
        }
    }

    /** İlan sahibi süresi dolan ilanı 30 gün daha yayına alır. */
    fun ilaniYenile() {
        val urun = _durum.value.urun ?: return
        viewModelScope.launch {
            try {
                IlanDeposu.yenile(urun.ilanId)
                _durum.update { it.copy(urun = urun.copy(yenilenmeTarihi = System.currentTimeMillis())) }
                _mesajlar.tryEmit("İlan 30 gün daha yayında")
            } catch (e: Exception) {
                _mesajlar.tryEmit("İlan yenilenemedi")
            }
        }
    }

    fun sikayetEt(sebep: String) {
        val id = ilanId ?: return
        viewModelScope.launch {
            try {
                SikayetDeposu.sikayetEt(id, sebep)
                _mesajlar.tryEmit("Şikâyetin alındı, teşekkürler")
            } catch (e: Exception) {
                _mesajlar.tryEmit("Şikâyet gönderilemedi")
            }
        }
    }
}
