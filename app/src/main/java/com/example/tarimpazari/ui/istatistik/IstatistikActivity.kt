package com.example.tarimpazari.ui.istatistik

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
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
import com.example.tarimpazari.ui.pazar.UrunDetayActivity
import com.example.tarimpazari.ui.teklif.TekliflerActivity
import com.example.tarimpazari.veri.IstatistikHesaplayici
import com.example.tarimpazari.veri.IstatistikOzeti
import com.example.tarimpazari.veri.TeklifKurallari
import kotlinx.coroutines.launch

/** Satıcı istatistikleri: özet sayılar, günlük görüntülenme, teklif durumu ve ilan bazında tablo. */
class IstatistikActivity : TemelActivity() {

    private val viewModel: IstatistikViewModel by viewModels()

    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var icerik: View
    private lateinit var listeDurumu: ListeDurumu

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_istatistik)

        swipe = findViewById(R.id.swipeIstatistik)
        icerik = findViewById(R.id.layoutIstatistikIcerik)
        listeDurumu = ListeDurumu(findViewById(R.id.layoutBosDurum))
        swipe.setColorSchemeResources(R.color.yesil)
        swipe.setOnRefreshListener { viewModel.yenile() }
        findViewById<Button>(R.id.btnIstTeklifler).setOnClickListener { TekliflerActivity.gelenleriAc(this) }

        viewModel.ilkYukleme()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.yenileniyor.collect { swipe.isRefreshing = it } }
                viewModel.durum.collect { durum ->
                    when (durum) {
                        is EkranDurumu.Yukleniyor -> listeDurumu.gizle()
                        is EkranDurumu.Hata -> {
                            icerik.visibility = View.GONE
                            listeDurumu.hata(durum.mesaj) { viewModel.yenile() }
                        }
                        is EkranDurumu.Hazir -> {
                            val ozet = durum.veri
                            if (ozet == null) {
                                icerik.visibility = View.GONE
                                listeDurumu.bos("Henüz ilanın yok", "İlan verdiğinde görüntülenme, favori ve teklif sayıların burada görünecek.")
                            } else {
                                listeDurumu.gizle()
                                icerik.visibility = View.VISIBLE
                                ciz(ozet)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun ciz(ozet: IstatistikOzeti) {
        findViewById<TextView>(R.id.txtIstGoruntulenme).text = ozet.toplamGoruntulenme.toString()
        findViewById<TextView>(R.id.txtIstFavori).text = ozet.toplamFavori.toString()
        findViewById<TextView>(R.id.txtIstTeklif).text = ozet.toplamTeklif.toString()
        findViewById<TextView>(R.id.txtIstTeklifEtiket).text =
            if (ozet.bekleyenTeklif > 0) "Teklif (${ozet.bekleyenTeklif} yanıt bekliyor)" else "Teklif"
        findViewById<TextView>(R.id.txtIstMesaj).text = ozet.mesajlasanAlici.toString()

        // Günlük görüntülenme
        val gunluk = IstatistikHesaplayici.gunEtiketleri(ozet.gunluk)
        findViewById<CubukGrafikView>(R.id.grafikGunluk).veriyiAyarla(gunluk)
        findViewById<TextView>(R.id.txtGunlukBos).visibility =
            if (gunluk.all { it.second == 0L }) View.VISIBLE else View.GONE

        // Teklif durumu (renk sırası halka grafikle aynı)
        val halka = findViewById<HalkaGrafikView>(R.id.grafikTeklif)
        halka.veriyiAyarla(
            listOf(ozet.bekleyenTeklif, ozet.kabulEdilenTeklif, ozet.reddedilenTeklif, ozet.geriCekilenTeklif),
            "teklif"
        )
        val lejantlar = listOf(
            R.id.txtLejantBekleyen to "Yanıt bekleyen: ${ozet.bekleyenTeklif}",
            R.id.txtLejantKabul to "Kabul edilen: ${ozet.kabulEdilenTeklif}",
            R.id.txtLejantRed to "Reddedilen: ${ozet.reddedilenTeklif}",
            R.id.txtLejantGeriCekilen to "Geri çekilen: ${ozet.geriCekilenTeklif}"
        )
        lejantlar.forEachIndexed { i, (id, yazi) ->
            val txt = findViewById<TextView>(id)
            txt.text = yazi
            txt.compoundDrawableTintList = ColorStateList.valueOf(halka.renkler[i % halka.renkler.size])
        }
        findViewById<TextView>(R.id.txtTeklifOrani).text = ozet.teklifOrani?.let {
            "Görüntülenmelerin yaklaşık %$it kadarı teklife dönüştü."
        } ?: "Henüz görüntülenme olmadığı için oran hesaplanamadı."

        // En çok bakılan 5 ilan
        findViewById<YatayCubukGrafikView>(R.id.grafikIlanlar)
            .veriyiAyarla(ozet.ilanlar.take(5).map { it.urunAdi to it.goruntulenme })

        // İlan bazında satırlar
        val satirlar = findViewById<LinearLayout>(R.id.layoutIlanSatirlari)
        satirlar.removeAllViews()
        val cizici = LayoutInflater.from(this)
        ozet.ilanlar.forEach { ilan ->
            val satir = cizici.inflate(R.layout.item_istatistik_ilan, satirlar, false)
            satir.findViewById<TextView>(R.id.txtIstIlanAdi).text = ilan.urunAdi
            satir.findViewById<TextView>(R.id.txtIstIlanSayilar).text =
                "${ilan.goruntulenme} görüntülenme · ${ilan.favori} favori · ${ilan.teklif} teklif · ${ilan.mesajlasanAlici} alıcı"
            val rozet = satir.findViewById<TextView>(R.id.txtIstIlanBekleyen)
            if (ilan.bekleyenTeklif > 0) {
                rozet.text = "${ilan.bekleyenTeklif} yeni teklif"
                rozet.backgroundTintList = ColorStateList.valueOf(getColor(R.color.durum_bekliyor))
                rozet.setTextColor(getColor(R.color.durum_bekliyor_metin))
                rozet.visibility = View.VISIBLE
            } else {
                rozet.visibility = View.GONE
            }
            val enYuksek = satir.findViewById<TextView>(R.id.txtIstIlanEnYuksek)
            val fiyat = ilan.enYuksekTeklif
            enYuksek.visibility = if (fiyat == null) View.GONE else View.VISIBLE
            if (fiyat != null) enYuksek.text = "En yüksek açık teklif: ${TeklifKurallari.sayiYazisi(fiyat)} TL"
            satir.setOnClickListener {
                startActivity(
                    Intent(this, UrunDetayActivity::class.java)
                        .putExtra("ilanId", ilan.ilanId)
                        .putExtra("kendiIlani", true)
                )
            }
            satirlar.addView(satir)
        }
    }
}
