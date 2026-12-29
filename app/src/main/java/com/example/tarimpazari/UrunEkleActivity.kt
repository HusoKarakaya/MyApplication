package com.example.tarimpazari

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import java.io.ByteArrayOutputStream

class UrunEkleActivity : AppCompatActivity() {
    private var secilenFotoUri: Uri? = null
    private lateinit var imgUrunFoto: ImageView

    private val fotoSecici = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            secilenFotoUri = uri
            imgUrunFoto.setImageURI(uri)
        }
    }

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_urun_ekle)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val edtUrunAdi = findViewById<EditText>(R.id.edtUrunAdi)
        val edtUrunCinsi = findViewById<EditText>(R.id.edtUrunCinsi)
        val spinnerKategori = findViewById<Spinner>(R.id.spinnerKategori)
        val edtMiktar = findViewById<EditText>(R.id.edtMiktar)
        val spinnerBirim = findViewById<Spinner>(R.id.spinnerBirim)
        val edtFiyat = findViewById<EditText>(R.id.edtFiyat)
        val autoIlanSehir = findViewById<AutoCompleteTextView>(R.id.autoIlanSehir)
        val edtAciklama = findViewById<EditText>(R.id.edtAciklama)
        val btnKaydet = findViewById<Button>(R.id.btnKaydet)

        val kategoriler = arrayOf("Sebze", "Meyve", "Tahıl", "Bakliyat", "Diğer")
        val kategoriAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, kategoriler)
        kategoriAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerKategori.adapter = kategoriAdapter

        val birimler = arrayOf("Kg", "Ton", "Çuval", "Kasa")
        val birimAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, birimler)
        birimAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerBirim.adapter = birimAdapter

        val sehirler = arrayOf(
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
        autoIlanSehir.setAdapter(sehirAdapter)
        autoIlanSehir.threshold = 0
        autoIlanSehir.setOnClickListener {
            autoIlanSehir.showDropDown()
        }
        imgUrunFoto = findViewById(R.id.imgUrunFoto)
        val btnFotoSec = findViewById<Button>(R.id.btnFotoSec)

        btnFotoSec.setOnClickListener {
            fotoSecici.launch("image/*")
        }


        btnKaydet.setOnClickListener {

            val kullaniciId = auth.currentUser?.uid

            val urunAdi = edtUrunAdi.text.toString().trim()
            val urunCinsi = edtUrunCinsi.text.toString().trim()
            val kategori = spinnerKategori.selectedItem.toString()
            val miktar = edtMiktar.text.toString().trim()
            val birim = spinnerBirim.selectedItem.toString()
            val fiyat = edtFiyat.text.toString().trim()
            val sehir = autoIlanSehir.text.toString().trim()
            val aciklama = edtAciklama.text.toString().trim()
            var fotoBase64 = ""

            if (secilenFotoUri != null) {
                fotoBase64 = fotoUriBase64Yap(secilenFotoUri!!)
            }

            if (
                kullaniciId == null ||
                urunAdi.isBlank() ||
                urunCinsi.isBlank() ||
                miktar.isBlank() ||
                fiyat.isBlank() ||
                sehir.isBlank() ||
                aciklama.isBlank()
            ) {
                Toast.makeText(this, "Lütfen tüm alanları doldurun", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val ilan = hashMapOf(
                "kullaniciId" to kullaniciId,
                "urunAdi" to urunAdi,
                "urunCinsi" to urunCinsi,
                "kategori" to kategori,
                "miktar" to miktar,
                "birim" to birim,
                "sehir" to sehir,
                "fiyat" to fiyat,
                "aciklama" to aciklama,
                "ilanTarihi" to System.currentTimeMillis(),
                "fotoBase64" to fotoBase64
            )

            db.collection("ilanlar")
                .add(ilan)
                .addOnSuccessListener {
                    Toast.makeText(this, "İlan başarıyla yayınlandı", Toast.LENGTH_SHORT).show()

                    val intent = Intent(this, UrunlerimActivity::class.java)
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "İlan kaydedilemedi: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                }

        }
    }
    fun fotoUriBase64Yap(uri: Uri): String {
        val inputStream = contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream)

        val kucukBitmap = Bitmap.createScaledBitmap(bitmap, 500, 500, true)

        val byteArrayOutputStream = ByteArrayOutputStream()
        kucukBitmap.compress(Bitmap.CompressFormat.JPEG, 45, byteArrayOutputStream)

        val byteArray = byteArrayOutputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.DEFAULT)
    }
}