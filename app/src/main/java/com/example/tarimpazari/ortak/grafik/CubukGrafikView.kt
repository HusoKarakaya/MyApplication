package com.example.tarimpazari.ortak.grafik

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator

/**
 * Dikey çubuk grafiği (ör. son 14 günün görüntülenmeleri). Hiçbir kütüphaneye bağlı değildir;
 * doğrudan Canvas ile çizilir. Çubuklar açılışta aşağıdan yukarı büyür.
 */
class CubukGrafikView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val renk = GrafikRenkleri(context)
    private var veriler: List<Pair<String, Long>> = emptyList()
    private var buyume = 1f

    private val cubukBoya = Paint(Paint.ANTI_ALIAS_FLAG)
    private val zeminBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = renk.zemin }
    private val etiketBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk.metinIkincil
        textSize = renk.sp(10f)
        textAlign = Paint.Align.CENTER
    }
    private val degerBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk.metin
        textSize = renk.sp(11f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val cizgiBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk.cizgi
        strokeWidth = renk.dp(1f)
    }
    private val dikdortgen = RectF()

    /** (etiket, değer) çiftleri; soldan sağa çizilir. Son çubuk vurgulu renkte olur (bugün). */
    fun veriyiAyarla(yeni: List<Pair<String, Long>>) {
        veriler = yeni
        contentDescription = yeni.joinToString(", ") { "${it.first}: ${it.second}" }
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 600
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                buyume = it.animatedValue as Float
                invalidate()
            }
        }.start()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val yukseklik = resolveSize(renk.dp(180f).toInt(), heightMeasureSpec)
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), yukseklik)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (veriler.isEmpty()) return

        val ust = renk.dp(18f)
        val alt = height - renk.dp(20f)
        val sol = paddingLeft.toFloat()
        val sag = (width - paddingRight).toFloat()
        val enBuyuk = maxOf(1L, veriler.maxOf { it.second })
        val dilim = (sag - sol) / veriler.size
        val cubukGenisligi = minOf(dilim * 0.62f, renk.dp(28f))
        val koseYaricapi = renk.dp(5f)
        // Etiketler sıkışmasın: çok çubuk varsa her ikinci/üçüncü etiketi yaz
        val etiketAdimi = when {
            veriler.size > 20 -> 4
            veriler.size > 10 -> 2
            else -> 1
        }

        canvas.drawLine(sol, alt, sag, alt, cizgiBoya)

        veriler.forEachIndexed { i, (etiket, deger) ->
            val merkez = sol + dilim * i + dilim / 2
            // Zemindeki açık renk çubuk (boş günler de görünsün)
            dikdortgen.set(merkez - cubukGenisligi / 2, ust, merkez + cubukGenisligi / 2, alt)
            canvas.drawRoundRect(dikdortgen, koseYaricapi, koseYaricapi, zeminBoya)

            val oran = deger.toFloat() / enBuyuk * buyume
            val tepe = alt - (alt - ust) * oran
            if (deger > 0) {
                cubukBoya.color = if (i == veriler.lastIndex) renk.cubukVurgu else renk.cubuk
                dikdortgen.set(merkez - cubukGenisligi / 2, tepe, merkez + cubukGenisligi / 2, alt)
                canvas.drawRoundRect(dikdortgen, koseYaricapi, koseYaricapi, cubukBoya)
                canvas.drawText(deger.toString(), merkez, tepe - renk.dp(4f), degerBoya)
            }
            if (i % etiketAdimi == 0 || i == veriler.lastIndex) {
                canvas.drawText(etiket, merkez, height - renk.dp(5f), etiketBoya)
            }
        }
    }
}
