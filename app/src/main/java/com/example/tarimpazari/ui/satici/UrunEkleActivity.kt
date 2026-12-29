package com.example.tarimpazari.ui.satici

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.FotoIsleyici
import com.example.tarimpazari.ortak.SehirSecici
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ortak.YukleniyorDialog
import com.example.tarimpazari.veri.IlanMetni
import com.example.tarimpazari.veri.Sabitler
import com.example.tarimpazari.veri.depo.HalFiyatlari
import com.example.tarimpazari.veri.depo.IlanDeposu
import com.example.tarimpazari.veri.depo.Moderasyon
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class UrunEkleActivity : TemelActivity() {

    private val seciliFotolar = ArrayList<Uri>()
    private lateinit var fotoAdapter: SeciliFotoAdapter
    private lateinit var recyclerSeciliFotolar: RecyclerView
    private lateinit var txtFotoBilgi: TextView
    private lateinit var btnFotoSec: Button
    private lateinit var btnKaydet: Button
    private lateinit var yukleniyor: YukleniyorDialog

    private lateinit var auth: FirebaseAuth

    // Android'in fotoğraf seçicisi: izin istemeden çoklu seçim yapılabiliyor.
    private val fotoSecici = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(FotoIsleyici.EN_FAZLA_FOTO)
    ) { uriler ->
        if (uriler.isEmpty()) return@registerForActivityResult
        val bosYer = FotoIsleyici.EN_FAZLA_FOTO - seciliFotolar.size
        seciliFotolar.addAll(uriler.take(bosYer))
        if (uriler.size > bosYer) {
            Toast.makeText(
                this,
                "En fazla ${FotoIsleyici.EN_FAZLA_FOTO} fotoğraf ekleyebilirsiniz",
                Toast.LENGTH_SHORT
            ).show()
        }
        fotoAdapter.notifyDataSetChanged()
        fotoDurumunuGuncelle()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_urun_ekle)

        auth = FirebaseAuth.getInstance()
        yukleniyor = YukleniyorDialog(this)

        val edtUrunAdi = findViewById<EditText>(R.id.edtUrunAdi)
        val edtUrunCinsi = findViewById<EditText>(R.id.edtUrunCinsi)
        val spinnerKategori = findViewById<Spinner>(R.id.spinnerKategori)
        val edtMiktar = findViewById<EditText>(R.id.edtMiktar)
        val spinnerBirim = findViewById<Spinner>(R.id.spinnerBirim)
        val edtFiyat = findViewById<EditText>(R.id.edtFiyat)
        val autoIlanSehir = findViewById<AutoCompleteTextView>(R.id.autoIlanSehir)
        val edtAciklama = findViewById<EditText>(R.id.edtAciklama)
        btnKaydet = findViewById(R.id.btnKaydet)
        btnFotoSec = findViewById(R.id.btnFotoSec)
        txtFotoBilgi = findViewById(R.id.txtFotoBilgi)
        recyclerSeciliFotolar = findViewById(R.id.recyclerSeciliFotolar)

        val kategoriAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, Sabitler.KATEGORILER)
        kategoriAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerKategori.adapter = kategoriAdapter

        val birimAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, Sabitler.BIRIMLER)
        birimAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerBirim.adapter = birimAdapter

        SehirSecici.alanaBagla(autoIlanSehir, tumuSecenegi = false)

        // Fiyat belirlerken yardımcı olsun: ürün adı yazılınca İzmir Hali'ndeki güncel fiyatı göster
        val txtHalOneri = findViewById<TextView>(R.id.txtHalOneri)
        edtUrunAdi.setOnFocusChangeListener { _, odakta ->
            if (!odakta) halFiyatiOner(edtUrunAdi.text.toString(), edtUrunCinsi.text.toString(), txtHalOneri)
        }
        edtUrunCinsi.setOnFocusChangeListener { _, odakta ->
            if (!odakta) halFiyatiOner(edtUrunAdi.text.toString(), edtUrunCinsi.text.toString(), txtHalOneri)
        }

        // Döndürmede seçilen fotoğraflar kaybolmasın
        savedInstanceState?.let { kayit ->
            val eski = if (Build.VERSION.SDK_INT >= 33) {
                kayit.getParcelableArrayList(KAYIT_FOTOLAR, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                kayit.getParcelableArrayList(KAYIT_FOTOLAR)
            }
            eski?.let { seciliFotolar.addAll(it) }
        }

        fotoAdapter = SeciliFotoAdapter(seciliFotolar) { fotoDurumunuGuncelle() }
        recyclerSeciliFotolar.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        recyclerSeciliFotolar.adapter = fotoAdapter
        fotoDurumunuGuncelle()

        btnFotoSec.setOnClickListener {
            fotoSecici.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        btnKaydet.setOnClickListener {
            val kullaniciId = auth.currentUser?.uid
            val metin = IlanMetni(
                urunAdi = edtUrunAdi.text.toString().trim(),
                urunCinsi = edtUrunCinsi.text.toString().trim(),
                kategori = spinnerKategori.selectedItem.toString(),
                aciklama = edtAciklama.text.toString().trim()
            )
            val miktar = edtMiktar.text.toString().trim()
            val birim = spinnerBirim.selectedItem.toString()
            val fiyat = edtFiyat.text.toString().trim()
            val sehir = autoIlanSehir.text.toString().trim()

            if (kullaniciId == null) {
                Toast.makeText(this, "Oturum bulunamadı, lütfen tekrar giriş yapın", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (metin.urunAdi.isBlank() || metin.urunCinsi.isBlank() || miktar.isBlank() ||
                fiyat.isBlank() || sehir.isBlank() || metin.aciklama.isBlank()
            ) {
                Toast.makeText(this, "Lütfen tüm alanları doldurun", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (sehir !in Sabitler.SEHIRLER) {
                Toast.makeText(this, "Lütfen listeden bir şehir seçin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val ilan = hashMapOf<String, Any>(
                "kullaniciId" to kullaniciId,
                "urunAdi" to metin.urunAdi,
                "urunCinsi" to metin.urunCinsi,
                "kategori" to metin.kategori,
                "miktar" to miktar,
                "birim" to birim,
                "sehir" to sehir,
                "fiyat" to fiyat,
                "aciklama" to metin.aciklama,
                "ilanTarihi" to System.currentTimeMillis(),
                "fotoSayisi" to seciliFotolar.size
            )
            ilaniYayinla(ilan, metin, ArrayList(seciliFotolar))
        }
    }

    private fun ilaniYayinla(ilan: HashMap<String, Any>, metin: IlanMetni, fotolar: List<Uri>) {
        btnKaydet.isEnabled = false
        lifecycleScope.launch {
            try {
                // 1) Fotoğrafları küçült ve sıkıştır
                yukleniyor.goster("Fotoğraflar hazırlanıyor...")
                val hazirFotolar = fotolar.map { FotoIsleyici.hazirla(this@UrunEkleActivity, it) }
                if (fotolar.isNotEmpty()) {
                    ilan["fotoOnizleme"] = FotoIsleyici.onizlemeOlustur(this@UrunEkleActivity, fotolar.first())
                }

                // 2) Yapay zeka denetimi: uygunsuz fotoğraf veya yazı varsa yayınlama
                yukleniyor.goster("Yapay zeka ilanınızı kontrol ediyor...")
                val denetim = Moderasyon.kontrolEt(metin, hazirFotolar.map { it.denetimBitmap })
                when (denetim) {
                    is Moderasyon.Sonuc.Uygun -> Unit
                    is Moderasyon.Sonuc.Uygunsuz -> {
                        yukleniyor.kapat()
                        btnKaydet.isEnabled = true
                        MaterialAlertDialogBuilder(this@UrunEkleActivity)
                            .setTitle("İlan yayınlanamadı")
                            .setMessage(denetim.sebep)
                            .setPositiveButton("Düzenle", null)
                            .show()
                        return@launch
                    }
                    is Moderasyon.Sonuc.Hata -> if (!Moderasyon.HATADA_YAYINLA) {
                        yukleniyor.kapat()
                        btnKaydet.isEnabled = true
                        MaterialAlertDialogBuilder(this@UrunEkleActivity)
                            .setTitle("İlan kontrol edilemedi")
                            .setMessage("İlanınız şu an kontrol edilemediği için yayınlanmadı. İnternet bağlantınızı kontrol edip tekrar deneyin.\n\n(${denetim.mesaj})")
                            .setPositiveButton("Tamam", null)
                            .show()
                        return@launch
                    }
                }

                // 3) Kaydet
                yukleniyor.goster("İlan yayınlanıyor...")
                val ilanId = IlanDeposu.yeniIlanId()
                IlanDeposu.ilanEkle(ilanId, ilan, hazirFotolar.map { it.tamBase64 })

                yukleniyor.kapat()
                Toast.makeText(this@UrunEkleActivity, "İlan başarıyla yayınlandı", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this@UrunEkleActivity, UrunlerimActivity::class.java))
                finish()
            } catch (e: Exception) {
                yukleniyor.kapat()
                btnKaydet.isEnabled = true
                MaterialAlertDialogBuilder(this@UrunEkleActivity)
                    .setTitle("İlan kaydedilemedi")
                    .setMessage(e.localizedMessage ?: "Bilinmeyen bir hata oluştu. Lütfen tekrar deneyin.")
                    .setPositiveButton("Tamam", null)
                    .show()
            }
        }
    }

    private fun halFiyatiOner(urunAdi: String, urunCinsi: String, txt: TextView) {
        if (urunAdi.isBlank()) {
            txt.visibility = View.GONE
            return
        }
        lifecycleScope.launch {
            val bulten = HalFiyatlari.bultenGetir() ?: return@launch
            val eslesen = HalFiyatlari.eslesenler(bulten, urunAdi, urunCinsi).firstOrNull()
            if (eslesen == null) {
                txt.visibility = View.GONE
                return@launch
            }
            txt.text = "İzmir Hali'nde ${HalFiyatlari.tarihYazisi(bulten.tarih)} tarihinde ${eslesen.ad}: " +
                "${eslesen.fiyatYazisi()}. Fiyatını belirlerken yol gösterebilir."
            txt.visibility = View.VISIBLE
        }
    }

    private fun fotoDurumunuGuncelle() {
        val sayi = seciliFotolar.size
        recyclerSeciliFotolar.visibility = if (sayi > 0) View.VISIBLE else View.GONE
        btnFotoSec.isEnabled = sayi < FotoIsleyici.EN_FAZLA_FOTO
        btnFotoSec.text = if (sayi == 0) "Fotoğraf Ekle" else "Fotoğraf Ekle ($sayi/${FotoIsleyici.EN_FAZLA_FOTO})"
        txtFotoBilgi.text = if (sayi == 0) {
            "En fazla ${FotoIsleyici.EN_FAZLA_FOTO} fotoğraf ekleyebilirsiniz. İlk fotoğraf kapak olur."
        } else {
            "$sayi fotoğraf seçildi. İlk fotoğraf kapak olur."
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(KAYIT_FOTOLAR, seciliFotolar)
    }

    override fun onDestroy() {
        yukleniyor.kapat()
        super.onDestroy()
    }

    companion object {
        private const val KAYIT_FOTOLAR = "seciliFotolar"
    }
}
