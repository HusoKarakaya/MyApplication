package com.example.tarimpazari.ui.pazar

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.widget.ViewPager2
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.FotoGosterici
import com.example.tarimpazari.ortak.TarihYardimcisi
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.mesaj.SohbetActivity
import com.example.tarimpazari.ui.profil.SaticiActivity
import com.example.tarimpazari.ui.teklif.DurumRozeti
import com.example.tarimpazari.ui.teklif.TeklifPenceresi
import com.example.tarimpazari.ui.teklif.TekliflerActivity
import com.example.tarimpazari.veri.TeklifDurumu
import com.example.tarimpazari.veri.TeklifKurallari
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.depo.SikayetDeposu
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * İlan detayı (MVVM). Veriyi [UrunDetayViewModel] yükler ve tutar; bu sınıf durumu ekrana
 * çizer ve dokunuşları ViewModel'e iletir.
 */
class UrunDetayActivity : TemelActivity() {

    private val viewModel: UrunDetayViewModel by viewModels()

    private var kendiIlani = false
    private lateinit var fotoAdapter: FotoSayfaAdapter
    private lateinit var pagerFotolar: ViewPager2
    private lateinit var txtFotoSayac: TextView
    private var gosterilenFotolar: List<ByteArray>? = null
    private var gosterilenSaticiFoto: ByteArray? = null
    private var bilgilerCizildi = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_urun_detay)

        val ilanId = intent.getStringExtra("ilanId")
        kendiIlani = intent.getBooleanExtra("kendiIlani", false)
        if (ilanId.isNullOrBlank()) {
            Toast.makeText(this, "İlan bilgisi bulunamadı", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        pagerFotolar = findViewById(R.id.pagerFotolar)
        txtFotoSayac = findViewById(R.id.txtFotoSayac)
        fotoAdapter = FotoSayfaAdapter()
        pagerFotolar.adapter = fotoAdapter
        pagerFotolar.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = sayaciGuncelle()
        })

        findViewById<Button>(R.id.btnFavori).setOnClickListener { viewModel.favoriDegistir() }
        findViewById<Button>(R.id.btnSikayet).setOnClickListener { sikayetPenceresi() }
        findViewById<Button>(R.id.btnSaticiyiAra).setOnClickListener { saticiyiAra() }
        findViewById<Button>(R.id.btnWhatsapp).setOnClickListener { whatsappAc() }
        findViewById<Button>(R.id.btnTeklifGeriCek).setOnClickListener { geriCekmeyiSor() }
        findViewById<Button>(R.id.btnDetayYenile).setOnClickListener { viewModel.ilaniYenile() }

        viewModel.yukle(ilanId, kendiIlani)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.durum.collect { ciz(it) } }
                launch {
                    viewModel.mesajlar.collect {
                        Toast.makeText(this@UrunDetayActivity, it, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun ciz(d: UrunDetayViewModel.Durum) {
        findViewById<LinearProgressIndicator>(R.id.progressDetay).visibility =
            if (d.yukleniyor) View.VISIBLE else View.GONE
        if (d.bulunamadi) {
            Toast.makeText(this, "İlan yüklenemedi veya kaldırılmış", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val urun = d.urun ?: return
        findViewById<View>(R.id.layoutDetayIcerik).visibility = View.VISIBLE
        if (!bilgilerCizildi) {
            bilgileriGoster(urun)
            bilgilerCizildi = true
        }
        if (d.fotolar !== gosterilenFotolar) {
            gosterilenFotolar = d.fotolar
            fotoAdapter.fotolariAyarla(d.fotolar)
            sayaciGuncelle()
        }

        // 30 günlük süre doldu mu?
        val sureDoldu = !urun.aktifMi()
        findViewById<View>(R.id.layoutDetaySure).visibility = if (sureDoldu) View.VISIBLE else View.GONE
        findViewById<View>(R.id.btnDetayYenile).visibility = if (sureDoldu && d.benimIlanim) View.VISIBLE else View.GONE
        findViewById<Button>(R.id.btnFiyatGecmisi).setOnClickListener { FiyatGecmisiActivity.ac(this, urun) }

        // Hal fiyatı karşılaştırması
        val txtHal = findViewById<TextView>(R.id.txtDetayHal)
        txtHal.text = d.halYazisi ?: ""
        txtHal.visibility = if (d.halYazisi == null) View.GONE else View.VISIBLE

        // Satıcı
        if (d.saticiFoto !== gosterilenSaticiFoto) {
            gosterilenSaticiFoto = d.saticiFoto
            FotoGosterici.profilGoster(findViewById(R.id.imgDetaySatici), d.saticiFoto)
        }
        val txtSatici = findViewById<TextView>(R.id.txtDetaySatici)
        txtSatici.text = d.saticiYazisi + (d.puanYazisi?.let { "\nPuan: $it" } ?: "") +
            // Kendi ilanında iletişim düğmeleri gizlenir; neden görünmediği anlaşılsın
            (if (d.benimIlanim) "\n\nBu senin ilanın. Ara, WhatsApp ve Mesaj düğmeleri başka kullanıcıların ilanlarında görünür." else "")
        findViewById<TextView>(R.id.txtDetayRozet).visibility =
            if (d.guvenilirSatici) View.VISIBLE else View.GONE
        val btnProfil = findViewById<Button>(R.id.btnSaticiProfili)
        btnProfil.visibility = if (d.satici != null) View.VISIBLE else View.GONE
        btnProfil.setOnClickListener {
            startActivity(Intent(this, SaticiActivity::class.java).putExtra("saticiId", urun.kullaniciId))
        }

        // Kendi ilanında arama/mesaj/favori/şikâyet gösterilmez
        val baskasinin = !d.benimIlanim
        findViewById<View>(R.id.btnSaticiyiAra).visibility = if (baskasinin) View.VISIBLE else View.GONE
        findViewById<View>(R.id.btnWhatsapp).visibility = if (baskasinin) View.VISIBLE else View.GONE
        findViewById<View>(R.id.btnSikayet).visibility = if (baskasinin) View.VISIBLE else View.GONE
        val btnFavori = findViewById<Button>(R.id.btnFavori)
        btnFavori.visibility = if (baskasinin) View.VISIBLE else View.GONE
        btnFavori.text = if (d.favoride) "Favorilerde ✓" else "Favorilere Ekle"
        btnFavori.isEnabled = !d.favoriMesgul

        val btnMesaj = findViewById<Button>(R.id.btnDetayMesaj)
        val benimId = FirebaseAuth.getInstance().currentUser?.uid
        val mesajlasabilir = baskasinin && benimId != null && urun.kullaniciId.isNotBlank()
        btnMesaj.visibility = if (mesajlasabilir) View.VISIBLE else View.GONE
        btnMesaj.setOnClickListener {
            if (benimId != null) SohbetActivity.ilanIcinAc(this, urun, d.satici?.adSoyad ?: "Satıcı", benimId)
        }

        teklifBolumunuCiz(d, urun)
    }

    private fun bilgileriGoster(urun: Urun) {
        ustCubuk?.title = urun.urunAdi
        findViewById<TextView>(R.id.txtDetayUrunAdi).text = urun.urunAdi
        findViewById<TextView>(R.id.txtDetayUrunCinsi).text = "Cinsi: ${urun.urunCinsi}"
        findViewById<TextView>(R.id.txtDetayKategori).text = "Kategori: ${urun.kategori}"
        findViewById<TextView>(R.id.txtDetayMiktar).text = "Stok: ${urun.miktar} ${urun.birim}"
        findViewById<TextView>(R.id.txtDetaySehir).text = urun.sehir
        findViewById<TextView>(R.id.txtDetayFiyat).text = "${urun.fiyat} TL / ${urun.birim}"
        findViewById<TextView>(R.id.txtDetayAciklama).text = urun.aciklama
        findViewById<TextView>(R.id.txtDetayIlanTarihi).text =
            if (urun.ilanTarihi != 0L) "İlan tarihi: " + TarihYardimcisi.tarih(urun.ilanTarihi)
            else "İlan tarihi: Belirtilmemiş"
    }

    /** Alıcı: kendi teklifinin durumu ve "Teklif Ver". Satıcı: gelen tekliflere kısayol. */
    private fun teklifBolumunuCiz(d: UrunDetayViewModel.Durum, urun: Urun) {
        val kart = findViewById<View>(R.id.kartDetayTeklif)
        val txt = findViewById<TextView>(R.id.txtDetayTeklif)
        val rozet = findViewById<TextView>(R.id.txtDetayTeklifDurum)
        val btnVer = findViewById<Button>(R.id.btnTeklifVer)
        val btnGeriCek = findViewById<Button>(R.id.btnTeklifGeriCek)

        if (d.benimIlanim) {
            kart.visibility = View.VISIBLE
            rozet.visibility = View.GONE
            btnGeriCek.visibility = View.GONE
            txt.text = "Alıcıların bu ilana verdiği teklifleri Gelen Teklifler ekranında görebilirsin."
            btnVer.text = "Gelen Teklifler"
            btnVer.isEnabled = true
            btnVer.setOnClickListener { TekliflerActivity.gelenleriAc(this) }
            return
        }
        if (!d.teklifYuklendi) {
            kart.visibility = View.GONE
            return
        }
        kart.visibility = View.VISIBLE
        val teklif = d.teklif
        btnVer.isEnabled = !d.teklifMesgul
        btnGeriCek.isEnabled = !d.teklifMesgul
        if (teklif == null) {
            rozet.visibility = View.GONE
            btnGeriCek.visibility = View.GONE
            txt.text = "Fiyatta anlaşmak için satıcıya kendi fiyatını önerebilirsin. İlan fiyatı: ${urun.fiyat} TL / ${urun.birim}"
            btnVer.visibility = View.VISIBLE
            btnVer.text = "Teklif Ver"
        } else {
            rozet.visibility = View.VISIBLE
            DurumRozeti.uygula(rozet, teklif.durum)
            val fiyat = "${TeklifKurallari.sayiYazisi(teklif.fiyat)} TL / ${teklif.birim}"
            txt.text = when (teklif.durum) {
                TeklifDurumu.BEKLIYOR -> "Teklifin: $fiyat. Satıcının yanıtı bekleniyor."
                TeklifDurumu.KABUL -> "Satıcı $fiyat teklifini kabul etti. Satış ve teslimatı mesajlaşarak ayarlayabilirsin."
                TeklifDurumu.RED -> "Satıcı $fiyat teklifini kabul etmedi. İstersen yeni bir fiyat önerebilirsin."
                TeklifDurumu.GERI_CEKILDI -> "$fiyat teklifini geri çektin. İstersen yeni teklif verebilirsin."
            }
            btnGeriCek.visibility = if (teklif.bekliyor) View.VISIBLE else View.GONE
            btnVer.visibility = if (teklif.durum == TeklifDurumu.KABUL) View.GONE else View.VISIBLE
            btnVer.text = if (teklif.bekliyor) "Güncelle" else "Yeni Teklif"
        }
        btnVer.setOnClickListener {
            TeklifPenceresi.goster(this, urun, d.teklif) { fiyat, miktar, aciklama ->
                viewModel.teklifVer(fiyat, miktar, aciklama)
            }
        }
    }

    private fun sayaciGuncelle() {
        val toplam = fotoAdapter.itemCount
        txtFotoSayac.visibility = if (toplam > 1) View.VISIBLE else View.GONE
        txtFotoSayac.text = "${pagerFotolar.currentItem + 1}/$toplam"
    }

    private fun geriCekmeyiSor() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Teklifi geri çek")
            .setMessage("Satıcı bu teklifi artık yanıtlayamaz. İstersen sonra yeni teklif verebilirsin.")
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Geri Çek") { _, _ -> viewModel.teklifiGeriCek() }
            .show()
    }

    private fun sikayetPenceresi() {
        var secilen = 0
        MaterialAlertDialogBuilder(this)
            .setTitle("İlanı neden şikâyet ediyorsun?")
            .setSingleChoiceItems(SikayetDeposu.SEBEPLER.toTypedArray(), 0) { _, konum -> secilen = konum }
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Gönder") { _, _ -> viewModel.sikayetEt(SikayetDeposu.SEBEPLER[secilen]) }
            .show()
    }

    private fun telefon(): String = viewModel.durum.value.satici?.telefon ?: ""

    private fun saticiyiAra() {
        val telefonNumarasi = telefon()
        if (telefonNumarasi.isBlank()) {
            Toast.makeText(this, "Telefon numarası bulunamadı", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$telefonNumarasi")))
    }

    private fun whatsappAc() {
        val telefonNumarasi = telefon()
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
