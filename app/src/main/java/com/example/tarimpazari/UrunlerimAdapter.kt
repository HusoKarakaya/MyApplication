package com.example.tarimpazari

import android.app.AlertDialog
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import android.widget.ImageView

class UrunlerimAdapter(
    private val urunListesi: ArrayList<Urun>,
    private val onListeDegisti: () -> Unit = {}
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
        holder.txtFiyat.text = "Fiyat: ${urun.fiyat} TL"

        // Hata düzeltmesi: fotoğraf eskiden tıklama dinleyicisinin içinde (yani sadece
        // karta tıklanınca) yükleniyordu; bu yüzden Ürünlerim'de fotoğraflar görünmüyordu.
        FotoGosterici.goster(holder.imgUrunKartFoto, urun)

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, UrunDetayActivity::class.java)

            intent.putExtra("ilanId", urun.ilanId)

            intent.putExtra("urunAdi", urun.urunAdi)
            intent.putExtra("urunCinsi", urun.urunCinsi)
            intent.putExtra("kategori", urun.kategori)
            intent.putExtra("miktar", urun.miktar)
            intent.putExtra("birim", urun.birim)
            intent.putExtra("sehir", urun.sehir)
            intent.putExtra("fiyat", urun.fiyat)
            intent.putExtra("aciklama", urun.aciklama)
            intent.putExtra("kullaniciId", urun.kullaniciId)
            intent.putExtra("ilanTarihi", urun.ilanTarihi)
            intent.putExtra("fotoBase64", urun.fotoBase64)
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
                .setPositiveButton("Sil") { _, _ ->

                    val pozisyon = holder.bindingAdapterPosition

                    if (pozisyon != RecyclerView.NO_POSITION) {

                        FirebaseFirestore.getInstance()
                            .collection("ilanlar")
                            .document(urun.ilanId)
                            .delete()
                            .addOnSuccessListener {
                                urunListesi.removeAt(pozisyon)
                                notifyItemRemoved(pozisyon)
                                onListeDegisti()

                                Toast.makeText(
                                    holder.itemView.context,
                                    "İlan silindi",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .addOnFailureListener {
                                Toast.makeText(
                                    holder.itemView.context,
                                    "İlan silinemedi",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    }
                }
                .setNegativeButton("Vazgeç", null)
                .show()
        }
    }

    override fun getItemCount(): Int {
        return urunListesi.size
    }
}