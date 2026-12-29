package com.example.tarimpazari.ui.pazar

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.EkranDurumu
import com.example.tarimpazari.ortak.ListeDurumu
import com.example.tarimpazari.ortak.TarihYardimcisi
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ortak.grafik.CizgiGrafikView
import com.example.tarimpazari.veri.FiyatGecmisi
import com.example.tarimpazari.veri.TeklifKurallari
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.depo.HalFiyatlari
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.launch

/** Ürünün fiyat geçmişi: uygulamadaki ilanların ve İzmir Hali'nin kilogram fiyatları. */
class FiyatGecmisiActivity : TemelActivity() {

    private val viewModel: FiyatGecmisiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fiyat_gecmisi)

        val urunAdi = intent.getStringExtra(EK_URUN_ADI)
        if (urunAdi.isNullOrBlank()) {
            finish()
            return
        }
        ustCubuk?.title = "Fiyat geçmişi: $urunAdi"
        val progress = findViewById<LinearProgressIndicator>(R.id.progressFiyatGecmisi)
        val icerik = findViewById<View>(R.id.layoutFiyatGecmisiIcerik)
        val listeDurumu = ListeDurumu(findViewById(R.id.layoutBosDurum))

        viewModel.yukle(urunAdi, intent.getStringExtra(EK_URUN_CINSI) ?: "")
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.durum.collect { durum ->
                    progress.visibility = if (durum is EkranDurumu.Yukleniyor) View.VISIBLE else View.GONE
                    when (durum) {
                        is EkranDurumu.Yukleniyor -> listeDurumu.gizle()
                        is EkranDurumu.Hata -> {
                            icerik.visibility = View.GONE
                            listeDurumu.hata(durum.mesaj) { viewModel.tekrarDene() }
                        }
                        is EkranDurumu.Hazir -> {
                            listeDurumu.gizle()
                            icerik.visibility = View.VISIBLE
                            ciz(durum.veri)
                        }
                    }
                }
            }
        }
    }

    private fun tl(deger: Double?): String = deger?.let { "${TeklifKurallari.sayiYazisi(it)} TL" } ?: "—"

    private fun ciz(o: FiyatGecmisi.Ozet) {
        findViewById<TextView>(R.id.txtFgIlanOrtalama).text = tl(o.ilanOrtalamasi)
        findViewById<TextView>(R.id.txtFgIlanOrtalamaEtiket).text =
            if (o.ilanSayisi > 0) "Uygulamada ortalama (${o.ilanSayisi} ilan, kg)" else "Uygulamada son 90 günde kg ilanı yok"
        findViewById<TextView>(R.id.txtFgHal).text = tl(o.sonHal)
        findViewById<TextView>(R.id.txtFgHalEtiket).text = o.halUrunAdi?.let { "İzmir Hali ($it, kg)" } ?: "Hal fiyatı bulunamadı"
        findViewById<TextView>(R.id.txtFgAralik).text =
            if (o.enDusukIlan != null && o.enYuksekIlan != null) "İlan fiyatları: ${tl(o.enDusukIlan)} ile ${tl(o.enYuksekIlan)} arasında (kg)"
            else "Kg ya da ton biriminde ilan olmadığı için ilan fiyatı karşılaştırılamıyor."

        val grafik = findViewById<CizgiGrafikView>(R.id.grafikFiyatGecmisi)
        grafik.veriyiAyarla(
            o.gunler.map { TarihYardimcisi.anahtardanKisaGun(it.anahtar) },
            listOf(o.gunler.map { it.ilanOrtalamasi }, o.gunler.map { it.halOrtalamasi })
        )
        val bos = o.gunler.all { it.ilanOrtalamasi == null && it.halOrtalamasi == null }
        findViewById<TextView>(R.id.txtFgGrafikBos).visibility = if (bos) View.VISIBLE else View.GONE
        findViewById<TextView>(R.id.txtFgLejantIlan).compoundDrawableTintList = ColorStateList.valueOf(grafik.seriRenkleri[0])
        findViewById<TextView>(R.id.txtFgLejantHal).compoundDrawableTintList = ColorStateList.valueOf(grafik.seriRenkleri[1])
        findViewById<TextView>(R.id.txtFgKaynak).text =
            "Fiyatlar kilogram başına TL'dir. Çuval ve kasa ilanları ağırlıkları bilinmediği için dahil edilmez. ${HalFiyatlari.KAYNAK}"
    }

    companion object {
        private const val EK_URUN_ADI = "urunAdi"
        private const val EK_URUN_CINSI = "urunCinsi"

        fun ac(context: Context, urun: Urun) = context.startActivity(
            Intent(context, FiyatGecmisiActivity::class.java)
                .putExtra(EK_URUN_ADI, urun.urunAdi)
                .putExtra(EK_URUN_CINSI, urun.urunCinsi)
        )
    }
}
