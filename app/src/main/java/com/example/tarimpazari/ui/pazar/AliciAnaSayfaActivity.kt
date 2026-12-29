package com.example.tarimpazari.ui.pazar

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.KonumYardimcisi
import com.example.tarimpazari.ortak.ListeDurumu
import com.example.tarimpazari.ortak.SehirSecici
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.veri.IlanFiltresi
import com.example.tarimpazari.veri.Sabitler
import com.example.tarimpazari.veri.depo.KayitliAramaDeposu
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * Pazar ana sayfası (MVVM). İlanları ve filtreleri [AnaSayfaViewModel] tutar;
 * bu sınıf sadece listeyi çizer ve seçimleri ViewModel'e iletir.
 */
class AliciAnaSayfaActivity : TemelActivity() {

    private val viewModel: AnaSayfaViewModel by viewModels()

    private lateinit var adapter: UrunAdapter
    private lateinit var swipeYenile: SwipeRefreshLayout
    private lateinit var txtSonucSayisi: TextView
    private lateinit var btnSehirSec: Button
    private lateinit var btnSiralama: Button
    private lateinit var listeDurumu: ListeDurumu
    private var ilkAcilis = true

    private val konumIzni = registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
        if (verildi) yakinaGoreSirala()
        else Toast.makeText(this, "Konum izni olmadan yakınlığa göre sıralanamıyor", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alici_ana_sayfa)

        val edtArama = findViewById<EditText>(R.id.edtArama)
        swipeYenile = findViewById(R.id.swipeYenile)
        txtSonucSayisi = findViewById(R.id.txtSonucSayisi)
        btnSehirSec = findViewById(R.id.btnSehirSec)
        btnSiralama = findViewById(R.id.btnSiralama)
        listeDurumu = ListeDurumu(findViewById(R.id.layoutBosDurum))
        val recyclerUrunler = findViewById<RecyclerView>(R.id.recyclerUrunler)

        recyclerUrunler.layoutManager = LinearLayoutManager(this)
        adapter = UrunAdapter(ArrayList())
        recyclerUrunler.adapter = adapter

        swipeYenile.setColorSchemeResources(R.color.yesil)
        // Liste aşağı kaydırılmışken yenileme tetiklenmesin
        swipeYenile.setOnChildScrollUpCallback { _, _ -> recyclerUrunler.canScrollVertically(-1) }
        swipeYenile.setOnRefreshListener { viewModel.yenile() }

        findViewById<Button>(R.id.btnFavorilerim).setOnClickListener {
            startActivity(Intent(this, FavorilerimActivity::class.java))
        }
        btnSehirSec.setOnClickListener {
            SehirSecici.goster(this, tumuSecenegi = true) { secilen -> viewModel.sehirSec(secilen) }
        }
        btnSiralama.setOnClickListener { siralamaPenceresi() }
        findViewById<Button>(R.id.btnHarita).setOnClickListener {
            startActivity(Intent(this, HaritaActivity::class.java))
        }

        // Haritadan bir il ya da kayıtlı bir arama seçilerek gelindiyse uygula (sadece ilk açılışta)
        if (savedInstanceState == null) {
            intent.getStringExtra(EK_SEHIR)?.takeIf { it in Sabitler.SEHIRLER }?.let { viewModel.sehirSec(it) }
            intent.getStringExtra(EK_KATEGORI)?.takeIf { it in Sabitler.KATEGORILER }?.let { viewModel.kategoriSec(it) }
            intent.getStringExtra(EK_ARANAN)?.takeIf { it.isNotBlank() }?.let {
                edtArama.setText(it)
                viewModel.aramaDegisti(it)
            }
        }
        findViewById<Button>(R.id.btnAramaKaydet).setOnClickListener { aramayiKaydet() }
        kategoriCipleriniKur()
        edtArama.doAfterTextChanged { viewModel.aramaDegisti(it?.toString() ?: "") }

        viewModel.ilkYukleme()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.durum.collect { ciz(it) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // İlk açılışta ViewModel zaten yüklüyor; geri dönüldüğünde (ör. ilan silindiyse) yenile
        if (!ilkAcilis) viewModel.yenile()
        ilkAcilis = false
    }

    private fun ciz(d: AnaSayfaViewModel.Durum) {
        swipeYenile.isRefreshing = d.yukleniyor
        adapter.listeyiGuncelle(ArrayList(d.ilanlar))
        txtSonucSayisi.text = if (d.toplamIlan == 0) "" else "${d.ilanlar.size} ilan"
        btnSehirSec.text = if (d.kriter.sehir == IlanFiltresi.TUMU) "Şehir: Tümü" else d.kriter.sehir
        btnSiralama.text = d.kriter.siralama.kisaEtiket

        when {
            d.hata -> listeDurumu.hata("İlanlar yüklenemedi") { viewModel.yenile() }
            d.ilanlar.isNotEmpty() -> listeDurumu.gizle()
            d.yukleniyor && d.toplamIlan == 0 -> listeDurumu.gizle()
            d.toplamIlan == 0 -> listeDurumu.bos("Henüz ilan yok", "Çiftçiler ilan verdikçe burada görünecek.")
            else -> listeDurumu.bos("Aramanıza uygun ilan bulunamadı", "Filtreleri değiştirmeyi deneyin.")
        }
    }

    private fun kategoriCipleriniKur() {
        val grup = findViewById<ChipGroup>(R.id.chipKategoriler)
        val secili = viewModel.guncelKriter.kategori
        (listOf(IlanFiltresi.TUMU) + Sabitler.KATEGORILER).forEach { kategori ->
            val cip = LayoutInflater.from(this).inflate(R.layout.item_kategori_chip, grup, false) as Chip
            cip.id = View.generateViewId()
            cip.text = kategori
            cip.isChecked = kategori == secili
            cip.setOnCheckedChangeListener { _, isaretli ->
                if (isaretli) viewModel.kategoriSec(kategori)
            }
            grup.addView(cip)
        }
    }

    private fun aramayiKaydet() {
        val kriter = viewModel.guncelKriter
        if (IlanFiltresi.bosMu(kriter)) {
            Toast.makeText(this, "Önce bir şey ara ya da kategori veya şehir seç", Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            val mesaj = try {
                if (KayitliAramaDeposu.kaydet(kriter)) "Arama kaydedildi. Yeni ilan gelince ana menüde görürsün."
                else "Bu arama zaten kayıtlı"
            } catch (e: IllegalStateException) {
                e.message ?: "Arama kaydedilemedi"
            } catch (e: Exception) {
                "Arama kaydedilemedi"
            }
            Toast.makeText(this@AliciAnaSayfaActivity, mesaj, Toast.LENGTH_LONG).show()
        }
    }

    private fun siralamaPenceresi() {
        val secenekler = IlanFiltresi.Siralama.values().map { it.etiket }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle("Sırala")
            .setSingleChoiceItems(secenekler, viewModel.guncelKriter.siralama.ordinal) { dialog, konum ->
                dialog.dismiss()
                val secilen = IlanFiltresi.Siralama.values()[konum]
                if (secilen == IlanFiltresi.Siralama.YAKIN) {
                    if (KonumYardimcisi.izinVarMi(this)) yakinaGoreSirala() else konumIzni.launch(KonumYardimcisi.IZIN)
                } else {
                    viewModel.siralamaSec(secilen)
                }
            }
            .show()
    }

    private fun yakinaGoreSirala() {
        swipeYenile.isRefreshing = true
        lifecycleScope.launch {
            val konum = KonumYardimcisi.konumAl(this@AliciAnaSayfaActivity)
            swipeYenile.isRefreshing = viewModel.durum.value.yukleniyor
            if (konum == null) {
                Toast.makeText(this@AliciAnaSayfaActivity, "Konum alınamadı. Konum servisini açıp tekrar dene.", Toast.LENGTH_LONG).show()
                return@launch
            }
            viewModel.yakinaGoreSirala(konum)
            KonumYardimcisi.enYakinSehir(konum)?.let {
                Toast.makeText(this@AliciAnaSayfaActivity, "Sana en yakın il: $it", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        const val EK_SEHIR = "sehir"
        const val EK_KATEGORI = "kategori"
        const val EK_ARANAN = "aranan"
    }
}
