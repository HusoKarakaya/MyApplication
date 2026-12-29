package com.example.tarimpazari

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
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
        FIYAT_AZALAN("Fiyat (yüksekten düşüğe)")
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
                    siralama = Siralama.values()[konum]
                    btnSiralama.text = if (siralama == Siralama.EN_YENI) "En yeni" else
                        if (siralama == Siralama.FIYAT_ARTAN) "Ucuzdan pahalıya" else "Pahalıdan ucuza"
                    aramaYap()
                    dialog.dismiss()
                }
                .show()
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
        }

        adapter.listeyiGuncelle(ArrayList(sirali))
        txtSonucSayisi.text = if (tumIlanlar.isEmpty()) "" else "${sirali.size} ilan"

        when {
            sirali.isNotEmpty() -> listeDurumu.gizle()
            tumIlanlar.isEmpty() -> listeDurumu.bos("Henüz ilan yok", "Çiftçiler ilan verdikçe burada görünecek.")
            else -> listeDurumu.bos("Aramanıza uygun ilan bulunamadı", "Filtreleri değiştirmeyi deneyin.")
        }
    }

    companion object {
        private const val TUMU = SehirSecici.TUMU
    }
}
