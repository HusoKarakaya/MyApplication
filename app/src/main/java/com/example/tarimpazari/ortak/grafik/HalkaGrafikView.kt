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
 * Halka (donut) grafiği: parçaların toplam içindeki payı (ör. tekliflerin durumu).
 * Ortada toplam sayı ve kısa bir yazı gösterilir. Renk sırası [renkler] ile alınabilir
 * (ekrandaki açıklama noktaları aynı renkleri kullansın diye).
 */
class HalkaGrafikView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val renk = GrafikRenkleri(context)
    private var degerler: List<Int> = emptyList()
    private var ortaYazi = ""
    private var buyume = 1f

    val renkler: IntArray get() = renk.dilimler

    private val kalinlik = renk.dp(18f)
    private val dilimBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = kalinlik
        strokeCap = Paint.Cap.BUTT
    }
    private val zeminBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = kalinlik
        color = renk.zemin
    }
    private val sayiBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk.metin
        textSize = renk.sp(26f)
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }
    private val yaziBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk.metinIkincil
        textSize = renk.sp(12f)
        textAlign = Paint.Align.CENTER
    }
    private val alan = RectF()

    fun veriyiAyarla(yeni: List<Int>, yazi: String) {
        degerler = yeni
        ortaYazi = yazi
        contentDescription = "$yazi: ${yeni.sum()}"
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 700
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                buyume = it.animatedValue as Float
                invalidate()
            }
        }.start()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val boyut = renk.dp(150f).toInt()
        setMeasuredDimension(resolveSize(boyut, widthMeasureSpec), resolveSize(boyut, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cap = minOf(width - paddingLeft - paddingRight, height - paddingTop - paddingBottom) - kalinlik
        if (cap <= 0) return
        val cx = paddingLeft + (width - paddingLeft - paddingRight) / 2f
        val cy = paddingTop + (height - paddingTop - paddingBottom) / 2f
        alan.set(cx - cap / 2, cy - cap / 2, cx + cap / 2, cy + cap / 2)
        canvas.drawArc(alan, 0f, 360f, false, zeminBoya)

        val toplam = degerler.sum()
        if (toplam > 0) {
            var baslangic = -90f
            degerler.forEachIndexed { i, deger ->
                if (deger <= 0) return@forEachIndexed
                val aci = 360f * deger / toplam * buyume
                dilimBoya.color = renk.dilimler[i % renk.dilimler.size]
                // Dilimler arasında ince boşluk
                canvas.drawArc(alan, baslangic, maxOf(aci - 2f, 1f), false, dilimBoya)
                baslangic += aci
            }
        }
        canvas.drawText(toplam.toString(), cx, cy + sayiBoya.textSize / 3, sayiBoya)
        canvas.drawText(ortaYazi, cx, cy + sayiBoya.textSize / 3 + yaziBoya.textSize + renk.dp(4f), yaziBoya)
    }
}
