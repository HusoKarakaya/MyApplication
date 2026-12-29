package com.example.tarimpazari.ortak.grafik

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import java.util.Locale

/**
 * İki seriyi aynı eksende gösteren çizgi grafik (ör. uygulamadaki ilan fiyatı ve hal fiyatı).
 * Değeri olmayan günler (null, ör. halin kapalı olduğu hafta sonu) atlanır; çizgi bir sonraki
 * değerli güne bağlanır. Her değer ayrıca nokta olarak çizilir.
 */
class CizgiGrafikView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val renk = GrafikRenkleri(context)
    private var etiketler: List<String> = emptyList()
    private var seriler: List<List<Double?>> = emptyList()

    /** Seri renkleri: 1. seri yeşil, 2. seri sarı (açıklama noktaları da bunları kullanır). */
    val seriRenkleri: IntArray get() = intArrayOf(renk.dilimler[1], renk.dilimler[0])

    private val cizgiBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = renk.dp(2.5f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val noktaBoya = Paint(Paint.ANTI_ALIAS_FLAG)
    private val izgaraBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk.cizgi
        strokeWidth = renk.dp(1f)
    }
    private val yaziBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk.metinIkincil
        textSize = renk.sp(10f)
    }

    fun veriyiAyarla(yeniEtiketler: List<String>, yeniSeriler: List<List<Double?>>) {
        etiketler = yeniEtiketler
        seriler = yeniSeriler
        contentDescription = "Fiyat grafiği, ${yeniEtiketler.size} gün"
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            MeasureSpec.getSize(widthMeasureSpec),
            resolveSize(renk.dp(200f).toInt(), heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val degerler = seriler.flatten().filterNotNull()
        if (etiketler.isEmpty() || degerler.isEmpty()) return

        var enKucuk = degerler.min()
        var enBuyuk = degerler.max()
        if (enBuyuk - enKucuk < 0.01) {
            enKucuk -= 1.0
            enBuyuk += 1.0
        }
        val pay = (enBuyuk - enKucuk) * 0.1
        enKucuk = maxOf(0.0, enKucuk - pay)
        enBuyuk += pay

        val solBosluk = renk.dp(40f)
        val sol = paddingLeft + solBosluk
        val sag = (width - paddingRight).toFloat() - renk.dp(6f)
        val ust = paddingTop + renk.dp(8f)
        val alt = height - paddingBottom - renk.dp(20f)
        val adim = if (etiketler.size > 1) (sag - sol) / (etiketler.size - 1) else 0f

        fun y(deger: Double) = (alt - (deger - enKucuk) / (enBuyuk - enKucuk) * (alt - ust)).toFloat()
        fun x(i: Int) = if (etiketler.size > 1) sol + adim * i else (sol + sag) / 2

        // Yatay ızgara ve fiyat etiketleri (3 çizgi)
        for (k in 0..2) {
            val deger = enKucuk + (enBuyuk - enKucuk) * k / 2
            val yy = y(deger)
            canvas.drawLine(sol, yy, sag, yy, izgaraBoya)
            canvas.drawText(String.format(Locale.forLanguageTag("tr-TR"), "%.1f", deger), paddingLeft.toFloat(), yy + yaziBoya.textSize / 3, yaziBoya)
        }
        // Gün etiketleri (sıkışmasın diye en fazla 5 tane)
        val etiketAdimi = maxOf(1, (etiketler.size + 4) / 5)
        etiketler.forEachIndexed { i, etiket ->
            if (i % etiketAdimi == 0 || i == etiketler.lastIndex) {
                val genislik = yaziBoya.measureText(etiket)
                val xx = (x(i) - genislik / 2).coerceIn(sol - solBosluk / 2, sag - genislik)
                canvas.drawText(etiket, xx, height - paddingBottom - renk.dp(4f), yaziBoya)
            }
        }

        seriler.forEachIndexed { s, seri ->
            val r = seriRenkleri[s % seriRenkleri.size]
            cizgiBoya.color = r
            noktaBoya.color = r
            val yol = Path()
            var acik = false
            seri.forEachIndexed { i, deger ->
                if (deger != null) {
                    if (acik) yol.lineTo(x(i), y(deger)) else yol.moveTo(x(i), y(deger))
                    acik = true
                    canvas.drawCircle(x(i), y(deger), renk.dp(3.5f), noktaBoya)
                }
            }
            canvas.drawPath(yol, cizgiBoya)
        }
    }
}
