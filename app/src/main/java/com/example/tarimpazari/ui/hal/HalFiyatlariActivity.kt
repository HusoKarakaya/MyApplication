package com.example.tarimpazari.ui.hal

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.ListeDurumu
import com.example.tarimpazari.ortak.MetinYardimcisi
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.veri.depo.HalFiyatlari
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.launch

/** İzmir Hali'nin günlük sebze-meyve fiyatları: arama ve türe göre süzme. */
class HalFiyatlariActivity : TemelActivity() {

    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var listeDurumu: ListeDurumu
    private lateinit var adapter: HalAdapter
    private lateinit var edtAra: EditText
    private lateinit var txtTarih: TextView
    private lateinit var cipler: ChipGroup

    private var tumUrunler: List<HalFiyatlari.HalUrunu> = emptyList()
    private var seciliTur = TUMU

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hal_fiyatlari)

        swipe = findViewById(R.id.swipeHal)
        listeDurumu = ListeDurumu(findViewById(R.id.layoutBosDurum))
        edtAra = findViewById(R.id.edtHalAra)
        txtTarih = findViewById(R.id.txtHalTarih)
        cipler = findViewById(R.id.chipHalTurleri)
        findViewById<TextView>(R.id.txtHalKaynak).text = HalFiyatlari.KAYNAK

        val recycler = findViewById<RecyclerView>(R.id.recyclerHal)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = HalAdapter()
        recycler.adapter = adapter

        swipe.setColorSchemeResources(R.color.yesil)
        swipe.setOnChildScrollUpCallback { _, _ -> recycler.canScrollVertically(-1) }
        swipe.setOnRefreshListener { yukle(zorla = true) }

        edtAra.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = suz()
        })

        yukle(zorla = false)
    }

    private fun yukle(zorla: Boolean) {
        swipe.isRefreshing = true
        lifecycleScope.launch {
            val bulten = HalFiyatlari.bultenGetir(zorla)
            swipe.isRefreshing = false
            if (bulten == null) {
                txtTarih.text = ""
                tumUrunler = emptyList()
                adapter.ayarla(emptyList())
                listeDurumu.hata("Hal fiyatları alınamadı") { yukle(zorla = true) }
                return@launch
            }
            txtTarih.text = "Bülten tarihi: ${HalFiyatlari.tarihYazisi(bulten.tarih)} • ${bulten.urunler.size} ürün"
            tumUrunler = bulten.urunler
            turCipleriniKur()
            suz()
        }
    }

    private fun turCipleriniKur() {
        cipler.removeAllViews()
        val turler = listOf(TUMU) + tumUrunler.map { it.tur }.filter { it.isNotBlank() }.distinct().sorted()
        turler.forEach { tur ->
            val cip = LayoutInflater.from(this).inflate(R.layout.item_kategori_chip, cipler, false) as Chip
            cip.id = View.generateViewId()
            cip.text = tur
            cip.isChecked = tur == seciliTur
            cip.setOnCheckedChangeListener { _, secili ->
                if (secili) {
                    seciliTur = tur
                    suz()
                }
            }
            cipler.addView(cip)
        }
    }

    private fun suz() {
        val aranan = MetinYardimcisi.aramaIcinDuzenle(edtAra.text?.toString() ?: "")
        val sonuc = tumUrunler.filter {
            (seciliTur == TUMU || it.tur == seciliTur) &&
                (aranan.isBlank() || MetinYardimcisi.aramaIcinDuzenle(it.ad).contains(aranan))
        }
        adapter.ayarla(sonuc)
        if (sonuc.isEmpty() && tumUrunler.isNotEmpty()) listeDurumu.bos("Ürün bulunamadı", "Başka bir kelimeyle aramayı deneyin.")
        else if (sonuc.isNotEmpty()) listeDurumu.gizle()
    }

    private inner class HalAdapter : RecyclerView.Adapter<HalAdapter.Tutucu>() {
        private var liste: List<HalFiyatlari.HalUrunu> = emptyList()

        inner class Tutucu(v: View) : RecyclerView.ViewHolder(v) {
            val txtAd: TextView = v.findViewById(R.id.txtHalUrunAdi)
            val txtTur: TextView = v.findViewById(R.id.txtHalUrunTur)
            val txtFiyat: TextView = v.findViewById(R.id.txtHalUrunFiyat)
        }

        fun ayarla(yeni: List<HalFiyatlari.HalUrunu>) {
            liste = yeni
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Tutucu(
            LayoutInflater.from(parent.context).inflate(R.layout.item_hal_urunu, parent, false)
        )

        override fun onBindViewHolder(holder: Tutucu, position: Int) {
            val u = liste[position]
            holder.txtAd.text = u.ad
            holder.txtTur.text = u.tur
            holder.txtFiyat.text = u.fiyatYazisi()
        }

        override fun getItemCount() = liste.size
    }

    companion object {
        private const val TUMU = "Tümü"
    }
}
