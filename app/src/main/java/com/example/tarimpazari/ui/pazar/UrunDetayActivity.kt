package com.example.tarimpazari.ui.pazar

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.mesaj.SohbetActivity
import com.example.tarimpazari.ui.profil.SaticiActivity
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.depo.DegerlendirmeDeposu
import com.example.tarimpazari.veri.depo.FavoriDeposu
import com.example.tarimpazari.veri.depo.HalFiyatlari
import com.example.tarimpazari.veri.depo.IlanDeposu
import com.example.tarimpazari.veri.depo.SaticiProfili
import com.example.tarimpazari.veri.depo.SikayetDeposu
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class UrunDetayActivity : TemelActivity() {

    private var telefonNumarasi = ""
    private var kendiIlani = false
    private var saticiAdi = "Satıcı"

    private lateinit var fotoAdapter: FotoSayfaAdapter
    private lateinit var pagerFotolar: ViewPager2
    private lateinit var txtFotoSayac: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_urun_detay)

        val ilanId = intent.getStringExtra("ilanId")
        kendiIlani = intent.getBooleanExtra("kendiIlani", false)

        pagerFotolar = findViewById(R.id.pagerFotolar)
        txtFotoSayac = findViewById(R.id.txtFotoSayac)
        fotoAdapter = FotoSayfaAdapter()
        pagerFotolar.adapter = fotoAdapter
        pagerFotolar.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = sayaciGuncelle()
        })

        val btnSaticiyiAra = findViewById<Button>(R.id.btnSaticiyiAra)
        val btnWhatsapp = findViewById<Button>(R.id.btnWhatsapp)
        if (kendiIlani) {
            btnSaticiyiAra.visibility = View.GONE
            btnWhatsapp.visibility = View.GONE
        }
        btnSaticiyiAra.setOnClickListener { saticiyiAra() }

        val btnFavori = findViewById<Button>(R.id.btnFavori)
        val btnSikayet = findViewById<Button>(R.id.btnSikayet)
        if (!kendiIlani && !ilanId.isNullOrBlank()) {
            btnFavori.visibility = View.VISIBLE
            btnSikayet.visibility = View.VISIBLE
            favoriDugmesiniKur(btnFavori, ilanId)
            btnSikayet.setOnClickListener { sikayetPenceresi(ilanId) }
        }
        btnWhatsapp.setOnClickListener { whatsappAc() }

        if (ilanId.isNullOrBlank()) {
            Toast.makeText(this, "İlan bilgisi bulunamadı", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        ilaniYukle(ilanId)
    }

    private fun ilaniYukle(ilanId: String) {
        val progress = findViewById<LinearProgressIndicator>(R.id.progressDetay)
        val icerik = findViewById<LinearLayout>(R.id.layoutDetayIcerik)

        lifecycleScope.launch {
            val urun = try {
                IlanDeposu.ilanGetir(ilanId)
            } catch (e: Exception) {
                null
            }
            progress.visibility = View.GONE
            if (urun == null) {
                Toast.makeText(this@UrunDetayActivity, "İlan yüklenemedi veya kaldırılmış", Toast.LENGTH_LONG).show()
                finish()
                return@launch
            }
            bilgileriGoster(urun)
            mesajDugmesiniKur(urun)
            launch { halFiyatiniGoster(urun) }
            icerik.visibility = View.VISIBLE

            // Önce elde olan küçük fotoğraf, ardından büyük fotoğraflar
            urun.kartFotoBytes?.let { fotolariGoster(listOf(it)) }
            if (urun.fotoSayisi > 0) {
                try {
                    val buyukFotolar = IlanDeposu.fotolariGetir(ilanId)
                    if (buyukFotolar.isNotEmpty()) fotolariGoster(buyukFotolar)
                } catch (e: Exception) {
                    // Büyük fotoğraflar gelmezse önizleme ekranda kalır
                }
            }
            saticiyiYukle(urun.kullaniciId)
        }
    }

    private fun bilgileriGoster(urun: Urun) {
        findViewById<TextView>(R.id.txtDetayUrunAdi).text = urun.urunAdi
        findViewById<TextView>(R.id.txtDetayUrunCinsi).text = "Cinsi: ${urun.urunCinsi}"
        findViewById<TextView>(R.id.txtDetayKategori).text = "Kategori: ${urun.kategori}"
        findViewById<TextView>(R.id.txtDetayMiktar).text = "Miktar: ${urun.miktar} ${urun.birim}"
        findViewById<TextView>(R.id.txtDetaySehir).text = "Şehir: ${urun.sehir}"
        findViewById<TextView>(R.id.txtDetayFiyat).text = "Fiyat: ${urun.fiyat} TL / ${urun.birim}"
        findViewById<TextView>(R.id.txtDetayAciklama).text = urun.aciklama
        findViewById<TextView>(R.id.txtDetayIlanTarihi).text = if (urun.ilanTarihi != 0L) {
            "İlan Tarihi: " + SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(urun.ilanTarihi))
        } else {
            "İlan Tarihi: Belirtilmemiş"
        }
    }

    private fun fotolariGoster(fotolar: List<ByteArray>) {
        fotoAdapter.fotolariAyarla(fotolar)
        sayaciGuncelle()
    }

    private fun sayaciGuncelle() {
        val toplam = fotoAdapter.itemCount
        txtFotoSayac.visibility = if (toplam > 1) View.VISIBLE else View.GONE
        txtFotoSayac.text = "${pagerFotolar.currentItem + 1}/$toplam"
    }

    private suspend fun saticiyiYukle(kullaniciId: String) {
        val txtSatici = findViewById<TextView>(R.id.txtDetaySatici)
        if (kullaniciId.isBlank()) {
            txtSatici.text = "Satıcı bilgisi bulunamadı"
            return
        }
        // Satıcının sadece herkese açık bilgileri okunur (ad soyad + telefon).
        // Adres ve e-posta "kullanicilar" belgesinde kalır; güvenlik kuralları onları korur.
        try {
            val belge = FirebaseFirestore.getInstance()
                .collection(SaticiProfili.KOLEKSIYON)
                .document(kullaniciId)
                .get().await()
            if (!belge.exists()) {
                txtSatici.text = "Satıcının iletişim bilgisi henüz yok"
                return
            }
            val adSoyad = belge.getString("adSoyad") ?: "Belirtilmemiş"
            if (adSoyad != "Belirtilmemiş") saticiAdi = adSoyad
            telefonNumarasi = belge.getString("telefon") ?: ""
            txtSatici.text = "Satıcı: $adSoyad\nTelefon: ${telefonNumarasi.ifBlank { "Belirtilmemiş" }}"

            // Satıcının ortalama puanı ve profil sayfası
            val btnProfil = findViewById<Button>(R.id.btnSaticiProfili)
            btnProfil.visibility = View.VISIBLE
            btnProfil.setOnClickListener {
                startActivity(Intent(this, SaticiActivity::class.java).putExtra("saticiId", kullaniciId))
            }
            try {
                val ozet = DegerlendirmeDeposu.ozetGetir(kullaniciId)
                txtSatici.append("\nPuan: " + DegerlendirmeDeposu.yaziyaCevir(ozet))
            } catch (e: Exception) {
                // Puan gelmezse sadece iletişim bilgisi kalır
            }
        } catch (e: Exception) {
            txtSatici.text = "Satıcı bilgileri yüklenemedi"
        }
    }

    /** İzmir Hali'ndeki fiyatla karşılaştırma (ücretsiz açık veri). Bulunamazsa hiçbir şey gösterilmez. */
    private suspend fun halFiyatiniGoster(urun: Urun) {
        val bulten = HalFiyatlari.bultenGetir() ?: return
        val eslesen = HalFiyatlari.eslesenler(bulten, urun.urunAdi, urun.urunCinsi).firstOrNull() ?: return
        val karsilastirma = HalFiyatlari.karsilastir(eslesen, urun.fiyat, urun.birim)
        val txt = findViewById<TextView>(R.id.txtDetayHal)
        txt.text = buildString {
            append("İzmir Hali (${HalFiyatlari.tarihYazisi(bulten.tarih)}): ${eslesen.ad}\n")
            append(eslesen.fiyatYazisi())
            if (karsilastirma != null) append("\n").append(karsilastirma)
        }
        txt.visibility = View.VISIBLE
    }

    private fun mesajDugmesiniKur(urun: Urun) {
        val benimId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        // Kendi ilanına mesaj atılmaz (Ürünlerim'den açılan ya da satıcısı ben olan ilan)
        if (kendiIlani || urun.kullaniciId == benimId || urun.kullaniciId.isBlank()) return
        val btnMesaj = findViewById<Button>(R.id.btnDetayMesaj)
        btnMesaj.visibility = View.VISIBLE
        btnMesaj.setOnClickListener {
            SohbetActivity.ilanIcinAc(this, urun, saticiAdi, benimId)
        }
    }

    private fun favoriDugmesiniKur(btnFavori: Button, ilanId: String) {
        var favoride = false
        fun yaziyiGuncelle() {
            btnFavori.text = if (favoride) "Favorilerde ✓" else "Favorilere Ekle"
        }
        lifecycleScope.launch {
            favoride = try { FavoriDeposu.favorideMi(ilanId) } catch (e: Exception) { false }
            yaziyiGuncelle()
        }
        btnFavori.setOnClickListener {
            btnFavori.isEnabled = false
            lifecycleScope.launch {
                try {
                    if (favoride) FavoriDeposu.cikar(ilanId) else FavoriDeposu.ekle(ilanId)
                    favoride = !favoride
                    yaziyiGuncelle()
                } catch (e: Exception) {
                    Toast.makeText(this@UrunDetayActivity, "Favoriler güncellenemedi", Toast.LENGTH_SHORT).show()
                }
                btnFavori.isEnabled = true
            }
        }
    }

    private fun sikayetPenceresi(ilanId: String) {
        var secilen = 0
        MaterialAlertDialogBuilder(this)
            .setTitle("İlanı neden şikâyet ediyorsun?")
            .setSingleChoiceItems(SikayetDeposu.SEBEPLER.toTypedArray(), 0) { _, konum -> secilen = konum }
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Gönder") { _, _ ->
                lifecycleScope.launch {
                    try {
                        SikayetDeposu.sikayetEt(ilanId, SikayetDeposu.SEBEPLER[secilen])
                        Toast.makeText(this@UrunDetayActivity, "Şikâyetin alındı, teşekkürler", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(this@UrunDetayActivity, "Şikâyet gönderilemedi", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun saticiyiAra() {
        if (telefonNumarasi.isBlank()) {
            Toast.makeText(this, "Telefon numarası bulunamadı", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$telefonNumarasi")))
    }

    private fun whatsappAc() {
        if (telefonNumarasi.isBlank()) {
            Toast.makeText(this, "Telefon numarası bulunamadı", Toast.LENGTH_SHORT).show()
            return
        }
        var temizTelefon = telefonNumarasi.filter { it.isDigit() }
        if (temizTelefon.startsWith("0")) temizTelefon = temizTelefon.substring(1)
        if (!temizTelefon.startsWith("90")) temizTelefon = "90$temizTelefon"

        val mesaj = Uri.encode("Merhaba, Tarım Pazarı uygulamasındaki ilanınız için yazıyorum.")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$temizTelefon?text=$mesaj"))
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "WhatsApp açılamadı", Toast.LENGTH_SHORT).show()
        }
    }
}
