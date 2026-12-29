package com.example.tarimpazari.ui.pazar

import com.example.tarimpazari.R
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.ortak.KonumYardimcisi
import com.example.tarimpazari.ortak.SehirKoordinatlari
import com.example.tarimpazari.ortak.TemelActivity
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
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File

/**
 * İlanların haritası: her ilde kaç ilan olduğunu gösterir, "Konumum" ile en yakın illeri listeler.
 * Harita OpenStreetMap'ten gelir (osmdroid): API anahtarı ve faturalandırma gerektirmez.
 */
class HaritaActivity : TemelActivity() {

    private lateinit var harita: MapView
    private lateinit var kartBaslik: TextView
    private lateinit var kartAciklama: TextView
    private lateinit var btnKartIlanlar: Button
    private lateinit var kart: LinearLayout

    private val sehirIlanSayilari = HashMap<String, Int>()
    private var konumIsareti: Marker? = null

    private val izinIste = registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
        if (verildi) konumumuBul()
        else Toast.makeText(this, "Konum izni verilmediği için yakınındaki ilanlar gösterilemiyor", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // osmdroid ayarları: OpenStreetMap kuralları gereği uygulama kendini tanıtmalı;
        // harita parçaları uygulamanın kendi önbellek klasöründe tutulur (depolama izni gerekmez).
        val ayar = Configuration.getInstance()
        ayar.userAgentValue = packageName
        ayar.osmdroidBasePath = File(cacheDir, "osmdroid")
        ayar.osmdroidTileCache = File(ayar.osmdroidBasePath, "tiles")

        setContentView(R.layout.activity_harita)

        harita = findViewById(R.id.haritaGorunumu)
        kart = findViewById(R.id.layoutHaritaKart)
        kartBaslik = findViewById(R.id.txtHaritaKartBaslik)
        kartAciklama = findViewById(R.id.txtHaritaKartAciklama)
        btnKartIlanlar = findViewById(R.id.btnHaritaIlanlar)

        harita.setTileSource(TileSourceFactory.MAPNIK)
        harita.setMultiTouchControls(true)
        harita.minZoomLevel = 5.0
        harita.controller.setZoom(6.0)
        harita.controller.setCenter(GeoPoint(39.0, 35.2)) // Türkiye'nin ortası
        harita.overlays.add(CopyrightOverlay(this))

        findViewById<Button>(R.id.btnKonumum).setOnClickListener {
            if (KonumYardimcisi.izinVarMi(this)) konumumuBul() else izinIste.launch(KonumYardimcisi.IZIN)
        }

        ilanlariYukle()
    }

    private fun ilanlariYukle() {
        lifecycleScope.launch {
            try {
                // Süresi dolan ilanlar haritada da sayılmaz
                val belgeler = FirebaseFirestore.getInstance().collection(IlanDeposu.ILANLAR).get().await()
                    .documents.map { Urun.belgedenOlustur(it) }.filter { it.aktifMi() }
                sehirIlanSayilari.clear()
                belgeler.map { it.sehir }.filter { it.isNotBlank() }.forEach { sehir ->
                    sehirIlanSayilari[sehir] = (sehirIlanSayilari[sehir] ?: 0) + 1
                }
                isaretleriCiz()
                kartiGoster(
                    "Türkiye geneli",
                    "${belgeler.size} ilan, ${sehirIlanSayilari.size} ilde. Bir ile dokun ya da \"Konumum\" ile yakınındakileri gör.",
                    null
                )
            } catch (e: Exception) {
                kartiGoster("İlanlar yüklenemedi", "İnternet bağlantınızı kontrol edip tekrar açın.", null)
            }
        }
    }

    private fun isaretleriCiz() {
        harita.overlays.removeAll { it is Marker && it != konumIsareti }
        sehirIlanSayilari.forEach { (sehir, sayi) ->
            val konum = SehirKoordinatlari.KONUMLAR[sehir] ?: return@forEach
            val isaret = Marker(harita)
            isaret.position = GeoPoint(konum.enlem, konum.boylam)
            isaret.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            isaret.title = sehir
            isaret.snippet = "$sayi ilan"
            isaret.setOnMarkerClickListener { _, _ ->
                kartiGoster(sehir, "$sayi ilan", sehir)
                true
            }
            harita.overlays.add(isaret)
        }
        harita.invalidate()
    }

    private fun kartiGoster(baslik: String, aciklama: String, sehir: String?) {
        kart.visibility = View.VISIBLE
        kartBaslik.text = baslik
        kartAciklama.text = aciklama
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
            val nokta = GeoPoint(konum.enlem, konum.boylam)
            konumIsareti?.let { harita.overlays.remove(it) }
            val benimIsaretim = Marker(harita).apply {
                position = nokta
                title = "Konumun"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            konumIsareti = benimIsaretim
            harita.overlays.add(benimIsaretim)
            harita.controller.animateTo(nokta, 8.0, 1200L)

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
                kartiGoster("Yakınındaki ilanlar", metin, yakinlar.first().first)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        harita.onResume()
    }

    override fun onPause() {
        harita.onPause()
        super.onPause()
    }
}
