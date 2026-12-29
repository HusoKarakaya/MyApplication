package com.example.tarimpazari.ortak.grafik

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import com.example.tarimpazari.R
import com.example.tarimpazari.veri.HaritaGeometrisi
import com.example.tarimpazari.veri.IlSinirlari

/**
 * İnternetsiz Türkiye haritası: 81 il kendi sınırlarıyla çizilir, ilan olan iller ilan
 * sayısına göre koyulaşan yeşille boyanır ve üzerinde sayı yazar. İki parmakla yakınlaştırılır,
 * sürüklenir; bir ile dokununca [ilSecildi] çağrılır. Harita sunucusu ya da anahtar gerekmez.
 */
class TurkiyeHaritasiView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    /** Bir ile dokunulunca il adıyla çağrılır. */
    var ilSecildi: ((String) -> Unit)? = null

    private val renk = GrafikRenkleri(context)
    private val bosRenk = context.getColor(R.color.grafik_zemin)
    private val acikYesil = context.getColor(R.color.kutu_yesil)
    private val koyuYesil = context.getColor(R.color.yesil)
    private val seciliRenk = context.getColor(R.color.grafik_vurgu)

    private var iller: List<IlSinirlari.Il> = emptyList()
    private var yollar: List<Path> = emptyList()
    private var sayilar: Map<String, Int> = emptyMap()
    private var secili: String? = null
    private var konum: Pair<Float, Float>? = null
    private val sinir = RectF()

    /** Haritayı ekrana sığdıran temel dönüşüm ve kullanıcının yakınlaştırması. */
    private val temel = Matrix()
    private val kullanici = Matrix()
    private val toplam = Matrix()
    private val ters = Matrix()
    private var olcek = 1f

    private val dolguBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val cizgiBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = renk.metinIkincil
        alpha = 110
    }
    private val rozetBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = koyuYesil }
    private val rozetYaziBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.yesil_ustu)
        textSize = renk.sp(11f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val adBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk.metin
        textSize = renk.sp(10f)
        textAlign = Paint.Align.CENTER
    }
    /** Yazının arkasındaki ince açık kenar: renkli illerin üstünde de okunsun. */
    private val adKenarBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.yuzey)
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        strokeWidth = renk.dp(2.5f)
        alpha = 200
    }
    private var genislikler: FloatArray = FloatArray(0)
    private val konumBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.hata) }
    private val konumKenarBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.yesil_ustu)
        style = Paint.Style.STROKE
        strokeWidth = renk.dp(2f)
    }

    fun illeriAyarla(yeni: List<IlSinirlari.Il>) {
        iller = yeni
        yollar = yeni.map { il ->
            Path().apply {
                il.halkalar.forEach { h ->
                    if (h.size < 6) return@forEach
                    moveTo(h[0], h[1])
                    var i = 2
                    while (i < h.size) { lineTo(h[i], h[i + 1]); i += 2 }
                    close()
                }
            }
        }
        sinir.setEmpty()
        val r = RectF()
        genislikler = FloatArray(yollar.size)
        yollar.forEachIndexed { i, yol ->
            yol.computeBounds(r, true)
            genislikler[i] = r.width()
            if (i == 0) sinir.set(r) else sinir.union(r)
        }
        temeliHesapla()
        invalidate()
    }

    fun sayilariAyarla(yeni: Map<String, Int>) {
        sayilar = yeni
        invalidate()
    }

    fun seciliyiAyarla(il: String?) {
        secili = il
        invalidate()
    }

    /** Kullanıcının konumunu (enlem/boylam) kırmızı noktayla gösterir. */
    fun konumuAyarla(enlem: Double, boylam: Double) {
        konum = HaritaGeometrisi.x(boylam) to HaritaGeometrisi.y(enlem)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        temeliHesapla()
    }

    private fun temeliHesapla() {
        if (sinir.isEmpty || width == 0 || height == 0) return
        val pay = renk.dp(12f)
        val hedef = RectF(pay, pay, width - pay, height - pay)
        temel.setRectToRect(sinir, hedef, Matrix.ScaleToFit.CENTER)
        kullanici.reset()
        olcek = 1f
    }

    override fun onDraw(canvas: Canvas) {
        if (iller.isEmpty()) return
        toplam.set(temel)
        toplam.postConcat(kullanici)
        val enBuyuk = maxOf(1, sayilar.values.maxOrNull() ?: 1)
        val temelOlcek = FloatArray(9).also { temel.getValues(it) }[Matrix.MSCALE_X] * olcek

        canvas.save()
        canvas.concat(toplam)
        cizgiBoya.strokeWidth = renk.dp(0.8f) / temelOlcek
        iller.forEachIndexed { i, il ->
            val sayi = sayilar[il.ad] ?: 0
            dolguBoya.color = when {
                il.ad == secili -> seciliRenk
                sayi == 0 -> bosRenk
                else -> karistir(acikYesil, koyuYesil, 0.25f + 0.75f * sayi / enBuyuk)
            }
            canvas.drawPath(yollar[i], dolguBoya)
            canvas.drawPath(yollar[i], cizgiBoya)
        }
        canvas.restore()

        // Yazılar ekran koordinatında çizilir (yakınlaşınca büyümesin)
        val nokta = FloatArray(2)
        // Yazı boyu yakınlaştıkça 7sp'den 11sp'ye büyür; ilk açılışta da her il adı görünür
        adBoya.textSize = renk.sp(7f + 4f * ((olcek - 1f) / 1.5f).coerceIn(0f, 1f))
        adKenarBoya.textSize = adBoya.textSize
        iller.forEachIndexed { i, il ->
            val (ex, ey) = il.etiketNoktasi
            nokta[0] = ex; nokta[1] = ey
            toplam.mapPoints(nokta)
            val sayi = sayilar[il.ad] ?: 0
            val ekranGenisligi = genislikler.getOrElse(i) { 0f } * temelOlcek
            val ad = etiketSec(il.ad, ekranGenisligi)
            val yaziY = nokta[1] + if (sayi > 0) -renk.dp(12f) else adBoya.textSize / 3
            canvas.drawText(ad, nokta[0], yaziY, adKenarBoya)
            canvas.drawText(ad, nokta[0], yaziY, adBoya)
            if (sayi > 0) {
                val yazi = sayi.toString()
                val yaricap = maxOf(renk.dp(9f), rozetYaziBoya.measureText(yazi) / 2 + renk.dp(4f))
                canvas.drawCircle(nokta[0], nokta[1], yaricap, rozetBoya)
                canvas.drawText(yazi, nokta[0], nokta[1] + rozetYaziBoya.textSize / 3, rozetYaziBoya)
            }
        }
        konum?.let { (kx, ky) ->
            nokta[0] = kx; nokta[1] = ky
            toplam.mapPoints(nokta)
            canvas.drawCircle(nokta[0], nokta[1], renk.dp(6f), konumBoya)
            canvas.drawCircle(nokta[0], nokta[1], renk.dp(6f), konumKenarBoya)
        }
    }

    /** İlin ekrandaki genişliğine sığmayan uzun adlar kısaltılır (Kahramanmaraş → K.Maraş). */
    private fun etiketSec(ad: String, genislik: Float): String {
        if (adBoya.measureText(ad) <= genislik) return ad
        return KISA_ADLAR[ad] ?: if (ad.length > 6) ad.take(4) + "." else ad
    }

    private fun karistir(a: Int, b: Int, oran: Float): Int {
        val t = oran.coerceIn(0f, 1f)
        fun kanal(kaydir: Int) = (((a shr kaydir) and 0xFF) * (1 - t) + ((b shr kaydir) and 0xFF) * t).toInt()
        return (0xFF shl 24) or (kanal(16) shl 16) or (kanal(8) shl 8) or kanal(0)
    }

    // ---------------- Dokunma: yakınlaştırma, kaydırma, il seçme ----------------

    private val olcekAlgilayici = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            yakinlastir(detector.scaleFactor, detector.focusX, detector.focusY)
            return true
        }
    })

    private val hareketAlgilayici = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
            kullanici.postTranslate(-distanceX, -distanceY)
            sinirla()
            invalidate()
            return true
        }

        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            dokunulanIl(e.x, e.y)?.let { ad ->
                secili = ad
                invalidate()
                ilSecildi?.invoke(ad)
            }
            return true
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (olcek >= EN_FAZLA_OLCEK * 0.9f) {
                kullanici.reset(); olcek = 1f; invalidate()
            } else {
                yakinlastir(2f, e.x, e.y)
            }
            return true
        }
    })

    private fun yakinlastir(carpan: Float, odakX: Float, odakY: Float) {
        val yeni = (olcek * carpan).coerceIn(1f, EN_FAZLA_OLCEK)
        val gercek = yeni / olcek
        olcek = yeni
        kullanici.postScale(gercek, gercek, odakX, odakY)
        sinirla()
        invalidate()
    }

    /** Harita ekrandan tamamen kaçmasın. */
    private fun sinirla() {
        if (olcek <= 1.001f) { kullanici.reset(); olcek = 1f; return }
        val r = RectF(sinir)
        toplam.set(temel); toplam.postConcat(kullanici)
        toplam.mapRect(r)
        var dx = 0f; var dy = 0f
        val pay = width * 0.25f
        if (r.right < pay) dx = pay - r.right
        if (r.left > width - pay) dx = width - pay - r.left
        if (r.bottom < pay) dy = pay - r.bottom
        if (r.top > height - pay) dy = height - pay - r.top
        kullanici.postTranslate(dx, dy)
    }

    private fun dokunulanIl(ekranX: Float, ekranY: Float): String? {
        toplam.set(temel); toplam.postConcat(kullanici)
        if (!toplam.invert(ters)) return null
        val p = floatArrayOf(ekranX, ekranY)
        ters.mapPoints(p)
        return iller.firstOrNull { it.icerirMi(p[0], p[1]) }?.ad
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        olcekAlgilayici.onTouchEvent(event)
        if (!olcekAlgilayici.isInProgress) hareketAlgilayici.onTouchEvent(event)
        return true
    }

    companion object {
        private const val EN_FAZLA_OLCEK = 6f

        private val KISA_ADLAR = mapOf(
            "Kahramanmaraş" to "K.Maraş", "Afyonkarahisar" to "Afyon", "Şanlıurfa" to "Ş.Urfa",
            "Gümüşhane" to "G.hane", "Kırıkkale" to "K.kale", "Kırklareli" to "K.eli",
            "Eskişehir" to "Eskiş.", "Diyarbakır" to "D.bakır", "Çanakkale" to "Ç.kale",
            "Zonguldak" to "Zong.", "Kastamonu" to "Kast."
        )
    }
}
