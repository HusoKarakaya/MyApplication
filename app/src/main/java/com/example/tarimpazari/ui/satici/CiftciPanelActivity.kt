package com.example.tarimpazari.ui.satici

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.istatistik.IstatistikActivity
import com.example.tarimpazari.ui.teklif.TekliflerActivity
import com.example.tarimpazari.veri.depo.TeklifDeposu
import kotlinx.coroutines.launch

/** Çiftçi paneli: ilan verme, ilanlar, stok, gelen teklifler ve istatistikler. */
class CiftciPanelActivity : TemelActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ciftci_panel)

        fun ac(dugme: Int, ekran: Class<*>) {
            findViewById<View>(dugme).setOnClickListener { startActivity(Intent(this, ekran)) }
        }
        ac(R.id.btnUrunEkle, UrunEkleActivity::class.java)
        ac(R.id.btnUrunlerim, UrunlerimActivity::class.java)
        ac(R.id.btnStokGuncelle, StokGuncelleActivity::class.java)
        ac(R.id.btnIstatistiklerim, IstatistikActivity::class.java)
        findViewById<View>(R.id.btnGelenTeklifler).setOnClickListener { TekliflerActivity.gelenleriAc(this) }
    }

    override fun onResume() {
        super.onResume()
        // Yanıt bekleyen teklif sayısı (okunamazsa rozet gizli kalır)
        val rozet = findViewById<TextView>(R.id.txtBekleyenTeklif)
        lifecycleScope.launch {
            val bekleyen = try {
                TeklifDeposu.gelenTeklifleriGetir().count { it.bekliyor }
            } catch (e: Exception) {
                0
            }
            rozet.visibility = if (bekleyen > 0) View.VISIBLE else View.GONE
            rozet.text = "$bekleyen yeni"
            rozet.backgroundTintList = ColorStateList.valueOf(getColor(R.color.durum_bekliyor))
            rozet.setTextColor(getColor(R.color.durum_bekliyor_metin))
        }
    }
}
