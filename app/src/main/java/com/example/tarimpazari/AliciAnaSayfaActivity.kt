package com.example.tarimpazari

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class AliciAnaSayfaActivity : AppCompatActivity() {

    lateinit var adapter: UrunAdapter
    lateinit var txtBosListe: TextView
    lateinit var edtArama: EditText
    lateinit var spinnerAliciKategori: Spinner
    lateinit var autoSehir: AutoCompleteTextView

    private lateinit var db: FirebaseFirestore
    private val tumIlanlar = ArrayList<Urun>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alici_ana_sayfa)

        db = FirebaseFirestore.getInstance()

        edtArama = findViewById(R.id.edtArama)
        txtBosListe = findViewById(R.id.txtBosListe)
        spinnerAliciKategori = findViewById(R.id.spinnerAliciKategori)
        autoSehir = findViewById(R.id.autoSehir)

        val btnFiltrele = findViewById<Button>(R.id.btnFiltrele)
        val btnFiltreTemizle = findViewById<Button>(R.id.btnFiltreTemizle)
        val layoutFiltreler = findViewById<LinearLayout>(R.id.layoutFiltreler)
        val recyclerUrunler = findViewById<RecyclerView>(R.id.recyclerUrunler)

        recyclerUrunler.layoutManager = LinearLayoutManager(this)
        adapter = UrunAdapter(ArrayList())
        recyclerUrunler.adapter = adapter

        val kategoriler = arrayOf("Tümü", "Sebze", "Meyve", "Tahıl", "Bakliyat", "Diğer")
        val kategoriAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, kategoriler)
        kategoriAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerAliciKategori.adapter = kategoriAdapter

        spinnerAliciKategori.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                aramaYap(edtArama.text.toString())
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val sehirler = arrayOf(
            "Tümü",
            "Adana", "Adıyaman", "Afyonkarahisar", "Ağrı", "Amasya",
            "Ankara", "Antalya", "Artvin", "Aydın", "Balıkesir",
            "Bilecik", "Bingöl", "Bitlis", "Bolu", "Burdur",
            "Bursa", "Çanakkale", "Çankırı", "Çorum", "Denizli",
            "Diyarbakır", "Edirne", "Elazığ", "Erzincan", "Erzurum",
            "Eskişehir", "Gaziantep", "Giresun", "Gümüşhane", "Hakkari",
            "Hatay", "Isparta", "Mersin", "İstanbul", "İzmir",
            "Kars", "Kastamonu", "Kayseri", "Kırklareli", "Kırşehir",
            "Kocaeli", "Konya", "Kütahya", "Malatya", "Manisa",
            "Kahramanmaraş", "Mardin", "Muğla", "Muş", "Nevşehir",
            "Niğde", "Ordu", "Rize", "Sakarya", "Samsun",
            "Siirt", "Sinop", "Sivas", "Tekirdağ", "Tokat",
            "Trabzon", "Tunceli", "Şanlıurfa", "Uşak", "Van",
            "Yozgat", "Zonguldak", "Aksaray", "Bayburt", "Karaman",
            "Kırıkkale", "Batman", "Şırnak", "Bartın", "Ardahan",
            "Iğdır", "Yalova", "Karabük", "Kilis", "Osmaniye", "Düzce"
        )

        val sehirAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, sehirler)
        autoSehir.setAdapter(sehirAdapter)
        autoSehir.threshold = 0

        autoSehir.setOnClickListener {
            autoSehir.showDropDown()
        }

        autoSehir.setOnItemClickListener { _, _, _, _ ->
            aramaYap(edtArama.text.toString())
        }

        autoSehir.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                aramaYap(edtArama.text.toString())
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        edtArama.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                aramaYap(s.toString())
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        btnFiltrele.setOnClickListener {
            if (layoutFiltreler.visibility == View.GONE) {
                layoutFiltreler.visibility = View.VISIBLE
                btnFiltreTemizle.visibility = View.VISIBLE
                btnFiltrele.text = "Filtreleri Gizle"
            } else {
                layoutFiltreler.visibility = View.GONE
                btnFiltreTemizle.visibility = View.GONE
                btnFiltrele.text = "Filtrele"
            }
        }

        btnFiltreTemizle.setOnClickListener {
            edtArama.setText("")
            spinnerAliciKategori.setSelection(0)
            autoSehir.setText("")
            aramaYap("")
        }

        ilanlariFirebaseDenCek()
    }

    override fun onResume() {
        super.onResume()
        if (::db.isInitialized) {
            ilanlariFirebaseDenCek()
        }
    }

    fun ilanlariFirebaseDenCek() {
        db.collection("ilanlar")
            .orderBy("ilanTarihi", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { sonuc ->

                tumIlanlar.clear()

                for (document in sonuc) {
                    val urun = Urun(
                        document.id,
                        document.getString("kullaniciId") ?: "",
                        document.getString("urunAdi") ?: "",
                        document.getString("urunCinsi") ?: "",
                        document.getString("kategori") ?: "",
                        document.getString("miktar") ?: "",
                        document.getString("birim") ?: "",
                        document.getString("sehir") ?: "",
                        document.getString("fiyat") ?: "",
                        document.getString("aciklama") ?: "",
                        document.getLong("ilanTarihi") ?: 0L,
                        document.getString("fotoBase64") ?: ""
                    )

                    tumIlanlar.add(urun)
                }

                aramaYap(edtArama.text.toString())
            }
            .addOnFailureListener {
                txtBosListe.text = "İlanlar yüklenemedi"
                txtBosListe.visibility = View.VISIBLE
            }
    }

    fun aramaYap(kelime: String) {

        val arananKelime = turkceKarakterleriDuzelt(kelime)
        val seciliKategori = spinnerAliciKategori.selectedItem.toString()
        val seciliSehir = autoSehir.text.toString().trim()

        val filtrelenmisListe = ArrayList<Urun>()

        for (urun in tumIlanlar) {

            val aramaUygun =
                turkceKarakterleriDuzelt(urun.urunAdi).contains(arananKelime) ||
                        turkceKarakterleriDuzelt(urun.urunCinsi).contains(arananKelime) ||
                        turkceKarakterleriDuzelt(urun.sehir).contains(arananKelime)

            val kategoriUygun =
                seciliKategori == "Tümü" || urun.kategori == seciliKategori

            val sehirUygun =
                seciliSehir.isBlank() ||
                        seciliSehir == "Tümü" ||
                        turkceKarakterleriDuzelt(urun.sehir)
                            .contains(turkceKarakterleriDuzelt(seciliSehir))

            if (aramaUygun && kategoriUygun && sehirUygun) {
                filtrelenmisListe.add(urun)
            }
        }

        adapter.listeyiGuncelle(filtrelenmisListe)
        bosListeKontrol(filtrelenmisListe)
    }

    fun bosListeKontrol(liste: ArrayList<Urun>) {
        if (liste.isEmpty()) {
            txtBosListe.text = "İlan bulunamadı"
            txtBosListe.visibility = View.VISIBLE
        } else {
            txtBosListe.visibility = View.GONE
        }
    }

    fun turkceKarakterleriDuzelt(metin: String): String {
        return metin
            .lowercase()
            .replace("ğ", "g")
            .replace("ü", "u")
            .replace("ş", "s")
            .replace("ı", "i")
            .replace("ö", "o")
            .replace("ç", "c")
    }
}