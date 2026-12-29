package com.example.tarimpazari.ui.pazar

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.FotoGosterici
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView

/** İlan detayındaki kaydırılabilir fotoğraf galerisi (ViewPager2). */
class FotoSayfaAdapter : RecyclerView.Adapter<FotoSayfaAdapter.Tutucu>() {

    private var fotolar: List<ByteArray> = emptyList()

    class Tutucu(val img: ImageView) : RecyclerView.ViewHolder(img)

    fun fotolariAyarla(yeni: List<ByteArray>) {
        fotolar = yeni
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Tutucu {
        val img = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_foto_sayfa, parent, false) as ImageView
        return Tutucu(img)
    }

    override fun onBindViewHolder(holder: Tutucu, position: Int) {
        FotoGosterici.goster(holder.img, fotolar[position])
    }

    override fun getItemCount() = fotolar.size
}
