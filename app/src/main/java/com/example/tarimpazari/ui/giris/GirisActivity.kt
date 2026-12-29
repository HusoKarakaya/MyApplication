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

class GirisActivity : TemelActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_giris)

        auth = FirebaseAuth.getInstance()

        val edtEmail = findViewById<EditText>(R.id.edtGirisEmail)
        val edtSifre = findViewById<EditText>(R.id.edtGirisSifre)
        val btnGirisYap = findViewById<Button>(R.id.btnGirisYap)
        val btnKayitSayfasinaGit = findViewById<Button>(R.id.btnKayitSayfasinaGit)
        val btnSifremiUnuttum = findViewById<Button>(R.id.btnSifremiUnuttum)

        btnGirisYap.setOnClickListener {
            val email = edtEmail.text.toString().trim()
            val sifre = edtSifre.text.toString().trim()

            if (email.isBlank() || sifre.isBlank()) {
                Toast.makeText(this, "Lütfen e-posta ve şifre girin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnGirisYap.isEnabled = false
            btnGirisYap.text = "Giriş yapılıyor..."
            auth.signInWithEmailAndPassword(email, sifre)
                .addOnSuccessListener { sonuc ->
                    Toast.makeText(this, "Giriş başarılı", Toast.LENGTH_SHORT).show()
                    sonuc.user?.uid?.let { SaticiProfili.senkronizeEt(it) }

                    val intent = Intent(this, RolSecimActivity::class.java)
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener {
                    btnGirisYap.isEnabled = true
                    btnGirisYap.text = "Giriş Yap"
                    Toast.makeText(this, "Giriş başarısız: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                }
        }
        btnSifremiUnuttum.setOnClickListener {
            val email = edtEmail.text.toString().trim()

            if (email.isBlank()) {
                Toast.makeText(
                    this,
                    "Şifre sıfırlamak için e-posta adresinizi yazın",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            auth.sendPasswordResetEmail(email)
                .addOnSuccessListener {
                    Toast.makeText(
                        this,
                        "Şifre sıfırlama bağlantısı e-posta adresinize gönderildi",
                        Toast.LENGTH_LONG
                    ).show()
                }
                .addOnFailureListener {
                    Toast.makeText(
                        this,
                        "Şifre sıfırlama başarısız: ${it.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
        btnKayitSayfasinaGit.setOnClickListener {
            val intent = Intent(this, KayitActivity::class.java)
            startActivity(intent)
        }
    }
}