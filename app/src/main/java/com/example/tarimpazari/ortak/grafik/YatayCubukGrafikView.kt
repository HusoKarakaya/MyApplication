package com.example.tarimpazari.ortak.grafik

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextUtils
import android.text.TextPaint
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator

/** Yatay çubuk grafiği (ör. en çok görüntülenen ilanlar). Satır sayısı kadar uzar. */
class YatayCubukGrafikView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val renk = GrafikRenkleri(context)
    private var veriler: List<Pair<String, Long>> = emptyList()
    private var buyume = 1f

    private val satirYuksekligi = renk.dp(34f)
    private val cubukKalinligi = renk.dp(14f)
    private val etiketBoya = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk.metin
        textSize = renk.sp(13f)
    }
    private val degerBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk.metin
        textSize = renk.sp(12f)
        isFakeBoldText = true
        textAlign = Paint.Align.RIGHT
    }
    private val zeminBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = renk.zemin }
    private val cubukBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = renk.cubuk }
    private val dikdortgen = RectF()

    fun veriyiAyarla(yeni: List<Pair<String, Long>>) {
        veriler = yeni
        contentDescription = yeni.joinToString(", ") { "${it.first}: ${it.second}" }
        requestLayout()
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
        val yukseklik = (veriler.size.coerceAtLeast(1) * satirYuksekligi).toInt() + paddingTop + paddingBottom
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), yukseklik)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (veriler.isEmpty()) return
        val sol = paddingLeft.toFloat()
        val sag = (width - paddingRight).toFloat()
        val etiketGenisligi = (sag - sol) * 0.38f
        val degerGenisligi = renk.dp(40f)
        val cubukBasi = sol + etiketGenisligi + renk.dp(8f)
        val cubukSonu = sag - degerGenisligi
        val enBuyuk = maxOf(1L, veriler.maxOf { it.second })
        val kose = cubukKalinligi / 2

        veriler.forEachIndexed { i, (etiket, deger) ->
            val merkezY = paddingTop + satirYuksekligi * i + satirYuksekligi / 2
            val kisaEtiket = TextUtils.ellipsize(etiket, etiketBoya, etiketGenisligi, TextUtils.TruncateAt.END)
            canvas.drawText(kisaEtiket, 0, kisaEtiket.length, sol, merkezY + etiketBoya.textSize / 3, etiketBoya)

            dikdortgen.set(cubukBasi, merkezY - cubukKalinligi / 2, cubukSonu, merkezY + cubukKalinligi / 2)
            canvas.drawRoundRect(dikdortgen, kose, kose, zeminBoya)
            val uzunluk = (cubukSonu - cubukBasi) * (deger.toFloat() / enBuyuk) * buyume
            if (deger > 0) {
                dikdortgen.set(cubukBasi, merkezY - cubukKalinligi / 2, cubukBasi + maxOf(uzunluk, cubukKalinligi), merkezY + cubukKalinligi / 2)
                canvas.drawRoundRect(dikdortgen, kose, kose, cubukBoya)
            }
            canvas.drawText(deger.toString(), sag, merkezY + degerBoya.textSize / 3, degerBoya)
        }
    }
}
