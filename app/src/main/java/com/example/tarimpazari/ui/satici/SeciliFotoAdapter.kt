package com.example.tarimpazari.ui.satici

import com.example.tarimpazari.R
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

/** İlan eklerken seçilen fotoğrafların yatay listesi (kaldırma düğmeli). */
class SeciliFotoAdapter(
    private val fotolar: MutableList<Uri>,
    private val onDegisti: () -> Unit
) : RecyclerView.Adapter<SeciliFotoAdapter.Tutucu>() {

    class Tutucu(v: View) : RecyclerView.ViewHolder(v) {
        val img: ImageView = v.findViewById(R.id.imgSeciliFoto)
        val btnKaldir: ImageButton = v.findViewById(R.id.btnFotoKaldir)
        val txtKapak: TextView = v.findViewById(R.id.txtKapakEtiketi)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Tutucu(
        LayoutInflater.from(parent.context).inflate(R.layout.item_secili_foto, parent, false)
    )

    override fun onBindViewHolder(holder: Tutucu, position: Int) {
        Glide.with(holder.img).load(fotolar[position]).centerCrop().into(holder.img)
        holder.txtKapak.visibility = if (position == 0) View.VISIBLE else View.GONE
        holder.btnKaldir.setOnClickListener {
            val konum = holder.bindingAdapterPosition
            if (konum != RecyclerView.NO_POSITION) {
                fotolar.removeAt(konum)
                notifyDataSetChanged() // "Kapak" etiketi de güncellensin
                onDegisti()
            }
        }
    }

    override fun getItemCount() = fotolar.size
}
