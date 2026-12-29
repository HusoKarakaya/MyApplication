package com.example.tarimpazari.ortak

import com.example.tarimpazari.R
import android.view.View
import android.widget.Button
import android.widget.TextView

/** bos_durum.xml görünümünü yöneten küçük yardımcı (boş liste / hata + tekrar dene). */
class ListeDurumu(private val kok: View) {

    private val txtBaslik: TextView = kok.findViewById(R.id.txtBosDurumBaslik)
    private val txtAciklama: TextView = kok.findViewById(R.id.txtBosDurumAciklama)
    private val btnTekrar: Button = kok.findViewById(R.id.btnBosDurumTekrar)

    fun bos(baslik: String, aciklama: String = "") {
        txtBaslik.text = baslik
        txtAciklama.text = aciklama
        txtAciklama.visibility = if (aciklama.isBlank()) View.GONE else View.VISIBLE
        btnTekrar.visibility = View.GONE
        kok.visibility = View.VISIBLE
    }

    fun hata(
        baslik: String,
        aciklama: String = "Tekrar dene. Sorun sürerse Profilim > Bağlantı testi sebebini gösterir.",
        tekrarDene: () -> Unit
    ) {
        txtBaslik.text = baslik
        txtAciklama.text = aciklama
        txtAciklama.visibility = View.VISIBLE
        btnTekrar.visibility = View.VISIBLE
        btnTekrar.setOnClickListener { tekrarDene() }
        kok.visibility = View.VISIBLE
    }

    fun gizle() {
        kok.visibility = View.GONE
    }
}
