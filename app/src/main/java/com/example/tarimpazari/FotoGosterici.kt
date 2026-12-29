package com.example.tarimpazari

import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.ImageView

/** İlan fotoğrafını bir ImageView'a yerleştirir. Tüm ekranlar aynı yolu kullanır. */
object FotoGosterici {

    fun goster(imageView: ImageView, urun: Urun) {
        val bitmap = if (urun.fotoBase64.isNotBlank()) {
            try {
                val bytes = Base64.decode(urun.fotoBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (e: IllegalArgumentException) {
                null // bozuk Base64 verisi uygulamayı çökertmesin
            }
        } else null

        if (bitmap != null) {
            imageView.setImageBitmap(bitmap)
        } else {
            imageView.setImageResource(android.R.color.transparent)
        }
    }
}
