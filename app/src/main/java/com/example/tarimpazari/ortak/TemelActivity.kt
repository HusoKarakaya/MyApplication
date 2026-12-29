package com.example.tarimpazari.ortak

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Tüm ekranların ortak atası.
 *
 * targetSdk 35+ ile Android 15/16 uygulamayı "kenardan kenara" çizer: içerik durum çubuğunun
 * ve alttaki gezinme çubuğunun altına girer, klavye açılınca da alanlar kapanır. Burada
 * içeriğe bu çubuklar ve klavye kadar boşluk veriyoruz; her ekran ayrıca uğraşmasın.
 */
open class TemelActivity : AppCompatActivity() {

    override fun setContentView(layoutResID: Int) {
        super.setContentView(layoutResID)
        kenarBosluklariniAyarla()
    }

    override fun setContentView(view: View?) {
        super.setContentView(view)
        kenarBosluklariniAyarla()
    }

    private fun kenarBosluklariniAyarla() {
        val icerik = findViewById<View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(icerik) { v, insets ->
            val cubuklar = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val klavye = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(
                cubuklar.left,
                cubuklar.top,
                cubuklar.right,
                maxOf(cubuklar.bottom, klavye.bottom)
            )
            WindowInsetsCompat.CONSUMED
        }
        ViewCompat.requestApplyInsets(icerik)
    }
}
