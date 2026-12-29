package com.example.tarimpazari.ui.yonetici

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.FotoGosterici
import com.example.tarimpazari.ortak.ListeDurumu
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.pazar.UrunDetayActivity
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.depo.IlanDeposu
import com.example.tarimpazari.veri.depo.YoneticiDeposu
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Yönetici paneli: kullanıcı şikâyetlerini inceleme, ilan kaldırma, şikâyeti kapatma. */
class YoneticiActivity : TemelActivity() {

    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var listeDurumu: ListeDurumu
    private lateinit var adapter: SikayetAdapter
    private lateinit var swKapali: MaterialSwitch
    private lateinit var txtOzet: TextView

    private var tumSikayetler: List<YoneticiDeposu.Sikayet> = emptyList()
    private val ilanlar = HashMap<String, Urun?>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_yonetici)

        swipe = findViewById(R.id.swipeYonetici)
        listeDurumu = ListeDurumu(findViewById(R.id.layoutBosDurum))
        swKapali = findViewById(R.id.swKapaliSikayetler)
        txtOzet = findViewById(R.id.txtYoneticiOzet)
        val recycler = findViewById<RecyclerView>(R.id.recyclerSikayetler)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = SikayetAdapter()
        recycler.adapter = adapter

        swipe.setColorSchemeResources(R.color.yesil)
        swipe.setOnChildScrollUpCallback { _, _ -> recycler.canScrollVertically(-1) }
        swipe.setOnRefreshListener { yukle() }
        swKapali.setOnCheckedChangeListener { _, _ -> listeyiGoster() }
        findViewById<Button>(R.id.btnYoneticiIstatistik).setOnClickListener {
            startActivity(Intent(this, YoneticiIstatistikActivity::class.java))
        }

        // Yönetici olmayan biri bu ekrana bir şekilde gelirse geri gönder
        lifecycleScope.launch {
            if (!YoneticiDeposu.yoneticiMiyim()) {
                Toast.makeText(this@YoneticiActivity, "Bu ekran sadece yöneticiler içindir", Toast.LENGTH_LONG).show()
                finish()
            } else {
                yukle()
            }
        }
    }

    private fun yukle() {
        swipe.isRefreshing = true
        lifecycleScope.launch {
            try {
                tumSikayetler = YoneticiDeposu.sikayetleriGetir()
                // Şikâyet edilen ilanların adlarını ve fotoğraflarını getir
                tumSikayetler.map { it.ilanId }.distinct().filter { it.isNotBlank() && it !in ilanlar }.forEach { id ->
                    ilanlar[id] = try { IlanDeposu.ilanGetir(id) } catch (e: Exception) { null }
                }
                listeyiGoster()
            } catch (e: Exception) {
                listeDurumu.hata("Şikâyetler yüklenemedi") { yukle() }
            }
            swipe.isRefreshing = false
        }
    }

    private fun listeyiGoster() {
        val acikSayisi = tumSikayetler.count { it.acik }
        txtOzet.text = "$acikSayisi açık şikâyet, toplam ${tumSikayetler.size}"
        val gosterilecek = if (swKapali.isChecked) tumSikayetler else tumSikayetler.filter { it.acik }
        adapter.ayarla(gosterilecek)
        if (gosterilecek.isEmpty()) listeDurumu.bos("İncelenecek şikâyet yok", "Yeni şikâyetler burada görünecek.")
        else listeDurumu.gizle()
    }

    private fun ilaniKaldirSor(sikayet: YoneticiDeposu.Sikayet) {
        val ad = ilanlar[sikayet.ilanId]?.urunAdi ?: "Bu ilan"
        MaterialAlertDialogBuilder(this)
            .setTitle("İlan kaldırılsın mı?")
            .setMessage("\"$ad\" ilanı fotoğraflarıyla birlikte kalıcı olarak silinecek ve bu ilana ait şikâyetler kapatılacak.")
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaldır") { _, _ ->
                lifecycleScope.launch {
                    try {
                        YoneticiDeposu.ilaniKaldir(sikayet.ilanId, tumSikayetler)
                        ilanlar[sikayet.ilanId] = null
                        Toast.makeText(this@YoneticiActivity, "İlan kaldırıldı", Toast.LENGTH_SHORT).show()
                        yukle()
                    } catch (e: Exception) {
                        Toast.makeText(this@YoneticiActivity, "İlan kaldırılamadı", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun sikayetiKapat(sikayet: YoneticiDeposu.Sikayet) {
        lifecycleScope.launch {
            try {
                YoneticiDeposu.sikayetiKapat(sikayet.id)
                yukle()
            } catch (e: Exception) {
                Toast.makeText(this@YoneticiActivity, "Şikâyet kapatılamadı", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private inner class SikayetAdapter : RecyclerView.Adapter<SikayetAdapter.Tutucu>() {

        private var liste: List<YoneticiDeposu.Sikayet> = emptyList()
        private val tarihBicimi = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())

        inner class Tutucu(v: View) : RecyclerView.ViewHolder(v) {
            val img: ImageView = v.findViewById(R.id.imgSikayetIlan)
            val txtIlan: TextView = v.findViewById(R.id.txtSikayetIlan)
            val txtSebep: TextView = v.findViewById(R.id.txtSikayetSebep)
            val txtTarih: TextView = v.findViewById(R.id.txtSikayetTarih)
            val btnGor: Button = v.findViewById(R.id.btnSikayetIlaniGor)
            val btnKaldir: Button = v.findViewById(R.id.btnSikayetIlaniKaldir)
            val btnKapat: Button = v.findViewById(R.id.btnSikayetKapat)
        }

        fun ayarla(yeni: List<YoneticiDeposu.Sikayet>) {
            liste = yeni
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Tutucu(
            LayoutInflater.from(parent.context).inflate(R.layout.item_sikayet, parent, false)
        )

        override fun onBindViewHolder(holder: Tutucu, position: Int) {
            val s = liste[position]
            val urun = ilanlar[s.ilanId]
            holder.txtIlan.text = urun?.let { "${it.urunAdi} • ${it.sehir}" } ?: "İlan kaldırılmış"
            holder.txtSebep.text = s.sebep
            holder.txtTarih.text = tarihBicimi.format(Date(s.tarih)) + if (s.acik) "" else "  •  İncelendi"
            FotoGosterici.goster(holder.img, urun?.kartFotoBytes)

            holder.btnGor.isEnabled = urun != null
            holder.btnKaldir.isEnabled = urun != null
            holder.btnKapat.visibility = if (s.acik) View.VISIBLE else View.GONE

            holder.btnGor.setOnClickListener {
                startActivity(Intent(this@YoneticiActivity, UrunDetayActivity::class.java).putExtra("ilanId", s.ilanId))
            }
            holder.btnKaldir.setOnClickListener { ilaniKaldirSor(s) }
            holder.btnKapat.setOnClickListener { sikayetiKapat(s) }
        }

        override fun getItemCount() = liste.size
    }
}
