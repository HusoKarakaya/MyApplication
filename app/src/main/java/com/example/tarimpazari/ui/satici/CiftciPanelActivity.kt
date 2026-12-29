package com.example.tarimpazari.ui.satici

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class CiftciPanelActivity : TemelActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ciftci_panel)

        val btnUrunEkle = findViewById<Button>(R.id.btnUrunEkle)
        val btnUrunlerim = findViewById<Button>(R.id.btnUrunlerim)
        val btnStokGuncelle = findViewById<Button>(R.id.btnStokGuncelle)
        btnStokGuncelle.setOnClickListener {
            val intent = Intent(this, StokGuncelleActivity::class.java)
            startActivity(intent)
        }

        btnUrunEkle.setOnClickListener {
            val intent = Intent(this, UrunEkleActivity::class.java)
            startActivity(intent)
        }

        btnUrunlerim.setOnClickListener {
            val intent = Intent(this, UrunlerimActivity::class.java)
            startActivity(intent)
        }
    }
}