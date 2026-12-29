package com.example.tarimpazari.ui.mesaj

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.ListeDurumu
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.veri.depo.MesajDeposu
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.example.tarimpazari.ortak.FotoGosterici
import com.example.tarimpazari.veri.depo.ProfilFotoDeposu
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Kullanıcının tüm sohbetleri (alıcı ya da satıcı olarak), anlık güncellenir. */
class MesajlarimActivity : TemelActivity() {

    private var dinleyici: ListenerRegistration? = null
    private lateinit var adapter: SohbetAdapter
    private lateinit var listeDurumu: ListeDurumu
    private lateinit var progress: LinearProgressIndicator
    private lateinit var benimId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mesajlarim)

        benimId = FirebaseAuth.getInstance().currentUser?.uid ?: run {
            finish()
            return
        }
        progress = findViewById(R.id.progressMesajlarim)
        listeDurumu = ListeDurumu(findViewById(R.id.layoutBosDurum))
        val recycler = findViewById<RecyclerView>(R.id.recyclerSohbetler)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = SohbetAdapter()
        recycler.adapter = adapter
    }

    override fun onStart() {
        super.onStart()
        if (!::benimId.isInitialized) return
        dinleyici = MesajDeposu.sohbetleriDinle(
            onDegisti = { sohbetler ->
                progress.visibility = View.GONE
                adapter.ayarla(sohbetler)
                if (sohbetler.isEmpty()) {
                    listeDurumu.bos("Henüz mesajın yok", "Bir ilanın detayında \"Mesaj Gönder\"e dokunarak satıcıya yazabilirsin.")
                } else {
                    listeDurumu.gizle()
                }
            },
            onHata = {
                progress.visibility = View.GONE
                listeDurumu.hata("Mesajlar yüklenemedi") { recreate() }
            }
        )
    }

    override fun onStop() {
        dinleyici?.remove()
        dinleyici = null
        super.onStop()
    }

    private inner class SohbetAdapter : RecyclerView.Adapter<SohbetAdapter.Tutucu>() {

        private var sohbetler: List<MesajDeposu.Sohbet> = emptyList()
        private val tarihBicimi = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())

        inner class Tutucu(v: View) : RecyclerView.ViewHolder(v) {
            val txtKisi: TextView = v.findViewById(R.id.txtSohbetKisi)
            val txtIlan: TextView = v.findViewById(R.id.txtSohbetIlan)
            val txtSon: TextView = v.findViewById(R.id.txtSohbetSonMesaj)
            val txtTarih: TextView = v.findViewById(R.id.txtSohbetTarih)
            val imgKisi: ImageView = v.findViewById(R.id.imgSohbetKisi)
            var fotoIsi: Job? = null
        }

        fun ayarla(yeni: List<MesajDeposu.Sohbet>) {
            sohbetler = yeni
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Tutucu(
            LayoutInflater.from(parent.context).inflate(R.layout.item_sohbet, parent, false)
        )

        override fun onBindViewHolder(holder: Tutucu, position: Int) {
            val s = sohbetler[position]
            val rol = if (s.saticiBenMiyim(benimId)) "Alıcı" else "Satıcı"
            holder.txtKisi.text = "${s.karsiTarafAdi(benimId)} ($rol)"
            holder.txtIlan.text = s.ilanAdi
            val onEk = if (s.sonGonderen == benimId) "Sen: " else ""
            holder.txtSon.text = onEk + s.sonMesaj
            holder.txtTarih.text = if (s.sonTarih > 0) tarihBicimi.format(Date(s.sonTarih)) else ""
            // Karşı tarafın profil fotoğrafı (önbellekten; yoksa kişi simgesi)
            val karsiTaraf = if (s.saticiBenMiyim(benimId)) s.aliciId else s.saticiId
            holder.fotoIsi?.cancel()
            FotoGosterici.profilGoster(holder.imgKisi, null)
            holder.fotoIsi = lifecycleScope.launch {
                val foto = try { ProfilFotoDeposu.getir(karsiTaraf) } catch (e: Exception) { null }
                if (foto != null) FotoGosterici.profilGoster(holder.imgKisi, foto)
            }
            holder.itemView.setOnClickListener {
                SohbetActivity.sohbetiAc(this@MesajlarimActivity, s, benimId)
            }
        }

        override fun getItemCount() = sohbetler.size
    }
}
