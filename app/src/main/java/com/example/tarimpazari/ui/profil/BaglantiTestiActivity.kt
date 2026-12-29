package com.example.tarimpazari.ui.profil

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.example.tarimpazari.AppCheckKurulum
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.HataYardimcisi
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.veri.depo.IlanDeposu
import com.example.tarimpazari.veri.depo.Moderasyon
import com.example.tarimpazari.veri.depo.YoneticiDeposu
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Bağlantı testi: Firebase'e, güvenlik kurallarına, App Check'e ve yapay zekaya
 * ulaşılıp ulaşılamadığını sırayla dener ve her adımın sonucunu Türkçe yazar.
 * Telefonda "çalışmıyor" denen bir şeyin gerçek sebebini bulmak için.
 */
class BaglantiTestiActivity : TemelActivity() {

    private lateinit var txtSonuc: TextView
    private lateinit var btnBaslat: Button
    private lateinit var btnDebugKodu: Button
    private val satirlar = ArrayList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_baglanti_testi)

        txtSonuc = findViewById(R.id.txtTestSonuc)
        btnBaslat = findViewById(R.id.btnTestiBaslat)
        btnDebugKodu = findViewById(R.id.btnDebugKoduKopyala)

        btnBaslat.setOnClickListener { testEt() }
        findViewById<Button>(R.id.btnUidKopyala).setOnClickListener {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (uid == null) {
                Toast.makeText(this, "Giriş yapılmamış", Toast.LENGTH_SHORT).show()
            } else {
                kopyala("UID", uid)
            }
        }
        btnDebugKodu.setOnClickListener {
            AppCheckKurulum.debugKodu(this)?.let { kopyala("App Check debug kodu", it) }
        }
        debugKodunuGoster()
    }

    private fun kopyala(etiket: String, deger: String) {
        val pano = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        pano.setPrimaryClip(ClipData.newPlainText(etiket, deger))
        Toast.makeText(this, "$etiket kopyalandı", Toast.LENGTH_SHORT).show()
    }

    private fun debugKodunuGoster() {
        btnDebugKodu.visibility = if (AppCheckKurulum.debugKodu(this) != null) View.VISIBLE else View.GONE
    }

    private fun yaz(satir: String) {
        satirlar.add(satir)
        txtSonuc.text = satirlar.joinToString("\n\n")
    }

    private fun testEt() {
        btnBaslat.isEnabled = false
        satirlar.clear()
        txtSonuc.text = "Test ediliyor..."
        lifecycleScope.launch {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (uid == null) {
                yaz("✗ Giriş yapılmamış. Çıkış yapıp tekrar giriş yap.")
                btnBaslat.isEnabled = true
                return@launch
            }
            yaz("✓ Giriş yapıldı")

            // 1) Firestore'dan okuma
            try {
                val sayi = IlanDeposu.tumIlanlar().size
                yaz("✓ Firestore'a ulaşıldı ($sayi ilan okundu)")
            } catch (e: Exception) {
                yaz("✗ Firestore: " + HataYardimcisi.aciklama(e, "İlanları okuma"))
            }

            // 2) Güvenlik kuralları güncel mi? (profil fotoğrafı ve kayıtlı aramalar yeni kurallarda var)
            try {
                val db = FirebaseFirestore.getInstance()
                db.collection("profilFotolari").document(uid).get().await()
                db.collection("kullanicilar").document(uid).collection("kayitliAramalar").get().await()
                yaz("✓ Güvenlik kuralları güncel")
            } catch (e: Exception) {
                yaz(
                    if (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
                        "✗ Güvenlik kuralları eski. Firebase konsolu > Firestore Database > Kurallar'a projedeki firestore.rules dosyasını yapıştırıp Yayınla'ya bas. (Profil fotoğrafı, kayıtlı aramalar ve ilan yenileme bunun için çalışmaz.)"
                    else "✗ Kurallar denenemedi: " + HataYardimcisi.aciklama(e, "Kural testi")
                )
            }

            // 3) App Check
            try {
                FirebaseAppCheck.getInstance().getAppCheckToken(false).await()
                yaz("✓ App Check jetonu alındı")
            } catch (e: Exception) {
                yaz("✗ App Check jetonu alınamadı: " + HataYardimcisi.aciklama(e, "App Check"))
            }
            debugKodunuGoster()

            // 4) Yapay zeka
            val yapayZeka = Moderasyon.baglantiTesti()
            yaz(if (yapayZeka == null) "✓ Yapay zeka (Gemini) çalışıyor" else "✗ Yapay zeka: $yapayZeka")
            if (yapayZeka != null && AppCheckKurulum.debugKodu(this@BaglantiTestiActivity) != null) {
                yaz(
                    "İpucu: Bu telefonun App Check debug kodunu aşağıdaki düğmeyle kopyalayıp Firebase konsolu > " +
                        "App Check > Uygulamalar > (uygulaman) > üç nokta > Debug token'larını yönet kısmına ekle."
                )
            }

            // 5) Yönetici mi?
            yaz(
                if (YoneticiDeposu.yoneticiMiyim()) "✓ Bu hesap yönetici"
                else "• Bu hesap yönetici değil (yönetici paneli ana menüde görünmez)"
            )
            btnBaslat.isEnabled = true
        }
    }
}
