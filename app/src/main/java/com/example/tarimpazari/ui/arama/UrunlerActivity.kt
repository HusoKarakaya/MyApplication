package com.example.tarimpazari.ui.arama

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.pazar.AliciAnaSayfaActivity
import com.example.tarimpazari.veri.Sabitler
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.UrunKatalogu
import com.example.tarimpazari.veri.depo.IlanDeposu
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.launch

/**
 * Ürünlere göz at: kategori seçilir (Sebze, Meyve...), o kategorinin ürünleri listelenir;
 * ürüne dokununca pazar o ürünün ilanlarıyla açılır. Ürünün yanında kaç ilan olduğu yazar.
 */
class UrunlerActivity : TemelActivity() {

    private var ilanlar: List<Urun> = emptyList()
    private var seciliKategori = Sabitler.KATEGORILER.first()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_urunler)

        seciliKategori = savedInstanceState?.getString("kategori") ?: seciliKategori
        val kategoriler = findViewById<ChipGroup>(R.id.chipUrunKategorileri)
        Sabitler.KATEGORILER.forEach { kategori ->
            val cip = LayoutInflater.from(this).inflate(R.layout.item_kategori_chip, kategoriler, false) as Chip
            cip.id = View.generateViewId()
            cip.text = kategori
            cip.isChecked = kategori == seciliKategori
            cip.setOnCheckedChangeListener { _, isaretli ->
                if (isaretli) {
                    seciliKategori = kategori
                    urunleriGoster()
                }
            }
            kategoriler.addView(cip)
        }
        findViewById<Button>(R.id.btnKategoriTumIlanlar).setOnClickListener {
            pazariAc(aranan = "")
        }

        urunleriGoster()
        val progress = findViewById<LinearProgressIndicator>(R.id.progressUrunler)
        lifecycleScope.launch {
            ilanlar = try {
                IlanDeposu.tumIlanlar().filter { it.aktifMi() }
            } catch (e: Exception) {
                emptyList() // ilan sayıları gelmese de ürün listesi kullanılabilir
            }
            progress.visibility = View.GONE
            urunleriGoster()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("kategori", seciliKategori)
    }

    private fun urunleriGoster() {
        val grup = findViewById<ChipGroup>(R.id.chipUrunler)
        grup.removeAllViews()
        val kalemler = UrunKatalogu.kalemler(seciliKategori, ilanlar)
        kalemler.forEach { kalem ->
            val cip = Chip(this)
            cip.isCheckable = false
            cip.text = if (kalem.ilanSayisi > 0) "${kalem.ad}  ·  ${kalem.ilanSayisi}" else kalem.ad
            if (kalem.ilanSayisi > 0) cip.setChipBackgroundColorResource(R.color.kutu_yesil)
            cip.setOnClickListener { pazariAc(aranan = kalem.ad) }
            grup.addView(cip)
        }
        val ilanli = kalemler.count { it.ilanSayisi > 0 }
        findViewById<TextView>(R.id.txtUrunlerBilgi).text =
            if (ilanli > 0) "$seciliKategori: $ilanli üründe ilan var (yeşil olanlar). Bir ürüne dokun, ilanları açılsın."
            else "Bir ürüne dokun, o ürünün ilanları açılsın."
        findViewById<Button>(R.id.btnKategoriTumIlanlar).text = "Tüm $seciliKategori ilanları"
    }

    private fun pazariAc(aranan: String) {
        startActivity(
            Intent(this, AliciAnaSayfaActivity::class.java)
                .putExtra(AliciAnaSayfaActivity.EK_KATEGORI, seciliKategori)
                .putExtra(AliciAnaSayfaActivity.EK_ARANAN, aranan)
        )
    }
}
