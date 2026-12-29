package com.example.tarimpazari.ui.giris

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.anamenu.RolSecimActivity
import com.example.tarimpazari.veri.depo.SaticiProfili
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class KayitActivity : TemelActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_kayit)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val edtAdSoyad = findViewById<EditText>(R.id.edtKayitAdSoyad)
        val edtTelefon = findViewById<EditText>(R.id.edtKayitTelefon)
        val edtEmail = findViewById<EditText>(R.id.edtKayitEmail)
        val edtSifre = findViewById<EditText>(R.id.edtKayitSifre)
        val btnKayitOl = findViewById<Button>(R.id.btnKayitOl)
        val btnGiriseGit = findViewById<Button>(R.id.btnKayittanGiriseGit)
        val edtAdres = findViewById<EditText>(R.id.edtKayitAdres)

        btnKayitOl.setOnClickListener {
            val adSoyad = edtAdSoyad.text.toString().trim()
            val telefon = edtTelefon.text.toString().trim()
            val email = edtEmail.text.toString().trim()
            val sifre = edtSifre.text.toString().trim()
            val adres = edtAdres.text.toString().trim()

            if (
                adSoyad.isBlank() ||
                telefon.isBlank() ||
                email.isBlank() ||
                sifre.isBlank() ||
                adres.isBlank()
            ) {
                Toast.makeText(this, "Lütfen tüm alanları doldurun", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (sifre.length < 6) {
                Toast.makeText(this, "Şifre en az 6 karakter olmalı", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnKayitOl.isEnabled = false
            btnKayitOl.text = "Hesap oluşturuluyor..."
            val butonuAc = {
                btnKayitOl.isEnabled = true
                btnKayitOl.text = "Kayıt Ol"
            }
            auth.createUserWithEmailAndPassword(email, sifre)
                .addOnSuccessListener {
                    val kullaniciId = auth.currentUser?.uid

                    if (kullaniciId == null) {
                        butonuAc()
                        Toast.makeText(this, "Kullanıcı bilgisi alınamadı", Toast.LENGTH_SHORT).show()
                        return@addOnSuccessListener
                    }

                    val kullaniciBilgileri = hashMapOf(
                        "adSoyad" to adSoyad,
                        "telefon" to telefon,
                        "email" to email,
                        "adres" to adres
                    )

                    // Özel bilgiler (adres, e-posta) ve alıcıların göreceği satıcı profili
                    // (ad soyad + telefon) tek işlemde yazılır.
                    val batch = db.batch()
                    batch.set(db.collection("kullanicilar").document(kullaniciId), kullaniciBilgileri)
                    batch.set(
                        db.collection(SaticiProfili.KOLEKSIYON).document(kullaniciId),
                        SaticiProfili.veri(adSoyad, telefon)
                    )
                    batch.commit()
                        .addOnSuccessListener {
                            Toast.makeText(this, "Kayıt başarılı", Toast.LENGTH_SHORT).show()

                            // createUserWithEmailAndPassword oturumu zaten açar; tekrar giriş istemeye gerek yok.
                            val intent = Intent(this, RolSecimActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        }
                        .addOnFailureListener {
                            butonuAc()
                            Toast.makeText(this, "Kullanıcı bilgileri kaydedilemedi", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener {
                    butonuAc()
                    Toast.makeText(
                        this,
                        "Kayıt başarısız: ${it.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()

                }
        }

        btnGiriseGit.setOnClickListener {
            val intent = Intent(this, GirisActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}