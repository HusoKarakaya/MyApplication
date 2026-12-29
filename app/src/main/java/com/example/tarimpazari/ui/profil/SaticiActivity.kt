package com.example.tarimpazari.ui.profil

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.FotoGosterici
import com.example.tarimpazari.veri.GuvenilirSatici
import com.example.tarimpazari.veri.depo.ProfilFotoDeposu
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ortak.YukleniyorDialog
import com.example.tarimpazari.ui.pazar.UrunAdapter
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.depo.DegerlendirmeDeposu
import com.example.tarimpazari.veri.depo.IlanDeposu
import com.example.tarimpazari.veri.depo.Moderasyon
import com.example.tarimpazari.veri.depo.SaticiProfili
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Satıcının profil sayfası: ortalama puan, yorumlar ve yayındaki ilanları. */
class SaticiActivity : TemelActivity() {

    private lateinit var saticiId: String
    private lateinit var yukleniyor: YukleniyorDialog
    private lateinit var ilanAdapter: UrunAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_satici)

        saticiId = intent.getStringExtra("saticiId") ?: ""
        if (saticiId.isBlank()) {
            finish()
            return
        }
        yukleniyor = YukleniyorDialog(this)

        val recycler = findViewById<RecyclerView>(R.id.recyclerSaticiIlanlari)
        recycler.layoutManager = LinearLayoutManager(this)
        ilanAdapter = UrunAdapter(ArrayList())
        recycler.adapter = ilanAdapter

        val benimId = FirebaseAuth.getInstance().currentUser?.uid
        val btnDegerlendir = findViewById<Button>(R.id.btnDegerlendir)
        if (benimId != null && benimId != saticiId) {
            btnDegerlendir.visibility = View.VISIBLE
            btnDegerlendir.setOnClickListener { degerlendirmePenceresi() }
        }

        yukle()
    }

    private fun yukle() {
        val progress = findViewById<LinearProgressIndicator>(R.id.progressSatici)
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            val db = FirebaseFirestore.getInstance()
            try {
                val profil = db.collection(SaticiProfili.KOLEKSIYON).document(saticiId).get().await()
                findViewById<TextView>(R.id.txtSaticiAdi).text = profil.getString("adSoyad") ?: "Satıcı"
                launch {
                    val foto = try { ProfilFotoDeposu.getir(saticiId) } catch (e: Exception) { null }
                    FotoGosterici.profilGoster(findViewById(R.id.imgSaticiFoto), foto)
                }
            } catch (e: Exception) {
                // Ad gelmezse "Satıcı" yazısı kalır
            }

            try {
                val ozet = DegerlendirmeDeposu.ozetGetir(saticiId)
                findViewById<TextView>(R.id.txtSaticiPuan).text = DegerlendirmeDeposu.yaziyaCevir(ozet)
                findViewById<TextView>(R.id.txtSaticiRozet).visibility =
                    if (GuvenilirSatici.mi(ozet.ortalama, ozet.sayi)) View.VISIBLE else View.GONE
                yorumlariGoster(ozet.liste)
            } catch (e: Exception) {
                findViewById<TextView>(R.id.txtSaticiPuan).text = "Değerlendirmeler yüklenemedi"
            }

            try {
                val ilanlar = db.collection(IlanDeposu.ILANLAR)
                    .whereEqualTo("kullaniciId", saticiId)
                    .get().await()
                    .documents.map { Urun.belgedenOlustur(it) }
                    .filter { it.aktifMi() }
                    .sortedByDescending { it.yayinZamani }
                ilanAdapter.listeyiGuncelle(ArrayList(ilanlar))
                findViewById<TextView>(R.id.txtIlanYok).visibility =
                    if (ilanlar.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                findViewById<TextView>(R.id.txtIlanYok).apply {
                    text = "İlanlar yüklenemedi"
                    visibility = View.VISIBLE
                }
            }
            progress.visibility = View.GONE
        }
    }

    private fun yorumlariGoster(liste: List<DegerlendirmeDeposu.Degerlendirme>) {
        val kutu = findViewById<LinearLayout>(R.id.layoutYorumlar)
        kutu.removeAllViews()
        val tarihBicimi = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val yorumlu = liste.filter { it.yorum.isNotBlank() }
        findViewById<TextView>(R.id.txtYorumYok).visibility = if (yorumlu.isEmpty()) View.VISIBLE else View.GONE
        yorumlu.take(30).forEach { d ->
            val satir = LayoutInflater.from(this).inflate(R.layout.item_yorum, kutu, false)
            satir.findViewById<TextView>(R.id.txtYorumYazar).text = d.puanlayanAdi
            satir.findViewById<TextView>(R.id.txtYorumPuan).text = "★".repeat(d.puan) + "☆".repeat(5 - d.puan)
            satir.findViewById<TextView>(R.id.txtYorumMetin).text = d.yorum
            satir.findViewById<TextView>(R.id.txtYorumTarih).text = tarihBicimi.format(Date(d.tarih))
            kutu.addView(satir)
        }
    }

    private fun degerlendirmePenceresi() {
        val gorunum = LayoutInflater.from(this).inflate(R.layout.dialog_degerlendir, null)
        val rating = gorunum.findViewById<RatingBar>(R.id.ratingPuan)
        val edtYorum = gorunum.findViewById<EditText>(R.id.edtYorum)
        MaterialAlertDialogBuilder(this)
            .setTitle("Satıcıyı değerlendir")
            .setView(gorunum)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Gönder") { _, _ ->
                val puan = rating.rating.toInt().coerceIn(1, 5)
                val yorum = edtYorum.text.toString().trim()
                degerlendirmeyiKaydet(puan, yorum)
            }
            .show()
    }

    private fun degerlendirmeyiKaydet(puan: Int, yorum: String) {
        lifecycleScope.launch {
            if (yorum.isNotBlank()) {
                yukleniyor.goster("Yorumunuz kontrol ediliyor...")
                val denetim = Moderasyon.yorumKontrolEt(yorum)
                val engel = when (denetim) {
                    is Moderasyon.Sonuc.Uygun -> null
                    is Moderasyon.Sonuc.Uygunsuz -> denetim.sebep
                    is Moderasyon.Sonuc.Hata ->
                        if (Moderasyon.HATADA_YAYINLA) null
                        else "Yorumunuz şu an kontrol edilemedi. Lütfen tekrar deneyin."
                }
                if (engel != null) {
                    yukleniyor.kapat()
                    MaterialAlertDialogBuilder(this@SaticiActivity)
                        .setTitle("Değerlendirme gönderilemedi")
                        .setMessage(engel)
                        .setPositiveButton("Tamam", null)
                        .show()
                    return@launch
                }
            }
            yukleniyor.goster("Gönderiliyor...")
            try {
                DegerlendirmeDeposu.kaydet(saticiId, puan, yorum)
                yukleniyor.kapat()
                Toast.makeText(this@SaticiActivity, "Değerlendirmeniz kaydedildi", Toast.LENGTH_SHORT).show()
                yukle()
            } catch (e: Exception) {
                yukleniyor.kapat()
                Toast.makeText(this@SaticiActivity, "Değerlendirme kaydedilemedi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        if (::yukleniyor.isInitialized) yukleniyor.kapat()
        super.onDestroy()
    }
}
