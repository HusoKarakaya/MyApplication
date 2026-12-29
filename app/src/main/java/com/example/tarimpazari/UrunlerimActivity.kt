package com.example.tarimpazari

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class UrunlerimActivity : TemelActivity() {

    lateinit var adapter: UrunlerimAdapter
    lateinit var txtUrunlerimBos: TextView

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private val benimIlanlarim = ArrayList<Urun>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_urunlerim)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val recyclerUrunlerim = findViewById<RecyclerView>(R.id.recyclerUrunlerim)
        txtUrunlerimBos = findViewById(R.id.txtUrunlerimBos)

        recyclerUrunlerim.layoutManager = LinearLayoutManager(this)

        adapter = UrunlerimAdapter(benimIlanlarim) { urun -> ilaniSil(urun) }
        recyclerUrunlerim.adapter = adapter

        ilanlarimiFirebaseDenCek()
    }

    override fun onResume() {
        super.onResume()

        if (::db.isInitialized) {
            ilanlarimiFirebaseDenCek()
        }
    }

    fun ilanlarimiFirebaseDenCek() {

        val kullaniciId = auth.currentUser?.uid

        if (kullaniciId == null) {
            txtUrunlerimBos.text = "Kullanıcı bilgisi bulunamadı"
            txtUrunlerimBos.visibility = View.VISIBLE
            return
        }

        db.collection("ilanlar")
            .whereEqualTo("kullaniciId", kullaniciId)
            .get()
            .addOnSuccessListener { sonuc ->

                benimIlanlarim.clear()

                for (document in sonuc) {
                    val urun = Urun.belgedenOlustur(document)

                    benimIlanlarim.add(urun)
                }

                adapter.notifyDataSetChanged()
                bosListeKontrol()
            }
            .addOnFailureListener {
                txtUrunlerimBos.text = "İlanlar yüklenemedi"
                txtUrunlerimBos.visibility = View.VISIBLE
            }
    }

    private fun ilaniSil(urun: Urun) {
        lifecycleScope.launch {
            try {
                IlanDeposu.ilaniSil(urun.ilanId)
                val konum = benimIlanlarim.indexOfFirst { it.ilanId == urun.ilanId }
                if (konum != -1) {
                    benimIlanlarim.removeAt(konum)
                    adapter.notifyItemRemoved(konum)
                }
                bosListeKontrol()
                Toast.makeText(this@UrunlerimActivity, "İlan silindi", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@UrunlerimActivity, "İlan silinemedi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun bosListeKontrol() {
        if (benimIlanlarim.isEmpty()) {
            txtUrunlerimBos.text = "Henüz ilan vermediniz"
            txtUrunlerimBos.visibility = View.VISIBLE
        } else {
            txtUrunlerimBos.visibility = View.GONE
        }
    }
}