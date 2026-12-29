package com.example.tarimpazari.ortak.grafik

import android.content.Context
import android.util.TypedValue
import com.example.tarimpazari.R

/** Grafiklerde kullanılan renkler ve ölçüler (açık/koyu temaya göre colors.xml'den gelir). */
internal class GrafikRenkleri(context: Context) {
    val cubuk = context.getColor(R.color.grafik_cubuk)
    val cubukVurgu = context.getColor(R.color.grafik_vurgu)
    val zemin = context.getColor(R.color.grafik_zemin)
    val metin = context.getColor(R.color.metin)
    val metinIkincil = context.getColor(R.color.metin_ikincil)
    val cizgi = context.getColor(R.color.cizgi)
    val dilimler = intArrayOf(
        context.getColor(R.color.grafik_dilim_1),
        context.getColor(R.color.grafik_dilim_2),
        context.getColor(R.color.grafik_dilim_3),
        context.getColor(R.color.grafik_dilim_4)
    )

    private val yogunluk = context.resources.displayMetrics

    fun dp(deger: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, deger, yogunluk)
    fun sp(deger: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, deger, yogunluk)
}
