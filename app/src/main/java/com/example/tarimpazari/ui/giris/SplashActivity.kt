package com.example.tarimpazari.ui.giris

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.anamenu.RolSecimActivity
import com.example.tarimpazari.veri.depo.SaticiProfili
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : TemelActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({
            // Daha önce giriş yapılmışsa tekrar şifre sormadan içeri al.
            val kullanici = FirebaseAuth.getInstance().currentUser
            val hedef = if (kullanici != null) {
                SaticiProfili.senkronizeEt(kullanici.uid)
                RolSecimActivity::class.java
            } else {
                GirisActivity::class.java
            }
            startActivity(Intent(this, hedef))
            finish()
        }, 1500)
    }
}