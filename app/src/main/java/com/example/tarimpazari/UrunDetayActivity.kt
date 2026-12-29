package com.example.tarimpazari

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import android.content.Intent
import android.net.Uri
import android.widget.Button
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.ImageView
import android.view.View
class UrunDetayActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_urun_detay)

        val txtUrunAdi = findViewById<TextView>(R.id.txtDetayUrunAdi)
        val txtUrunCinsi = findViewById<TextView>(R.id.txtDetayUrunCinsi)
        val txtKategori = findViewById<TextView>(R.id.txtDetayKategori)
        val txtMiktar = findViewById<TextView>(R.id.txtDetayMiktar)
        val txtSehir = findViewById<TextView>(R.id.txtDetaySehir)
        val txtFiyat = findViewById<TextView>(R.id.txtDetayFiyat)
        val txtAciklama = findViewById<TextView>(R.id.txtDetayAciklama)
        val txtSatici = findViewById<TextView>(R.id.txtDetaySatici)
        val btnSaticiyiAra = findViewById<Button>(R.id.btnSaticiyiAra)
        val btnWhatsapp = findViewById<Button>(R.id.btnWhatsapp)
        val txtIlanTarihi = findViewById<TextView>(R.id.txtDetayIlanTarihi)
        var telefonNumarasi = ""
        val urunAdi = intent.getStringExtra("urunAdi")
        val urunCinsi = intent.getStringExtra("urunCinsi")
        val kategori = intent.getStringExtra("kategori")
        val miktar = intent.getStringExtra("miktar")
        val birim = intent.getStringExtra("birim")
        val sehir = intent.getStringExtra("sehir")
        val fiyat = intent.getStringExtra("fiyat")
        val aciklama = intent.getStringExtra("aciklama")
        val kullaniciId = intent.getStringExtra("kullaniciId")
        val ilanTarihi = intent.getLongExtra("ilanTarihi", 0L)
        val imgDetayUrunFoto = findViewById<ImageView>(R.id.imgDetayUrunFoto)
        val kendiIlani = intent.getBooleanExtra("kendiIlani", false)
        txtUrunAdi.text = urunAdi
        txtUrunCinsi.text = "Cinsi: $urunCinsi"
        txtKategori.text = "Kategori: $kategori"
        txtMiktar.text = "Miktar: $miktar $birim"
        txtSehir.text = "Şehir: $sehir"
        txtFiyat.text = "Fiyat: $fiyat TL"
        txtAciklama.text = aciklama

        if (kullaniciId.isNullOrBlank()) {
            txtSatici.text = "Satıcı bilgisi bulunamadı"
        } else {
            // Satıcının sadece herkese açık bilgileri okunur (ad soyad + telefon).
            // Adres ve e-posta "kullanicilar" belgesinde kalır; güvenlik kuralları onları korur.
            FirebaseFirestore.getInstance()
                .collection(SaticiProfili.KOLEKSIYON)
                .document(kullaniciId)
                .get()
                .addOnSuccessListener { document ->

                    if (!document.exists()) {
                        txtSatici.text = "Satıcının iletişim bilgisi henüz yok"
                        return@addOnSuccessListener
                    }

                    val adSoyad = document.getString("adSoyad") ?: "Belirtilmemiş"
                    val telefon = document.getString("telefon") ?: "Belirtilmemiş"
                    telefonNumarasi = telefon

                    txtSatici.text = "Satıcı: $adSoyad\nTelefon: $telefon"
                }
                .addOnFailureListener {
                    txtSatici.text = "Satıcı bilgileri yüklenemedi"
                }
        }
        btnSaticiyiAra.setOnClickListener {
            if (telefonNumarasi.isNotBlank() && telefonNumarasi != "Belirtilmemiş") {
                val intent = Intent(Intent.ACTION_DIAL)
                intent.data = Uri.parse("tel:$telefonNumarasi")
                startActivity(intent)
            }
        }
        val fotoBase64 = intent.getStringExtra("fotoBase64") ?: ""
        btnWhatsapp.setOnClickListener {
            if (telefonNumarasi.isNotBlank() && telefonNumarasi != "Belirtilmemiş") {

                var temizTelefon = telefonNumarasi
                    .replace(" ", "")
                    .replace("+", "")
                    .replace("-", "")
                    .replace("(", "")
                    .replace(")", "")

                if (temizTelefon.startsWith("0")) {
                    temizTelefon = temizTelefon.substring(1)
                }

                if (!temizTelefon.startsWith("90")) {
                    temizTelefon = "90$temizTelefon"
                }

                val mesaj = "Merhaba, Tarım Pazarı uygulamasındaki ilanınız için yazıyorum."
                val encodedMesaj = Uri.encode(mesaj)

                val intent = Intent(Intent.ACTION_VIEW)
                intent.data = Uri.parse("https://wa.me/$temizTelefon?text=$encodedMesaj")
                startActivity(intent)
            } else {
                Toast.makeText(this, "Telefon numarası bulunamadı", Toast.LENGTH_SHORT).show()
            }
        }
        if (kendiIlani) {
            btnSaticiyiAra.visibility = View.GONE
            btnWhatsapp.visibility = View.GONE
        }
        if (ilanTarihi != 0L) {
            val tarihFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val tarihYazisi = tarihFormat.format(Date(ilanTarihi))
            txtIlanTarihi.text = "İlan Tarihi: $tarihYazisi"
        } else {
            txtIlanTarihi.text = "İlan Tarihi: Belirtilmemiş"
        }
        if (fotoBase64.isNotBlank()) {
            val imageBytes = Base64.decode(fotoBase64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            imgDetayUrunFoto.setImageBitmap(bitmap)
        }
    }
}