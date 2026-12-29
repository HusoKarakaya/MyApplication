package com.example.tarimpazari.ortak

import com.example.tarimpazari.R
import com.example.tarimpazari.veri.Urun
import android.util.Base64
import android.widget.ImageView
import com.bumptech.glide.Glide

/**
 * İlan fotoğraflarını ImageView'lara yerleştirir. Çözme işini Glide arka planda yapar,
 * böylece liste kaydırılırken ekran takılmaz.
 */
object FotoGosterici {

    fun base64Coz(metin: String): ByteArray? {
        if (metin.isBlank()) return null
        return try {
            Base64.decode(metin, Base64.DEFAULT)
        } catch (e: IllegalArgumentException) {
            null // bozuk veri uygulamayı çökertmesin
        }
    }

    fun goster(imageView: ImageView, urun: Urun) = goster(imageView, urun.kartFotoBytes)

    fun goster(imageView: ImageView, bytes: ByteArray?) {
        Glide.with(imageView)
            .load(bytes)
            .placeholder(R.drawable.foto_yer_tutucu)
            .error(R.drawable.foto_yer_tutucu)
            .fallback(R.drawable.foto_yer_tutucu)
            .centerCrop()
            .into(imageView)
    }
}
