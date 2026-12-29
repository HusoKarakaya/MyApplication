package com.example.tarimpazari.veri

import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos

/**
 * Türkiye'nin 81 ilinin sınırları (assets/iller.json). Veri Natural Earth 1:10m
 * "Admin-1" katmanından alınıp sadeleştirildi; Natural Earth kamu malıdır, lisans gerekmez.
 * Harita internetsiz çizilir, harita sunucusuna ihtiyaç yoktur.
 */
object IlSinirlari {

    /** Bir il: plaka kodu, adı ve sınır halkaları (her halka x0,y0,x1,y1,... düz koordinat). */
    class Il(val kod: Int, val ad: String, val halkalar: List<FloatArray>) {
        /** Etiket noktası: en büyük halkanın ağırlık merkezi (düz koordinatta). */
        val etiketNoktasi: Pair<Float, Float> by lazy {
            HaritaGeometrisi.agirlikMerkezi(halkalar.maxByOrNull { HaritaGeometrisi.alan(it) } ?: FloatArray(0))
        }
        fun icerirMi(x: Float, y: Float): Boolean = halkalar.any { HaritaGeometrisi.icindeMi(x, y, it) }
    }

    /** iller.json metnini okur; boylam/enlem düz harita koordinatına çevrilir. */
    fun coz(metin: String): List<Il> {
        val dizi = JSONObject(metin).getJSONArray("iller")
        return (0 until dizi.length()).map { i ->
            val nesne = dizi.getJSONObject(i)
            val halkalarJson = nesne.getJSONArray("h")
            val halkalar = (0 until halkalarJson.length()).map { h ->
                val koordinatlar = halkalarJson.getJSONArray(h)
                FloatArray(koordinatlar.length()) { j ->
                    val deger = koordinatlar.getDouble(j)
                    if (j % 2 == 0) HaritaGeometrisi.x(deger) else HaritaGeometrisi.y(deger)
                }
            }
            Il(nesne.getInt("k"), nesne.getString("a"), halkalar)
        }
    }
}

/** Haritanın düz geometri hesapları (Android'e bağlı değil, birim testli). */
object HaritaGeometrisi {

    /** Türkiye'nin ortalama enleminde boylamı daraltır, harita basık görünmesin. */
    private val BOYLAM_CARPANI = cos(39.0 * PI / 180.0)

    fun x(boylam: Double): Float = (boylam * BOYLAM_CARPANI).toFloat()
    fun y(enlem: Double): Float = (-enlem).toFloat()

    /** Nokta halkanın içinde mi (ışın yöntemi). */
    fun icindeMi(px: Float, py: Float, halka: FloatArray): Boolean {
        val n = halka.size / 2
        var icinde = false
        var j = n - 1
        for (i in 0 until n) {
            val xi = halka[2 * i]; val yi = halka[2 * i + 1]
            val xj = halka[2 * j]; val yj = halka[2 * j + 1]
            if ((yi > py) != (yj > py) && px < (xj - xi) * (py - yi) / (yj - yi) + xi) icinde = !icinde
            j = i
        }
        return icinde
    }

    fun alan(halka: FloatArray): Float {
        val n = halka.size / 2
        var toplam = 0f
        for (i in 0 until n) {
            val j = (i + 1) % n
            toplam += halka[2 * i] * halka[2 * j + 1] - halka[2 * j] * halka[2 * i + 1]
        }
        return kotlin.math.abs(toplam / 2f)
    }

    fun agirlikMerkezi(halka: FloatArray): Pair<Float, Float> {
        val n = halka.size / 2
        if (n == 0) return 0f to 0f
        var a = 0f; var cx = 0f; var cy = 0f
        for (i in 0 until n) {
            val j = (i + 1) % n
            val k = halka[2 * i] * halka[2 * j + 1] - halka[2 * j] * halka[2 * i + 1]
            a += k
            cx += (halka[2 * i] + halka[2 * j]) * k
            cy += (halka[2 * i + 1] + halka[2 * j + 1]) * k
        }
        if (kotlin.math.abs(a) < 1e-9f) {
            return (0 until n).map { halka[2 * it] }.average().toFloat() to (0 until n).map { halka[2 * it + 1] }.average().toFloat()
        }
        return cx / (3f * a) to cy / (3f * a)
    }
}
