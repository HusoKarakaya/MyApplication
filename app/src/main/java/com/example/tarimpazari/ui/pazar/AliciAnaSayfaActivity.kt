package com.example.tarimpazari.ui.pazar

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.FiyatYardimcisi
import com.example.tarimpazari.ortak.KonumYardimcisi
import com.example.tarimpazari.ortak.ListeDurumu
import com.example.tarimpazari.ortak.MetinYardimcisi
import com.example.tarimpazari.ortak.SehirKoordinatlari
import com.example.tarimpazari.ortak.SehirSecici
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.veri.Sabitler
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.depo.IlanDeposu
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class AliciAnaSayfaActivity : TemelActivity() {

    private lateinit var adapter: UrunAdapter
    private lateinit var edtArama: EditText
    private lateinit var swipeYenile: SwipeRefreshLayout
    private lateinit var txtSonucSayisi: TextView
    private lateinit var btnSehirSec: Button
    private lateinit var btnSiralama: Button
    private lateinit var listeDurumu: ListeDurumu

    private lateinit var db: FirebaseFirestore
    private val tumIlanlar = ArrayList<Urun>()

    private var seciliKategori = TUMU
    private var seciliSehir = TUMU
    private var siralama = Siralama.EN_YENI
    private var ilkYukleme = true

    enum class Siralama(val etiket: String) {
        EN_YENI("En yeni"),
        FIYAT_ARTAN("Fiyat (düşükten yükseğe)"),
        FIYAT_AZALAN("Fiyat (yüksekten düşüğe)"),
        YAKIN("Bana en yakın")
    }

    private var kullaniciKonumu: SehirKoordinatlari.Konum? = null

    private val konumIzni = registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
        if (verildi) yakinaGoreSirala()
        else Toast.makeText(this, "Konum izni olmadan yakınlığa göre sıralanamıyor", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alici_ana_sayfa)

        db = FirebaseFirestore.getInstance()

        edtArama = findViewById(R.id.edtArama)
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
        swipeYenile.setOnRefreshListener { ilanlariFirebaseDenCek() }

        kategoriCipleriniKur()

        findViewById<Button>(R.id.btnFavorilerim).setOnClickListener {
            startActivity(Intent(this, FavorilerimActivity::class.java))
        }

        btnSehirSec.setOnClickListener {
            SehirSecici.goster(this, tumuSecenegi = true) { secilen ->
                seciliSehir = secilen
                btnSehirSec.text = if (secilen == TUMU) "Şehir: Tümü" else secilen
                aramaYap()
            }
        }

        btnSiralama.setOnClickListener {
            val secenekler = Siralama.values().map { it.etiket }.toTypedArray()
            MaterialAlertDialogBuilder(this)
                .setTitle("Sırala")
                .setSingleChoiceItems(secenekler, siralama.ordinal) { dialog, konum ->
                    dialog.dismiss()
                    val secilen = Siralama.values()[konum]
                    if (secilen == Siralama.YAKIN) {
                        if (KonumYardimcisi.izinVarMi(this)) yakinaGoreSirala() else konumIzni.launch(KonumYardimcisi.IZIN)
                        return@setSingleChoiceItems
                    }
                    siralama = secilen
                    btnSiralama.text = when (siralama) {
                        Siralama.FIYAT_ARTAN -> "Ucuzdan pahalıya"
                        Siralama.FIYAT_AZALAN -> "Pahalıdan ucuza"
                        else -> "En yeni"
                    }
                    aramaYap()
                }
                .show()
        }

        findViewById<Button>(R.id.btnHarita).setOnClickListener {
            startActivity(Intent(this, HaritaActivity::class.java))
        }

        // Haritadan bir il seçilerek gelindiyse o ili filtrele
        intent.getStringExtra(EK_SEHIR)?.takeIf { it in Sabitler.SEHIRLER }?.let { sehir ->
            seciliSehir = sehir
            btnSehirSec.text = sehir
        }

        edtArama.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = aramaYap()
        })

        ilanlariFirebaseDenCek()
    }

    override fun onResume() {
        super.onResume()
        // İlk açılışta onCreate zaten yüklüyor; geri dönüldüğünde (ör. ilan silindiyse) yenile
        if (!ilkYukleme) ilanlariFirebaseDenCek()
        ilkYukleme = false
    }

    private fun kategoriCipleriniKur() {
        val grup = findViewById<ChipGroup>(R.id.chipKategoriler)
        (listOf(TUMU) + Sabitler.KATEGORILER).forEach { kategori ->
            val cip = LayoutInflater.from(this).inflate(R.layout.item_kategori_chip, grup, false) as Chip
            cip.id = View.generateViewId()
            cip.text = kategori
            cip.isChecked = kategori == TUMU
            cip.setOnCheckedChangeListener { _, secili ->
                if (secili) {
                    seciliKategori = kategori
                    aramaYap()
                }
            }
            grup.addView(cip)
        }
    }

    private fun ilanlariFirebaseDenCek() {
        swipeYenile.isRefreshing = true
        db.collection(IlanDeposu.ILANLAR)
            .orderBy("ilanTarihi", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { sonuc ->
                swipeYenile.isRefreshing = false
                tumIlanlar.clear()
                for (document in sonuc) {
                    tumIlanlar.add(Urun.belgedenOlustur(document))
                }
                aramaYap()
            }
            .addOnFailureListener {
                swipeYenile.isRefreshing = false
                if (tumIlanlar.isEmpty()) {
                    adapter.listeyiGuncelle(ArrayList())
                    txtSonucSayisi.text = ""
                    listeDurumu.hata("İlanlar yüklenemedi") { ilanlariFirebaseDenCek() }
                }
            }
    }

    private fun aramaYap() {
        val aranan = MetinYardimcisi.aramaIcinDuzenle(edtArama.text?.toString() ?: "")

        val sonuc = tumIlanlar.filter { urun ->
            val aramaUygun = aranan.isBlank() ||
                MetinYardimcisi.aramaIcinDuzenle(urun.urunAdi).contains(aranan) ||
                MetinYardimcisi.aramaIcinDuzenle(urun.urunCinsi).contains(aranan) ||
                MetinYardimcisi.aramaIcinDuzenle(urun.sehir).contains(aranan)
            val kategoriUygun = seciliKategori == TUMU || urun.kategori == seciliKategori
            val sehirUygun = seciliSehir == TUMU ||
                MetinYardimcisi.aramaIcinDuzenle(urun.sehir) == MetinYardimcisi.aramaIcinDuzenle(seciliSehir)
            aramaUygun && kategoriUygun && sehirUygun
        }

        val sirali = when (siralama) {
            Siralama.EN_YENI -> sonuc.sortedByDescending { it.ilanTarihi }
            Siralama.FIYAT_ARTAN -> sonuc.sortedBy { FiyatYardimcisi.sayiyaCevir(it.fiyat) ?: Double.MAX_VALUE }
            Siralama.FIYAT_AZALAN -> sonuc.sortedByDescending { FiyatYardimcisi.sayiyaCevir(it.fiyat) ?: -1.0 }
            Siralama.YAKIN -> {
                val konum = kullaniciKonumu
                if (konum == null) sonuc
                else sonuc.sortedBy { KonumYardimcisi.sehreUzaklikKm(konum, it.sehir) ?: Double.MAX_VALUE }
            }
        }

        adapter.listeyiGuncelle(ArrayList(sirali))
        txtSonucSayisi.text = if (tumIlanlar.isEmpty()) "" else "${sirali.size} ilan"

        when {
            sirali.isNotEmpty() -> listeDurumu.gizle()
            tumIlanlar.isEmpty() -> listeDurumu.bos("Henüz ilan yok", "Çiftçiler ilan verdikçe burada görünecek.")
            else -> listeDurumu.bos("Aramanıza uygun ilan bulunamadı", "Filtreleri değiştirmeyi deneyin.")
        }
    }

    private fun yakinaGoreSirala() {
        swipeYenile.isRefreshing = true
        lifecycleScope.launch {
            val konum = KonumYardimcisi.konumAl(this@AliciAnaSayfaActivity)
            swipeYenile.isRefreshing = false
            if (konum == null) {
                Toast.makeText(this@AliciAnaSayfaActivity, "Konum alınamadı. Konum servisini açıp tekrar dene.", Toast.LENGTH_LONG).show()
                return@launch
            }
            kullaniciKonumu = konum
            siralama = Siralama.YAKIN
            val enYakin = KonumYardimcisi.enYakinSehir(konum)
            btnSiralama.text = if (enYakin != null) "Yakın: $enYakin" else "Bana en yakın"
            aramaYap()
        }
    }

    companion object {
        private const val TUMU = SehirSecici.TUMU
        const val EK_SEHIR = "sehir"
    }
}
