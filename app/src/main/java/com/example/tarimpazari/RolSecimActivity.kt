package com.example.tarimpazari

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class RolSecimActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rol_secim)

        val btnCiftci = findViewById<Button>(R.id.btnRolCiftci)
        val btnAlici = findViewById<Button>(R.id.btnRolAlici)
        val btnCikisYap = findViewById<Button>(R.id.btnCikisYap)
        val btnProfilim = findViewById<Button>(R.id.btnProfilim)

        btnCiftci.setOnClickListener {
            val intent = Intent(this, CiftciPanelActivity::class.java)
            startActivity(intent)
        }

        btnAlici.setOnClickListener {
            val intent = Intent(this, AliciAnaSayfaActivity::class.java)
            startActivity(intent)
        }
        btnCikisYap.setOnClickListener {
            FirebaseAuth.getInstance().signOut()

            val intent = Intent(this, GirisActivity::class.java)
            startActivity(intent)
            finish()
        }
        btnProfilim.setOnClickListener {
            val intent = Intent(this, ProfilActivity::class.java)
            startActivity(intent)
        }
    }
}