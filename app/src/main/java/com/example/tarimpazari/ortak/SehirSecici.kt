package com.example.tarimpazari.ortak

import com.example.tarimpazari.R
import com.example.tarimpazari.veri.Sabitler
import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * Şehir seçimi için alttan açılan, aranabilir liste.
 *
 * Eskiden şehir alanı bir açılır liste (AutoCompleteTextView) idi; küçük ekranlarda ve klavye
 * açıkken liste sıkışıyor, sayfa yukarı kaymadığı için şehirler görünmüyordu. Alt sayfa ekranın
 * büyük kısmını kaplar, kendi içinde kayar ve "izm" yazınca İzmir'i bulur.
 */
object SehirSecici {

    const val TUMU = "Tümü"

    /** Bir yazı alanını, tıklanınca şehir seçici açılan bir alana dönüştürür. */
    fun alanaBagla(alan: TextView, tumuSecenegi: Boolean, onSecildi: (String) -> Unit = {}) {
        if (alan is EditText) alan.keyListener = null // elle yazmayı kapat
        alan.isFocusable = false
        alan.isFocusableInTouchMode = false
        alan.isCursorVisible = false
        alan.setOnClickListener {
            goster(alan.context, tumuSecenegi) { secilen ->
                alan.text = if (secilen == TUMU) "" else secilen
                onSecildi(secilen)
            }
        }
    }

    fun goster(context: Context, tumuSecenegi: Boolean, onSecildi: (String) -> Unit) {
        val dialog = BottomSheetDialog(context)
        val gorunum = LayoutInflater.from(context).inflate(R.layout.alt_sayfa_sehir, null)
        val edtAra = gorunum.findViewById<EditText>(R.id.edtSehirAra)
        val recycler = gorunum.findViewById<RecyclerView>(R.id.recyclerSehirler)
        val txtBos = gorunum.findViewById<TextView>(R.id.txtSehirBulunamadi)

        val tumSehirler = if (tumuSecenegi) listOf(TUMU) + Sabitler.SEHIRLER else Sabitler.SEHIRLER
        val adapter = SehirAdapter(tumSehirler) { secilen ->
            onSecildi(secilen)
            dialog.dismiss()
        }
        recycler.layoutManager = LinearLayoutManager(context)
        recycler.adapter = adapter

        edtAra.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val aranan = MetinYardimcisi.aramaIcinDuzenle(s?.toString() ?: "")
                val sonuc = tumSehirler.filter { MetinYardimcisi.aramaIcinDuzenle(it).contains(aranan) }
                adapter.listeyiGuncelle(sonuc)
                txtBos.visibility = if (sonuc.isEmpty()) View.VISIBLE else View.GONE
            }
        })

        // Alt sayfa ekranın %85'ini kaplasın ve doğrudan tam açık gelsin
        val yukseklik = (context.resources.displayMetrics.heightPixels * 0.85f).toInt()
        dialog.setContentView(gorunum, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, yukseklik))
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
        dialog.show()
    }

    private class SehirAdapter(
        private var sehirler: List<String>,
        private val onTiklandi: (String) -> Unit
    ) : RecyclerView.Adapter<SehirAdapter.Tutucu>() {

        class Tutucu(val txt: TextView) : RecyclerView.ViewHolder(txt)

        fun listeyiGuncelle(yeni: List<String>) {
            sehirler = yeni
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Tutucu {
            val txt = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_sehir, parent, false) as TextView
            return Tutucu(txt)
        }

        override fun onBindViewHolder(holder: Tutucu, position: Int) {
            val sehir = sehirler[position]
            holder.txt.text = sehir
            holder.txt.setOnClickListener { onTiklandi(sehir) }
        }

        override fun getItemCount() = sehirler.size
    }
}
