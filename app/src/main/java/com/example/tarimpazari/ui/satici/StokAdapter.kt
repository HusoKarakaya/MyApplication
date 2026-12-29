package com.example.tarimpazari.ui.satici

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.FotoGosterici
import com.example.tarimpazari.veri.Urun
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StokAdapter(
    private val urunListesi: ArrayList<Urun>
) : RecyclerView.Adapter<StokAdapter.StokViewHolder>() {

    class StokViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtUrunAdi: TextView = itemView.findViewById(R.id.txtUrunAdi)
        val txtUrunCinsi: TextView = itemView.findViewById(R.id.txtUrunCinsi)
        val txtKategori: TextView = itemView.findViewById(R.id.txtKategori)
        val txtMiktar: TextView = itemView.findViewById(R.id.txtMiktar)
        val txtSehir: TextView = itemView.findViewById(R.id.txtSehir)
        val txtFiyat: TextView = itemView.findViewById(R.id.txtFiyat)
        val txtIlanTarihi: TextView = itemView.findViewById(R.id.txtIlanTarihi)
        val imgUrunKartFoto: ImageView = itemView.findViewById(R.id.imgUrunKartFoto)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StokViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_urun, parent, false)

        return StokViewHolder(view)
    }

    override fun onBindViewHolder(holder: StokViewHolder, position: Int) {
        val urun = urunListesi[position]

        holder.txtUrunAdi.text = urun.urunAdi
        holder.txtUrunCinsi.text = "Cinsi: ${urun.urunCinsi}"
        holder.txtKategori.text = "Kategori: ${urun.kategori}"
        holder.txtMiktar.text = "Miktar: ${urun.miktar} ${urun.birim}"
        holder.txtSehir.text = "Şehir: ${urun.sehir}"
        holder.txtFiyat.text = "${urun.fiyat} TL / ${urun.birim}"
        holder.txtIlanTarihi.text = if (urun.ilanTarihi != 0L) {
            "İlan Tarihi: " + SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(urun.ilanTarihi))
        } else {
            "İlan Tarihi: Belirtilmemiş"
        }
        FotoGosterici.goster(holder.imgUrunKartFoto, urun)

        // Hata düzeltmesi: eskiden tıklama dinleyicisi, ilk tıklamada sadece yeni bir
        // dinleyici kuruyordu; sayfa ancak ikinci tıklamada açılıyordu.
        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, StokDuzenleActivity::class.java)
            intent.putExtra("ilanId", urun.ilanId)
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int {
        return urunListesi.size
    }
}
