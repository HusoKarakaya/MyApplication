package com.example.tarimpazari.ui.yonetici

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.EkranDurumu
import com.example.tarimpazari.ortak.ListeDurumu
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ortak.grafik.CubukGrafikView
import com.example.tarimpazari.ortak.grafik.HalkaGrafikView
import com.example.tarimpazari.ortak.grafik.YatayCubukGrafikView
import com.example.tarimpazari.veri.IstatistikHesaplayici
import com.example.tarimpazari.veri.YoneticiOzeti
import kotlinx.coroutines.launch

/** Yönetici istatistikleri ekranı (Yönetici Paneli'nden açılır). */
class YoneticiIstatistikActivity : TemelActivity() {

    private val viewModel: YoneticiIstatistikViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_yonetici_istatistik)

        val swipe = findViewById<SwipeRefreshLayout>(R.id.swipeYonIstatistik)
        val icerik = findViewById<View>(R.id.layoutYonIstatistikIcerik)
        val listeDurumu = ListeDurumu(findViewById(R.id.layoutBosDurum))
        swipe.setColorSchemeResources(R.color.yesil)
        swipe.setOnRefreshListener { viewModel.yenile() }

        viewModel.ilkYukleme()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.yetkisiz.collect { yetkisiz ->
                        if (yetkisiz) {
                            Toast.makeText(this@YoneticiIstatistikActivity, "Bu ekran sadece yöneticiler içindir", Toast.LENGTH_LONG).show()
                            finish()
                        }
                    }
                }
                viewModel.durum.collect { durum ->
                    swipe.isRefreshing = durum is EkranDurumu.Yukleniyor
                    when (durum) {
                        is EkranDurumu.Yukleniyor -> listeDurumu.gizle()
                        is EkranDurumu.Hata -> {
                            icerik.visibility = View.GONE
                            listeDurumu.hata(durum.mesaj) { viewModel.yenile() }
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

    private fun ciz(o: YoneticiOzeti) {
        findViewById<TextView>(R.id.txtYonKullanici).text = o.kullaniciSayisi.toString()
        findViewById<TextView>(R.id.txtYonAktifIlan).text = o.aktifIlan.toString()
        findViewById<TextView>(R.id.txtYonAktifIlanEtiket).text =
            if (o.suresiDolanIlan > 0) "Pazardaki ilan (${o.suresiDolanIlan} süresi dolmuş)" else "Pazardaki ilan"
        findViewById<TextView>(R.id.txtYonTeklif).text = o.toplamTeklif.toString()
        findViewById<TextView>(R.id.txtYonSikayet).text = o.acikSikayet.toString()
        findViewById<TextView>(R.id.txtYonSikayetEtiket).text = "Açık şikâyet (toplam ${o.toplamSikayet})"

        findViewById<CubukGrafikView>(R.id.grafikYonGunluk)
            .veriyiAyarla(IstatistikHesaplayici.gunEtiketleri(o.gunlukIlan))

        val halka = findViewById<HalkaGrafikView>(R.id.grafikYonTeklif)
        halka.veriyiAyarla(o.teklifDurumlari, "teklif")
        listOf(
            R.id.txtYonLejantBekleyen to "Yanıt bekleyen",
            R.id.txtYonLejantKabul to "Kabul edilen",
            R.id.txtYonLejantRed to "Reddedilen",
            R.id.txtYonLejantGeriCekilen to "Geri çekilen"
        ).forEachIndexed { i, (id, etiket) ->
            val txt = findViewById<TextView>(id)
            txt.text = "$etiket: ${o.teklifDurumlari[i]}"
            txt.compoundDrawableTintList = ColorStateList.valueOf(halka.renkler[i % halka.renkler.size])
        }
        findViewById<TextView>(R.id.txtYonKabulOrani).text = o.kabulOrani?.let {
            "Satıcıların yanıtladığı tekliflerin %$it kadarı kabul edildi."
        } ?: "Henüz yanıtlanmış teklif yok."

        dagilim(R.id.grafikYonKategori, R.id.txtYonKategoriBos, o.kategoriler)
        dagilim(R.id.grafikYonUrun, R.id.txtYonUrunBos, o.urunler)
        dagilim(R.id.grafikYonSehir, R.id.txtYonSehirBos, o.sehirler)
    }

    private fun dagilim(grafikId: Int, bosId: Int, veriler: List<Pair<String, Long>>) {
        val grafik = findViewById<YatayCubukGrafikView>(grafikId)
        grafik.visibility = if (veriler.isEmpty()) View.GONE else View.VISIBLE
        findViewById<TextView>(bosId).visibility = if (veriler.isEmpty()) View.VISIBLE else View.GONE
        if (veriler.isNotEmpty()) grafik.veriyiAyarla(veriler)
    }
}
