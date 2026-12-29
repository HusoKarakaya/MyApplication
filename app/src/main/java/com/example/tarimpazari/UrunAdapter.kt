package com.example.tarimpazari

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.graphics.BitmapFactory
import android.util.Base64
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
        holder.txtFiyat.text = "Fiyat: ${urun.fiyat} TL"
        if (urun.ilanTarihi != 0L) {
            val tarihFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val tarihYazisi = tarihFormat.format(Date(urun.ilanTarihi))
            holder.txtIlanTarihi.text = "İlan Tarihi: $tarihYazisi"
        } else {
            holder.txtIlanTarihi.text = "İlan Tarihi: Belirtilmemiş"
        }
        if (urun.fotoBase64.isNotBlank()) {
            val imageBytes = Base64.decode(urun.fotoBase64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            holder.imgUrunKartFoto.setImageBitmap(bitmap)
        } else {
            holder.imgUrunKartFoto.setImageResource(android.R.color.transparent)
        }

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, UrunDetayActivity::class.java)

            intent.putExtra("ilanId", urun.ilanId)
            intent.putExtra("kullaniciId", urun.kullaniciId)
            intent.putExtra("urunAdi", urun.urunAdi)
            intent.putExtra("urunCinsi", urun.urunCinsi)
            intent.putExtra("kategori", urun.kategori)
            intent.putExtra("miktar", urun.miktar)
            intent.putExtra("birim", urun.birim)
            intent.putExtra("sehir", urun.sehir)
            intent.putExtra("fiyat", urun.fiyat)
            intent.putExtra("aciklama", urun.aciklama)
            intent.putExtra("ilanTarihi", urun.ilanTarihi)
            intent.putExtra("fotoBase64", urun.fotoBase64)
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