package com.example.tarimpazari.ui.profil

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.giris.GirisActivity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfilActivity : TemelActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var txtAdSoyad: TextView
    private lateinit var txtTelefon: TextView
    private lateinit var txtEmail: TextView
    private lateinit var txtAdres: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profil)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        txtAdSoyad = findViewById(R.id.txtProfilAdSoyad)
        txtTelefon = findViewById(R.id.txtProfilTelefon)
        txtEmail = findViewById(R.id.txtProfilEmail)
        txtAdres = findViewById(R.id.txtProfilAdres)

        val btnProfilDuzenle = findViewById<Button>(R.id.btnProfilDuzenle)
        val btnCikis = findViewById<Button>(R.id.btnProfilCikis)

        btnProfilDuzenle.setOnClickListener {
            val intent = Intent(this, ProfilDuzenleActivity::class.java)
            startActivity(intent)
        }

        btnCikis.setOnClickListener {
            auth.signOut()

            // Geri tuşuyla oturum kapalıyken iç ekranlara dönülmesin diye yığını temizle.
            val intent = Intent(this, GirisActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        profilBilgileriniGetir()
    }

    fun profilBilgileriniGetir() {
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

                val adSoyad = document.getString("adSoyad") ?: "Belirtilmemiş"
                val telefon = document.getString("telefon") ?: "Belirtilmemiş"
                val email = document.getString("email") ?: "Belirtilmemiş"
                val adres = document.getString("adres") ?: "Belirtilmemiş"

                txtAdSoyad.text = "Ad Soyad: $adSoyad"
                txtTelefon.text = "Telefon: $telefon"
                txtEmail.text = "E-posta: $email"
                txtAdres.text = "Adres: $adres"
            }
            .addOnFailureListener {
                Toast.makeText(this, "Profil bilgileri yüklenemedi", Toast.LENGTH_SHORT).show()
            }
    }
}