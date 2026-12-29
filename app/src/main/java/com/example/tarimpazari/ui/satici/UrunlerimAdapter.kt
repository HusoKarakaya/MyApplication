package com.example.tarimpazari.ui.satici

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.FotoGosterici
import com.example.tarimpazari.ui.pazar.UrunDetayActivity
import com.example.tarimpazari.veri.Urun
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import android.widget.ImageView

class UrunlerimAdapter(
    private val urunListesi: ArrayList<Urun>,
    private val onSilIstendi: (Urun) -> Unit,
    private val onYenileIstendi: (Urun) -> Unit
) : RecyclerView.Adapter<UrunlerimAdapter.UrunlerimViewHolder>() {

    class UrunlerimViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtUrunAdi: TextView = itemView.findViewById(R.id.txtUrunAdi)
        val txtUrunCinsi: TextView = itemView.findViewById(R.id.txtUrunCinsi)
        val txtKategori: TextView = itemView.findViewById(R.id.txtKategori)
        val txtMiktar: TextView = itemView.findViewById(R.id.txtMiktar)
        val txtSehir: TextView = itemView.findViewById(R.id.txtSehir)
        val txtFiyat: TextView = itemView.findViewById(R.id.txtFiyat)
        val btnDuzenle: Button = itemView.findViewById(R.id.btnDuzenle)
        val btnSil: Button = itemView.findViewById(R.id.btnSil)
        val txtSure: TextView = itemView.findViewById(R.id.txtIlanSure)
        val btnYenile: Button = itemView.findViewById(R.id.btnYenile)
        val imgUrunKartFoto: ImageView = itemView.findViewById(R.id.imgUrunKartFoto)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UrunlerimViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_urunlerim, parent, false)

        return UrunlerimViewHolder(view)
    }

    override fun onBindViewHolder(holder: UrunlerimViewHolder, position: Int) {
        val urun = urunListesi[position]

        holder.txtUrunAdi.text = urun.urunAdi
        holder.txtUrunCinsi.text = "Cinsi: ${urun.urunCinsi}"
        holder.txtKategori.text = "Kategori: ${urun.kategori}"
        holder.txtMiktar.text = "Miktar: ${urun.miktar} ${urun.birim}"
        holder.txtSehir.text = "Şehir: ${urun.sehir}"
        holder.txtFiyat.text = "${urun.fiyat} TL / ${urun.birim}"

        // Hata düzeltmesi: fotoğraf eskiden tıklama dinleyicisinin içinde (yani sadece
        // karta tıklanınca) yükleniyordu; bu yüzden Ürünlerim'de fotoğraflar görünmüyordu.
        FotoGosterici.goster(holder.imgUrunKartFoto, urun)

        // 30 günlük yayın süresi: az kaldıysa ya da dolduysa "Yenile" görünür
        val kalan = urun.kalanGun()
        val (zemin, yazi) = when {
            !urun.aktifMi() -> R.color.durum_red to R.color.durum_red_metin
            kalan <= 5 -> R.color.durum_bekliyor to R.color.durum_bekliyor_metin
            else -> R.color.durum_kabul to R.color.durum_kabul_metin
        }
        holder.txtSure.text = if (urun.aktifMi()) "Yayında · $kalan gün kaldı" else "Süresi doldu, pazarda görünmüyor"
        holder.txtSure.backgroundTintList = ColorStateList.valueOf(holder.itemView.context.getColor(zemin))
        holder.txtSure.setTextColor(holder.itemView.context.getColor(yazi))
        holder.btnYenile.visibility = if (!urun.aktifMi() || kalan <= 5) View.VISIBLE else View.GONE
        holder.btnYenile.setOnClickListener { onYenileIstendi(urun) }

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, UrunDetayActivity::class.java)

            intent.putExtra("ilanId", urun.ilanId)
            intent.putExtra("kendiIlani", true)
            holder.itemView.context.startActivity(intent)
        }

        holder.btnDuzenle.setOnClickListener {
            val intent = Intent(holder.itemView.context, StokDuzenleActivity::class.java)
            intent.putExtra("ilanId", urun.ilanId)
            holder.itemView.context.startActivity(intent)
        }

        holder.btnSil.setOnClickListener {
            AlertDialog.Builder(holder.itemView.context)
                .setTitle("İlanı Sil")
                .setMessage("${urun.urunAdi} ilanını silmek istiyor musun?")
                .setPositiveButton("Sil") { _, _ -> onSilIstendi(urun) }
                .setNegativeButton("Vazgeç", null)
                .show()
        }
    }

    override fun getItemCount(): Int {
        return urunListesi.size
    }
}