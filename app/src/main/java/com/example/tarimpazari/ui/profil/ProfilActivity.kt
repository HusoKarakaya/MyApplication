package com.example.tarimpazari.ui.profil

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.HataYardimcisi
import com.example.tarimpazari.ortak.FotoGosterici
import com.example.tarimpazari.ortak.FotoIsleyici
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ortak.YukleniyorDialog
import com.example.tarimpazari.ui.giris.GirisActivity
import com.example.tarimpazari.veri.depo.Moderasyon
import com.example.tarimpazari.veri.depo.ProfilFotoDeposu
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

/** Profilim: kişisel bilgiler ve profil fotoğrafı. */
class ProfilActivity : TemelActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var txtAdSoyad: TextView
    private lateinit var txtTelefon: TextView
    private lateinit var txtEmail: TextView
    private lateinit var txtAdres: TextView
    private lateinit var imgFoto: ImageView
    private lateinit var btnFotoSec: Button
    private lateinit var btnFotoKaldir: Button
    private lateinit var yukleniyor: YukleniyorDialog

    private val fotoSecici = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) fotografiKaydet(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profil)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        yukleniyor = YukleniyorDialog(this)

        txtAdSoyad = findViewById(R.id.txtProfilAdSoyad)
        txtTelefon = findViewById(R.id.txtProfilTelefon)
        txtEmail = findViewById(R.id.txtProfilEmail)
        txtAdres = findViewById(R.id.txtProfilAdres)
        imgFoto = findViewById(R.id.imgProfilFoto)
        btnFotoSec = findViewById(R.id.btnProfilFotoSec)
        btnFotoKaldir = findViewById(R.id.btnProfilFotoKaldir)

        val fotoSec = View.OnClickListener {
            fotoSecici.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        btnFotoSec.setOnClickListener(fotoSec)
        findViewById<View>(R.id.kartProfilFoto).setOnClickListener(fotoSec)
        btnFotoKaldir.setOnClickListener { kaldirmayiSor() }

        findViewById<Button>(R.id.btnProfilDuzenle).setOnClickListener {
            startActivity(Intent(this, ProfilDuzenleActivity::class.java))
        }

        findViewById<Button>(R.id.btnProfilBaglantiTesti).setOnClickListener {
            startActivity(Intent(this, BaglantiTestiActivity::class.java))
        }

        findViewById<Button>(R.id.btnProfilCikis).setOnClickListener {
            auth.signOut()

            // Geri tuşuyla oturum kapalıyken iç ekranlara dönülmesin diye yığını temizle.
            val intent = Intent(this, GirisActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        fotografiYukle()
    }

    override fun onResume() {
        super.onResume()
        profilBilgileriniGetir()
    }

    private fun fotografiYukle() {
        val uid = auth.currentUser?.uid ?: return
        lifecycleScope.launch {
            val foto = try { ProfilFotoDeposu.getir(uid, onbellektenOku = false) } catch (e: Exception) { null }
            fotografiGoster(foto)
        }
    }

    private fun fotografiGoster(foto: ByteArray?) {
        FotoGosterici.profilGoster(imgFoto, foto)
        btnFotoSec.text = if (foto == null) "Fotoğraf Ekle" else "Değiştir"
        btnFotoKaldir.visibility = if (foto == null) View.GONE else View.VISIBLE
    }

    /** Seçilen fotoğraf kare kırpılır, küçültülür, yapay zekayla denetlenir ve kaydedilir. */
    private fun fotografiKaydet(uri: Uri) {
        lifecycleScope.launch {
            yukleniyor.goster("Fotoğraf hazırlanıyor...")
            try {
                val hazir = FotoIsleyici.profilFotografiHazirla(this@ProfilActivity, uri)
                yukleniyor.goster("Fotoğraf kontrol ediliyor...")
                when (val denetim = Moderasyon.profilFotografiKontrolEt(hazir.denetimBitmap)) {
                    is Moderasyon.Sonuc.Uygunsuz -> {
                        yukleniyor.kapat()
                        MaterialAlertDialogBuilder(this@ProfilActivity)
                            .setTitle("Fotoğraf kullanılamıyor")
                            .setMessage(denetim.sebep)
                            .setPositiveButton("Tamam", null)
                            .show()
                        return@launch
                    }
                    is Moderasyon.Sonuc.Hata -> {
                        yukleniyor.kapat()
                        MaterialAlertDialogBuilder(this@ProfilActivity)
                            .setTitle("Fotoğraf kontrol edilemedi")
                            .setMessage(denetim.mesaj)
                            .setPositiveButton("Tamam", null)
                            .show()
                        return@launch
                    }
                    Moderasyon.Sonuc.Uygun -> Unit
                }
                yukleniyor.goster("Kaydediliyor...")
                ProfilFotoDeposu.kaydet(hazir.base64)
                fotografiGoster(FotoGosterici.base64Coz(hazir.base64))
                Toast.makeText(this@ProfilActivity, "Profil fotoğrafın güncellendi", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                MaterialAlertDialogBuilder(this@ProfilActivity)
                    .setTitle("Fotoğraf kaydedilemedi")
                    .setMessage(HataYardimcisi.aciklama(e, "Fotoğrafı kaydetme"))
                    .setPositiveButton("Tamam", null)
                    .show()
            } finally {
                yukleniyor.kapat()
            }
        }
    }

    private fun kaldirmayiSor() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Profil fotoğrafı kaldırılsın mı?")
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaldır") { _, _ ->
                lifecycleScope.launch {
                    try {
                        ProfilFotoDeposu.kaldir()
                        fotografiGoster(null)
                    } catch (e: Exception) {
                        Toast.makeText(this@ProfilActivity, "Fotoğraf kaldırılamadı", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun profilBilgileriniGetir() {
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
                txtAdSoyad.text = document.getString("adSoyad") ?: "Ad soyad belirtilmemiş"
                txtTelefon.text = document.getString("telefon") ?: "Telefon belirtilmemiş"
                txtEmail.text = document.getString("email") ?: "E-posta belirtilmemiş"
                txtAdres.text = document.getString("adres") ?: "Adres belirtilmemiş"
            }
            .addOnFailureListener {
                Toast.makeText(this, "Profil bilgileri yüklenemedi", Toast.LENGTH_SHORT).show()
            }
    }
}
