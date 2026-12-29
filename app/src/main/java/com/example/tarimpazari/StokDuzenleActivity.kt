package com.example.tarimpazari

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

class StokDuzenleActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private var ilanId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stok_duzenle)

        db = FirebaseFirestore.getInstance()
        ilanId = intent.getStringExtra("ilanId") ?: ""

        val txtStokUrunAdi = findViewById<TextView>(R.id.txtStokUrunAdi)
        val txtStokUrunCinsi = findViewById<TextView>(R.id.txtStokUrunCinsi)

        val edtYeniMiktar = findViewById<EditText>(R.id.edtYeniMiktar)
        val spinnerYeniBirim = findViewById<Spinner>(R.id.spinnerYeniBirim)
        val edtYeniFiyat = findViewById<EditText>(R.id.edtYeniFiyat)
        val edtYeniAciklama = findViewById<EditText>(R.id.edtYeniAciklama)

        val btnStokKaydet = findViewById<Button>(R.id.btnStokKaydet)

        val birimler = arrayOf("Kg", "Ton", "Çuval", "Kasa")

        val birimAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            birimler
        )

        birimAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerYeniBirim.adapter = birimAdapter

        if (ilanId.isBlank()) {
            Toast.makeText(this, "İlan bilgisi bulunamadı", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        db.collection("ilanlar")
            .document(ilanId)
            .get()
            .addOnSuccessListener { document ->

                if (!document.exists()) {
                    Toast.makeText(this, "İlan bulunamadı", Toast.LENGTH_SHORT).show()
                    finish()
                    return@addOnSuccessListener
                }

                val urunAdi = document.getString("urunAdi") ?: ""
                val urunCinsi = document.getString("urunCinsi") ?: ""
                val miktar = document.getString("miktar") ?: ""
                val birim = document.getString("birim") ?: ""
                val fiyat = document.getString("fiyat") ?: ""
                val aciklama = document.getString("aciklama") ?: ""

                txtStokUrunAdi.text = urunAdi
                txtStokUrunCinsi.text = "Cinsi: $urunCinsi"

                edtYeniMiktar.setText(miktar)
                edtYeniFiyat.setText(fiyat)
                edtYeniAciklama.setText(aciklama)

                val seciliBirimIndex = birimler.indexOf(birim)
                if (seciliBirimIndex != -1) {
                    spinnerYeniBirim.setSelection(seciliBirimIndex)
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "İlan yüklenemedi", Toast.LENGTH_SHORT).show()
                finish()
            }

        btnStokKaydet.setOnClickListener {

            val yeniMiktar = edtYeniMiktar.text.toString().trim()
            val yeniBirim = spinnerYeniBirim.selectedItem.toString()
            val yeniFiyat = edtYeniFiyat.text.toString().trim()
            val yeniAciklama = edtYeniAciklama.text.toString().trim()

            if (
                yeniMiktar.isBlank() ||
                yeniFiyat.isBlank() ||
                yeniAciklama.isBlank()
            ) {
                Toast.makeText(this, "Lütfen tüm alanları doldurun", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val guncelBilgiler = hashMapOf<String, Any>(
                "miktar" to yeniMiktar,
                "birim" to yeniBirim,
                "fiyat" to yeniFiyat,
                "aciklama" to yeniAciklama,
                "guncellemeTarihi" to System.currentTimeMillis()
            )

            db.collection("ilanlar")
                .document(ilanId)
                .update(guncelBilgiler)
                .addOnSuccessListener {
                    Toast.makeText(this, "İlan başarıyla güncellendi", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "İlan güncellenemedi", Toast.LENGTH_LONG).show()
                }
        }
    }
}