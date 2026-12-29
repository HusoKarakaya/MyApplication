package com.example.tarimpazari.ui.arama

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.ListeDurumu
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.pazar.AliciAnaSayfaActivity
import com.example.tarimpazari.veri.IlanFiltresi
import com.example.tarimpazari.veri.depo.KayitliAramaDeposu
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.launch

/** Kayıtlı aramalar ve her birinde son bakıştan beri gelen yeni ilan sayısı. */
class KayitliAramalarActivity : TemelActivity() {

    private lateinit var adapter: AramaAdapter
    private lateinit var listeDurumu: ListeDurumu
    private lateinit var progress: LinearProgressIndicator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_kayitli_aramalar)

        progress = findViewById(R.id.progressAramalar)
        listeDurumu = ListeDurumu(findViewById(R.id.layoutBosDurum))
        val recycler = findViewById<RecyclerView>(R.id.recyclerAramalar)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = AramaAdapter()
        recycler.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        yukle()
    }

    private fun yukle() {
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val liste = KayitliAramaDeposu.yeniIlanSayilari()
                adapter.ayarla(liste)
                if (liste.isEmpty()) {
                    listeDurumu.bos(
                        "Kayıtlı araman yok",
                        "Pazarda bir arama yap ya da filtre seç, sonra \"Aramayı Kaydet\"e dokun. Yeni ilan gelince burada görürsün."
                    )
                } else {
                    listeDurumu.gizle()
                }
            } catch (e: Exception) {
                listeDurumu.hata("Kayıtlı aramalar yüklenemedi") { yukle() }
            }
            progress.visibility = View.GONE
        }
    }

    private fun ac(arama: KayitliAramaDeposu.KayitliArama) {
        lifecycleScope.launch {
            try { KayitliAramaDeposu.gorulduIsaretle(arama.id) } catch (e: Exception) { /* sayaç sonra düzelir */ }
        }
        startActivity(
            Intent(this, AliciAnaSayfaActivity::class.java)
                .putExtra(AliciAnaSayfaActivity.EK_ARANAN, arama.kriter.aranan)
                .putExtra(AliciAnaSayfaActivity.EK_KATEGORI, arama.kriter.kategori)
                .putExtra(AliciAnaSayfaActivity.EK_SEHIR, arama.kriter.sehir)
        )
    }

    private fun sil(arama: KayitliAramaDeposu.KayitliArama) {
        lifecycleScope.launch {
            try {
                KayitliAramaDeposu.sil(arama.id)
                yukle()
            } catch (e: Exception) {
                Toast.makeText(this@KayitliAramalarActivity, "Arama silinemedi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private inner class AramaAdapter : RecyclerView.Adapter<AramaAdapter.Tutucu>() {

        private var liste: List<KayitliAramaDeposu.YeniIlanSayisi> = emptyList()

        fun ayarla(yeni: List<KayitliAramaDeposu.YeniIlanSayisi>) {
            liste = yeni
            notifyDataSetChanged()
        }

        inner class Tutucu(v: View) : RecyclerView.ViewHolder(v) {
            val txtBaslik: TextView = v.findViewById(R.id.txtAramaBaslik)
            val txtYeni: TextView = v.findViewById(R.id.txtAramaYeni)
            val btnSil: Button = v.findViewById(R.id.btnAramaSil)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Tutucu(
            LayoutInflater.from(parent.context).inflate(R.layout.item_kayitli_arama, parent, false)
        )

        override fun onBindViewHolder(holder: Tutucu, position: Int) {
            val oge = liste[position]
            holder.txtBaslik.text = IlanFiltresi.baslik(oge.arama.kriter)
            val yeniVar = oge.yeniSayi > 0
            holder.txtYeni.text = if (yeniVar) "${oge.yeniSayi} yeni ilan" else "Yeni ilan yok"
            holder.txtYeni.backgroundTintList = ColorStateList.valueOf(
                getColor(if (yeniVar) R.color.durum_bekliyor else R.color.durum_pasif)
            )
            holder.txtYeni.setTextColor(getColor(if (yeniVar) R.color.durum_bekliyor_metin else R.color.durum_pasif_metin))
            holder.itemView.setOnClickListener { ac(oge.arama) }
            holder.btnSil.setOnClickListener { sil(oge.arama) }
        }

        override fun getItemCount() = liste.size
    }
}
