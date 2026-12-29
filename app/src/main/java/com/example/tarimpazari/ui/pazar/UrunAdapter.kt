package com.example.tarimpazari.ui.pazar

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.FotoGosterici
import com.example.tarimpazari.veri.Urun
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.widget.ImageView

class UrunAdapter(
    private var urunListesi: ArrayList<Urun>
) : RecyclerView.Adapter<UrunAdapter.UrunViewHolder>() {

    class UrunViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtUrunAdi: TextView = itemView.findViewById(R.id.txtUrunAdi)
        val txtUrunCinsi: TextView = itemView.findViewById(R.id.txtUrunCinsi)
        val txtKategori: TextView = itemView.findViewById(R.id.txtKategori)
        val txtMiktar: TextView = itemView.findViewById(R.id.txtMiktar)
        val txtSehir: TextView = itemView.findViewById(R.id.txtSehir)
        val txtFiyat: TextView = itemView.findViewById(R.id.txtFiyat)
        val txtIlanTarihi: TextView = itemView.findViewById(R.id.txtIlanTarihi)
        val imgUrunKartFoto: ImageView = itemView.findViewById(R.id.imgUrunKartFoto)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UrunViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_urun, parent, false)

        return UrunViewHolder(view)
    }

    override fun onBindViewHolder(holder: UrunViewHolder, position: Int) {
        val urun = urunListesi[position]

        holder.txtUrunAdi.text = urun.urunAdi
        holder.txtUrunCinsi.text = "Cinsi: ${urun.urunCinsi}"
        holder.txtKategori.text = "Kategori: ${urun.kategori}"
        holder.txtMiktar.text = "Miktar: ${urun.miktar} ${urun.birim}"
        holder.txtSehir.text = "Şehir: ${urun.sehir}"
        holder.txtFiyat.text = "${urun.fiyat} TL / ${urun.birim}"
        if (urun.ilanTarihi != 0L) {
            val tarihFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val tarihYazisi = tarihFormat.format(Date(urun.ilanTarihi))
            holder.txtIlanTarihi.text = "İlan Tarihi: $tarihYazisi"
        } else {
            holder.txtIlanTarihi.text = "İlan Tarihi: Belirtilmemiş"
        }
        FotoGosterici.goster(holder.imgUrunKartFoto, urun)

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, UrunDetayActivity::class.java)

            intent.putExtra("ilanId", urun.ilanId)
            intent.putExtra("kendiIlani", false)
            holder.itemView.context.startActivity(intent)
        }

    }

    override fun getItemCount(): Int {
        return urunListesi.size
    }

    fun listeyiGuncelle(yeniListe: ArrayList<Urun>) {
        urunListesi = yeniListe
        notifyDataSetChanged()
    }
}