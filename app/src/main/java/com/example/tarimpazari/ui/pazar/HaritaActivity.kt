package com.example.tarimpazari.ui.pazar

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.HataYardimcisi
import com.example.tarimpazari.ortak.KonumYardimcisi
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ortak.grafik.TurkiyeHaritasiView
import com.example.tarimpazari.veri.IlSinirlari
import com.example.tarimpazari.veri.depo.IlanDeposu
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * İlanların Türkiye haritası: 81 il sınırlarıyla internetsiz çizilir, ilan olan iller
 * yeşille boyanır ve ilan sayısı yazar. Bir ile dokununca o ilin ilanları açılabilir;
 * "Konumum" en yakın illeri listeler. Harita sunucusu ya da API anahtarı gerekmez.
 */
class HaritaActivity : TemelActivity() {

    private lateinit var harita: TurkiyeHaritasiView
    private lateinit var kartBaslik: TextView
    private lateinit var kartAciklama: TextView
    private lateinit var btnKartIlanlar: Button
    private lateinit var kart: LinearLayout

    private val sehirIlanSayilari = HashMap<String, Int>()
    private var toplamIlan = 0

    private val izinIste = registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
        if (verildi) konumumuBul()
        else Toast.makeText(this, "Konum izni verilmediği için yakınındaki ilanlar gösterilemiyor", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_harita)

        harita = findViewById(R.id.haritaTurkiye)
        kart = findViewById(R.id.layoutHaritaKart)
        kartBaslik = findViewById(R.id.txtHaritaKartBaslik)
        kartAciklama = findViewById(R.id.txtHaritaKartAciklama)
        btnKartIlanlar = findViewById(R.id.btnHaritaIlanlar)

        harita.ilSecildi = { il -> ilSecildi(il) }
        findViewById<Button>(R.id.btnKonumum).setOnClickListener {
            if (KonumYardimcisi.izinVarMi(this)) konumumuBul() else izinIste.launch(KonumYardimcisi.IZIN)
        }

        lifecycleScope.launch {
            // İl sınırları uygulamanın içinde (assets/iller.json); internet gerekmez
            try {
                val iller = withContext(Dispatchers.Default) {
                    IlSinirlari.coz(assets.open("iller.json").bufferedReader().use { it.readText() })
                }
                harita.illeriAyarla(iller)
            } catch (e: Exception) {
                kartiGoster("Harita açılamadı", HataYardimcisi.aciklama(e, "Haritayı yükleme"), null)
                return@launch
            }
            ilanlariYukle()
        }
    }

    private suspend fun ilanlariYukle() {
        try {
            // Süresi dolan ilanlar haritada da sayılmaz
            val ilanlar = IlanDeposu.tumIlanlar().filter { it.aktifMi() }
            sehirIlanSayilari.clear()
            ilanlar.map { it.sehir }.filter { it.isNotBlank() }.forEach { sehir ->
                sehirIlanSayilari[sehir] = (sehirIlanSayilari[sehir] ?: 0) + 1
            }
            toplamIlan = ilanlar.size
            harita.sayilariAyarla(sehirIlanSayilari)
            genelKart()
        } catch (e: Exception) {
            kartiGoster("İlanlar yüklenemedi", HataYardimcisi.aciklama(e, "İlanları yükleme"), null)
        }
    }

    private fun genelKart() {
        kartiGoster(
            "Türkiye geneli",
            "$toplamIlan ilan, ${sehirIlanSayilari.size} ilde. Bir ile dokun; iki parmakla yakınlaştırabilirsin.",
            null
        )
    }

    private fun ilSecildi(il: String) {
        val sayi = sehirIlanSayilari[il] ?: 0
        if (sayi == 0) {
            kartiGoster(il, "Bu ilde henüz ilan yok.", null)
        } else {
            kartiGoster(il, "$sayi ilan", il)
        }
    }

    private fun kartiGoster(baslik: String, aciklama: String, sehir: String?) {
        kart.visibility = View.VISIBLE
        kartBaslik.text = baslik
        kartAciklama.text = aciklama
        kartAciklama.visibility = if (aciklama.isBlank()) View.GONE else View.VISIBLE
        if (sehir == null) {
            btnKartIlanlar.visibility = View.GONE
        } else {
            btnKartIlanlar.visibility = View.VISIBLE
            btnKartIlanlar.text = "$sehir İlanlarını Gör"
            btnKartIlanlar.setOnClickListener {
                startActivity(
                    Intent(this, AliciAnaSayfaActivity::class.java)
                        .putExtra(AliciAnaSayfaActivity.EK_SEHIR, sehir)
                )
            }
        }
    }

    private fun konumumuBul() {
        kartiGoster("Konumun bulunuyor...", "", null)
        lifecycleScope.launch {
            val konum = KonumYardimcisi.konumAl(this@HaritaActivity)
            if (konum == null) {
                kartiGoster("Konum alınamadı", "Telefonun konum servisinin açık olduğundan emin ol.", null)
                return@launch
            }
            harita.konumuAyarla(konum.enlem, konum.boylam)

            // İlan olan illeri uzaklığa göre sırala
            val yakinlar = sehirIlanSayilari.keys
                .mapNotNull { s -> KonumYardimcisi.sehreUzaklikKm(konum, s)?.let { s to it } }
                .sortedBy { it.second }
                .take(5)
            if (yakinlar.isEmpty()) {
                kartiGoster("Yakınında ilan yok", "Henüz ilan verilmiş bir il bulunamadı.", null)
            } else {
                val metin = yakinlar.joinToString("\n") { (s, km) ->
                    "$s: ${sehirIlanSayilari[s]} ilan (~${km.toInt()} km)"
                }
                harita.seciliyiAyarla(yakinlar.first().first)
                kartiGoster("Yakınındaki ilanlar", metin, yakinlar.first().first)
            }
        }
    }
}
