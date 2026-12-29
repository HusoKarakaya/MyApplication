package com.example.tarimpazari.ui.teklif

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TarihYardimcisi
import com.example.tarimpazari.veri.Teklif
import com.example.tarimpazari.veri.TeklifDurumu
import com.example.tarimpazari.veri.TeklifKurallari

/** Teklif kartları. [saticiGorunumu] true ise kabul/reddet, değilse geri çek butonu gösterilir. */
class TeklifAdapter(
    private val saticiGorunumu: Boolean,
    private val dinleyici: Dinleyici
) : RecyclerView.Adapter<TeklifAdapter.Tutucu>() {

    interface Dinleyici {
        fun kabulEt(teklif: Teklif)
        fun reddet(teklif: Teklif)
        fun geriCek(teklif: Teklif)
        fun mesajAc(teklif: Teklif)
        fun ilaniAc(teklif: Teklif)
    }

    private var teklifler: List<Teklif> = emptyList()
    private var islemde: Set<String> = emptySet()

    fun ayarla(yeni: List<Teklif>) {
        teklifler = yeni
        notifyDataSetChanged()
    }

    fun islemdekileriAyarla(yeni: Set<String>) {
        if (yeni == islemde) return
        islemde = yeni
        notifyDataSetChanged()
    }

    class Tutucu(v: View) : RecyclerView.ViewHolder(v) {
        val txtIlan: TextView = v.findViewById(R.id.txtTeklifIlan)
        val txtDurum: TextView = v.findViewById(R.id.txtTeklifDurum)
        val txtKisi: TextView = v.findViewById(R.id.txtTeklifKisi)
        val txtFiyat: TextView = v.findViewById(R.id.txtTeklifFiyat)
        val txtDetay: TextView = v.findViewById(R.id.txtTeklifDetay)
        val txtNot: TextView = v.findViewById(R.id.txtTeklifNot)
        val txtTarih: TextView = v.findViewById(R.id.txtTeklifTarih)
        val layoutYanit: View = v.findViewById(R.id.layoutTeklifYanit)
        val btnKabul: Button = v.findViewById(R.id.btnTeklifKabul)
        val btnReddet: Button = v.findViewById(R.id.btnTeklifReddet)
        val btnGeriCek: Button = v.findViewById(R.id.btnTeklifGeriCek)
        val btnMesaj: Button = v.findViewById(R.id.btnTeklifMesaj)
        val btnIlan: Button = v.findViewById(R.id.btnTeklifIlan)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Tutucu(
        LayoutInflater.from(parent.context).inflate(R.layout.item_teklif, parent, false)
    )

    override fun onBindViewHolder(holder: Tutucu, position: Int) {
        val t = teklifler[position]
        holder.txtIlan.text = t.ilanAdi
        DurumRozeti.uygula(holder.txtDurum, t.durum)
        holder.txtKisi.text = if (saticiGorunumu) "Alıcı: ${t.aliciAdi}" else "Senin teklifin"
        holder.txtFiyat.text = "${TeklifKurallari.sayiYazisi(t.fiyat)} TL / ${t.birim}"
        holder.txtDetay.text = t.miktar?.let { miktar ->
            "${TeklifKurallari.sayiYazisi(miktar)} ${t.birim} · Toplam ${TeklifKurallari.sayiYazisi(miktar * t.fiyat)} TL"
        } ?: "Miktar belirtilmedi"
        holder.txtNot.text = "“${t.aciklama}”"
        holder.txtNot.visibility = if (t.aciklama.isBlank()) View.GONE else View.VISIBLE
        holder.txtTarih.text = buildString {
            append(TarihYardimcisi.tarihSaat(t.tarih))
            if (t.yanitTarihi > 0 && t.durum != TeklifDurumu.BEKLIYOR && t.durum != TeklifDurumu.GERI_CEKILDI) {
                append(" · yanıt: ").append(TarihYardimcisi.tarihSaat(t.yanitTarihi))
            }
        }

        val mesgul = t.id in islemde
        holder.layoutYanit.visibility = if (saticiGorunumu && t.bekliyor) View.VISIBLE else View.GONE
        holder.btnGeriCek.visibility = if (!saticiGorunumu && t.bekliyor) View.VISIBLE else View.GONE
        listOf(holder.btnKabul, holder.btnReddet, holder.btnGeriCek).forEach { it.isEnabled = !mesgul }

        holder.btnKabul.setOnClickListener { dinleyici.kabulEt(t) }
        holder.btnReddet.setOnClickListener { dinleyici.reddet(t) }
        holder.btnGeriCek.setOnClickListener { dinleyici.geriCek(t) }
        holder.btnMesaj.setOnClickListener { dinleyici.mesajAc(t) }
        holder.btnIlan.setOnClickListener { dinleyici.ilaniAc(t) }
    }

    override fun getItemCount() = teklifler.size
}

/** Teklif durumuna göre renkli küçük rozet. */
object DurumRozeti {
    fun uygula(txt: TextView, durum: TeklifDurumu) {
        val (zemin, yazi) = when (durum) {
            TeklifDurumu.BEKLIYOR -> R.color.durum_bekliyor to R.color.durum_bekliyor_metin
            TeklifDurumu.KABUL -> R.color.durum_kabul to R.color.durum_kabul_metin
            TeklifDurumu.RED -> R.color.durum_red to R.color.durum_red_metin
            TeklifDurumu.GERI_CEKILDI -> R.color.durum_pasif to R.color.durum_pasif_metin
        }
        txt.text = durum.etiket
        txt.backgroundTintList = ColorStateList.valueOf(txt.context.getColor(zemin))
        txt.setTextColor(txt.context.getColor(yazi))
    }
}
