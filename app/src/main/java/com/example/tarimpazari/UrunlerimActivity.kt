package com.example.tarimpazari

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class UrunlerimActivity : AppCompatActivity() {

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

        adapter = UrunlerimAdapter(benimIlanlarim)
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
                    val urun = Urun(
                        document.id,
                        document.getString("kullaniciId") ?: "",
                        document.getString("urunAdi") ?: "",
                        document.getString("urunCinsi") ?: "",
                        document.getString("kategori") ?: "",
                        document.getString("miktar") ?: "",
                        document.getString("birim") ?: "",
                        document.getString("sehir") ?: "",
                        document.getString("fiyat") ?: "",
                        document.getString("aciklama") ?: "",
                        document.getLong("ilanTarihi") ?: 0L,
                        document.getString("fotoBase64") ?: ""
                    )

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

    fun bosListeKontrol() {
        if (benimIlanlarim.isEmpty()) {
            txtUrunlerimBos.text = "Henüz ilan vermediniz"
            txtUrunlerimBos.visibility = View.VISIBLE
        } else {
            txtUrunlerimBos.visibility = View.GONE
        }
    }
}