package com.example.tarimpazari.ui.satici

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ortak.YukleniyorDialog
import com.example.tarimpazari.veri.IlanMetni
import com.example.tarimpazari.veri.Sabitler
import com.example.tarimpazari.veri.depo.Moderasyon
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class StokDuzenleActivity : TemelActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var yukleniyor: YukleniyorDialog
    private var ilanId: String = ""
    private var mevcutMetin: IlanMetni? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stok_duzenle)

        db = FirebaseFirestore.getInstance()
        yukleniyor = YukleniyorDialog(this)
        ilanId = intent.getStringExtra("ilanId") ?: ""

        val txtStokUrunAdi = findViewById<TextView>(R.id.txtStokUrunAdi)
        val txtStokUrunCinsi = findViewById<TextView>(R.id.txtStokUrunCinsi)

        val edtYeniMiktar = findViewById<EditText>(R.id.edtYeniMiktar)
        val spinnerYeniBirim = findViewById<Spinner>(R.id.spinnerYeniBirim)
        val edtYeniFiyat = findViewById<EditText>(R.id.edtYeniFiyat)
        val edtYeniAciklama = findViewById<EditText>(R.id.edtYeniAciklama)

        val btnStokKaydet = findViewById<Button>(R.id.btnStokKaydet)

        val birimler = Sabitler.BIRIMLER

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
                mevcutMetin = IlanMetni(
                    urunAdi = urunAdi,
                    urunCinsi = urunCinsi,
                    kategori = document.getString("kategori") ?: "",
                    aciklama = aciklama
                )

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

            btnStokKaydet.isEnabled = false
            lifecycleScope.launch {
                // Açıklama değiştiyse yeni açıklamayı da yapay zekaya kontrol ettir
                val eski = mevcutMetin
                if (eski != null && eski.aciklama != yeniAciklama) {
                    yukleniyor.goster("Yapay zeka açıklamayı kontrol ediyor...")
                    val denetim = Moderasyon.kontrolEt(eski.copy(aciklama = yeniAciklama), emptyList())
                    yukleniyor.kapat()
                    val engelMesaji = when (denetim) {
                        is Moderasyon.Sonuc.Uygun -> null
                        is Moderasyon.Sonuc.Uygunsuz -> denetim.sebep
                        is Moderasyon.Sonuc.Hata ->
                            if (Moderasyon.HATADA_YAYINLA) null
                            else "Açıklama şu an kontrol edilemedi. Lütfen tekrar deneyin.\n\n(${denetim.mesaj})"
                    }
                    if (engelMesaji != null) {
                        btnStokKaydet.isEnabled = true
                        MaterialAlertDialogBuilder(this@StokDuzenleActivity)
                            .setTitle("İlan güncellenemedi")
                            .setMessage(engelMesaji)
                            .setPositiveButton("Tamam", null)
                            .show()
                        return@launch
                    }
                }

                yukleniyor.goster("Kaydediliyor...")
                try {
                    db.collection("ilanlar").document(ilanId).update(guncelBilgiler).await()
                    yukleniyor.kapat()
                    Toast.makeText(this@StokDuzenleActivity, "İlan başarıyla güncellendi", Toast.LENGTH_SHORT).show()
                    finish()
                } catch (e: Exception) {
                    yukleniyor.kapat()
                    btnStokKaydet.isEnabled = true
                    Toast.makeText(this@StokDuzenleActivity, "İlan güncellenemedi", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroy() {
        yukleniyor.kapat()
        super.onDestroy()
    }
}
