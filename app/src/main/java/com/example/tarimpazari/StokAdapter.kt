package com.example.tarimpazari

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class StokAdapter(
    private val urunListesi: ArrayList<Urun>
) : RecyclerView.Adapter<StokAdapter.StokViewHolder>() {

    class StokViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtUrunAdi: TextView = itemView.findViewById(R.id.txtUrunAdi)
        val txtKategori: TextView = itemView.findViewById(R.id.txtKategori)
        val txtMiktar: TextView = itemView.findViewById(R.id.txtMiktar)
        val txtSehir: TextView = itemView.findViewById(R.id.txtSehir)
        val txtFiyat: TextView = itemView.findViewById(R.id.txtFiyat)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StokViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_urun, parent, false)

        return StokViewHolder(view)
    }

    override fun onBindViewHolder(holder: StokViewHolder, position: Int) {
        val urun = urunListesi[position]

        holder.txtUrunAdi.text = urun.urunAdi
        holder.txtKategori.text = "Kategori: ${urun.kategori}"
        holder.txtMiktar.text = "Miktar: ${urun.miktar} ${urun.birim}"
        holder.txtSehir.text = "Şehir: ${urun.sehir}"
        holder.txtFiyat.text = "Fiyat: ${urun.fiyat} TL"

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, StokDuzenleActivity::class.java)

            intent.putExtra("ilanId", urun.ilanId)

            holder.itemView.setOnClickListener {
                val intent = Intent(holder.itemView.context, StokDuzenleActivity::class.java)

                intent.putExtra("ilanId", urun.ilanId)

                holder.itemView.context.startActivity(intent)
            }
        }
    }

    override fun getItemCount(): Int {
        return urunListesi.size
    }
}