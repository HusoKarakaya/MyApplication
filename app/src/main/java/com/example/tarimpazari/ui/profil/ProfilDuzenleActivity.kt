package com.example.tarimpazari.ui.profil

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.veri.depo.SaticiProfili
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfilDuzenleActivity : TemelActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profil_duzenle)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val edtAdSoyad = findViewById<EditText>(R.id.edtProfilAdSoyad)
        val edtTelefon = findViewById<EditText>(R.id.edtProfilTelefon)
        val edtAdres = findViewById<EditText>(R.id.edtProfilAdres)
        val btnKaydet = findViewById<Button>(R.id.btnProfilKaydet)

        val kullaniciId = auth.currentUser?.uid

        if (kullaniciId == null) {
            Toast.makeText(this, "Kullanıcı bilgisi bulunamadı", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        db.collection("kullanicilar")
            .document(kullaniciId)
            .get()
            .addOnSuccessListener { document ->
                edtAdSoyad.setText(document.getString("adSoyad") ?: "")
                edtTelefon.setText(document.getString("telefon") ?: "")
                edtAdres.setText(document.getString("adres") ?: "")
            }

        btnKaydet.setOnClickListener {
            val adSoyad = edtAdSoyad.text.toString().trim()
            val telefon = edtTelefon.text.toString().trim()
            val adres = edtAdres.text.toString().trim()

            if (adSoyad.isBlank() || telefon.isBlank() || adres.isBlank()) {
                Toast.makeText(this, "Lütfen tüm alanları doldurun", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val guncelBilgiler = hashMapOf<String, Any>(
                "adSoyad" to adSoyad,
                "telefon" to telefon,
                "adres" to adres
            )

            val batch = db.batch()
            batch.update(db.collection("kullanicilar").document(kullaniciId), guncelBilgiler)
            batch.set(
                db.collection(SaticiProfili.KOLEKSIYON).document(kullaniciId),
                SaticiProfili.veri(adSoyad, telefon)
            )
            batch.commit()
                .addOnSuccessListener {
                    Toast.makeText(this, "Profil güncellendi", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Profil güncellenemedi", Toast.LENGTH_LONG).show()
                }
        }
    }
}