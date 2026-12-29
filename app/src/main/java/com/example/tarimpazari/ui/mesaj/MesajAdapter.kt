package com.example.tarimpazari.ui.mesaj

import com.example.tarimpazari.R
import com.example.tarimpazari.veri.depo.MesajDeposu
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Sohbet ekranındaki mesaj balonları: benim mesajlarım sağda, karşı tarafınki solda. */
class MesajAdapter(private val benimId: String) : RecyclerView.Adapter<MesajAdapter.Tutucu>() {

    private var mesajlar: List<MesajDeposu.Mesaj> = emptyList()
    private val saatBicimi = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())

    class Tutucu(v: View) : RecyclerView.ViewHolder(v) {
        val txtMetin: TextView = v.findViewById(R.id.txtMesajMetin)
        val txtSaat: TextView = v.findViewById(R.id.txtMesajSaat)
    }

    fun mesajlariAyarla(yeni: List<MesajDeposu.Mesaj>) {
        mesajlar = yeni
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int) = if (mesajlar[position].gonderen == benimId) GIDEN else GELEN

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Tutucu {
        val layout = if (viewType == GIDEN) R.layout.item_mesaj_giden else R.layout.item_mesaj_gelen
        return Tutucu(LayoutInflater.from(parent.context).inflate(layout, parent, false))
    }

    override fun onBindViewHolder(holder: Tutucu, position: Int) {
        val mesaj = mesajlar[position]
        holder.txtMetin.text = mesaj.metin
        holder.txtSaat.text = saatBicimi.format(Date(mesaj.tarih))
    }

    override fun getItemCount() = mesajlar.size

    companion object {
        private const val GELEN = 0
        private const val GIDEN = 1
    }
}
