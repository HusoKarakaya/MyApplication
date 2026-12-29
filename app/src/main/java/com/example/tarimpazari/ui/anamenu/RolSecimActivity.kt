package com.example.tarimpazari.ui.anamenu

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.giris.GirisActivity
import com.example.tarimpazari.ui.hal.HalFiyatlariActivity
import com.example.tarimpazari.ui.mesaj.MesajlarimActivity
import com.example.tarimpazari.ui.pazar.AliciAnaSayfaActivity
import com.example.tarimpazari.ui.pazar.FavorilerimActivity
import com.example.tarimpazari.ui.pazar.HaritaActivity
import com.example.tarimpazari.ui.profil.ProfilActivity
import com.example.tarimpazari.ui.satici.CiftciPanelActivity
import com.example.tarimpazari.ui.satici.UrunEkleActivity
import com.example.tarimpazari.ui.teklif.TekliflerActivity
import com.example.tarimpazari.ui.yonetici.YoneticiActivity
import com.example.tarimpazari.veri.depo.YoneticiDeposu
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/** Ana menü: giriş yaptıktan sonra açılan ekran. */
class RolSecimActivity : TemelActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rol_secim)

        fun ac(dugme: Int, ekran: Class<*>) {
            findViewById<View>(dugme).setOnClickListener { startActivity(Intent(this, ekran)) }
        }
        ac(R.id.btnRolCiftci, CiftciPanelActivity::class.java)
        ac(R.id.btnMenuIlanVer, UrunEkleActivity::class.java)
        ac(R.id.btnRolAlici, AliciAnaSayfaActivity::class.java)
        ac(R.id.btnMenuMesajlar, MesajlarimActivity::class.java)
        ac(R.id.btnMenuFavoriler, FavorilerimActivity::class.java)
        ac(R.id.btnMenuHarita, HaritaActivity::class.java)
        ac(R.id.btnMenuHal, HalFiyatlariActivity::class.java)
        ac(R.id.btnProfilim, ProfilActivity::class.java)
        ac(R.id.btnMenuYonetici, YoneticiActivity::class.java)
        findViewById<View>(R.id.btnMenuTekliflerim).setOnClickListener { TekliflerActivity.verdiklerimiAc(this) }

        findViewById<Button>(R.id.btnCikisYap).setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Çıkış yapılsın mı?")
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Çıkış Yap") { _, _ ->
                    FirebaseAuth.getInstance().signOut()
                    // Geri tuşuyla oturum kapalıyken iç ekranlara dönülmesin diye yığını temizle.
                    val intent = Intent(this, GirisActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
                .show()
        }

        // Yönetici düğmesi sadece yöneticilere görünür
        lifecycleScope.launch {
            if (YoneticiDeposu.yoneticiMiyim()) {
                findViewById<Button>(R.id.btnMenuYonetici).visibility = View.VISIBLE
            }
        }
    }
}
