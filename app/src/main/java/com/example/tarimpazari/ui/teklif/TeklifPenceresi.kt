package com.example.tarimpazari.ui.teklif

import android.app.Activity
import android.content.DialogInterface
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.FiyatYardimcisi
import com.example.tarimpazari.veri.Teklif
import com.example.tarimpazari.veri.TeklifKurallari
import com.example.tarimpazari.veri.Urun
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout

/**
 * İlan detayındaki "Teklif Ver" penceresi. Alanlar [TeklifKurallari] ile denetlenir;
 * hata varsa pencere kapanmaz, hatalı alanın altında mesaj görünür.
 */
object TeklifPenceresi {

    fun goster(
        activity: Activity,
        urun: Urun,
        mevcut: Teklif?,
        gonder: (fiyat: Double, miktar: Double?, aciklama: String) -> Unit
    ) {
        val gorunum = LayoutInflater.from(activity).inflate(R.layout.dialog_teklif, null)
        val tilFiyat = gorunum.findViewById<TextInputLayout>(R.id.tilTeklifFiyat)
        val tilMiktar = gorunum.findViewById<TextInputLayout>(R.id.tilTeklifMiktar)
        val tilNot = gorunum.findViewById<TextInputLayout>(R.id.tilTeklifNot)
        val edtFiyat = gorunum.findViewById<EditText>(R.id.edtTeklifFiyat)
        val edtMiktar = gorunum.findViewById<EditText>(R.id.edtTeklifMiktar)
        val edtNot = gorunum.findViewById<EditText>(R.id.edtTeklifNot)
        val txtKarsilastirma = gorunum.findViewById<TextView>(R.id.txtTeklifKarsilastirma)

        gorunum.findViewById<TextView>(R.id.txtTeklifIlanBilgi).text =
            "${urun.urunAdi} · İlan fiyatı: ${urun.fiyat} TL / ${urun.birim} · Stok: ${urun.miktar} ${urun.birim}"
        tilFiyat.suffixText = "TL / ${urun.birim}"
        tilMiktar.suffixText = urun.birim

        if (mevcut != null) {
            edtFiyat.setText(TeklifKurallari.sayiYazisi(mevcut.fiyat))
            mevcut.miktar?.let { edtMiktar.setText(TeklifKurallari.sayiYazisi(it)) }
            edtNot.setText(mevcut.aciklama)
        }

        fun karsilastirmayiGuncelle() {
            val fiyat = FiyatYardimcisi.sayiyaCevir(edtFiyat.text?.toString() ?: "")
            val yazi = fiyat?.let { TeklifKurallari.ilanFiyatinaGore(it, urun.fiyat) }
            txtKarsilastirma.text = yazi ?: ""
            txtKarsilastirma.visibility = if (yazi == null) View.GONE else View.VISIBLE
        }
        edtFiyat.doAfterTextChanged {
            tilFiyat.error = null
            karsilastirmayiGuncelle()
        }
        edtMiktar.doAfterTextChanged { tilMiktar.error = null }
        edtNot.doAfterTextChanged { tilNot.error = null }
        karsilastirmayiGuncelle()

        val pencere = MaterialAlertDialogBuilder(activity)
            .setTitle(if (mevcut == null) "Teklif ver" else "Teklifini güncelle")
            .setView(gorunum)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Gönder", null)
            .create()

        // "Gönder" pencereyi hemen kapatmasın: önce alanlar denetlenir
        pencere.setOnShowListener {
            pencere.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val sonuc = TeklifKurallari.dogrula(
                    edtFiyat.text?.toString() ?: "",
                    edtMiktar.text?.toString() ?: "",
                    edtNot.text?.toString() ?: ""
                )
                when (sonuc) {
                    is TeklifKurallari.Sonuc.Gecersiz -> when (sonuc.alan) {
                        TeklifKurallari.Alan.FIYAT -> tilFiyat.error = sonuc.mesaj
                        TeklifKurallari.Alan.MIKTAR -> tilMiktar.error = sonuc.mesaj
                        TeklifKurallari.Alan.ACIKLAMA -> tilNot.error = sonuc.mesaj
                    }
                    is TeklifKurallari.Sonuc.Gecerli -> {
                        pencere.dismiss()
                        gonder(sonuc.fiyat, sonuc.miktar, sonuc.aciklama)
                    }
                }
            }
        }
        pencere.show()
    }
}
