package com.example.tarimpazari

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class StokGuncelleActivity : AppCompatActivity() {

    lateinit var adapter: StokAdapter
    lateinit var txtStokBos: TextView

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private val ilanListesi = ArrayList<Urun>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stok_guncelle)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val recyclerStokUrunler = findViewById<RecyclerView>(R.id.recyclerStokUrunler)
        txtStokBos = findViewById(R.id.txtStokBos)

        recyclerStokUrunler.layoutManager = LinearLayoutManager(this)

        adapter = StokAdapter(ilanListesi)
        recyclerStokUrunler.adapter = adapter

        ilanlariGetir()
    }

    override fun onResume() {
        super.onResume()

        if (::db.isInitialized) {
            ilanlariGetir()
        }
    }

    fun ilanlariGetir() {
        val kullaniciId = auth.currentUser?.uid

        if (kullaniciId == null) {
            txtStokBos.text = "Kullanıcı bilgisi bulunamadı"
            txtStokBos.visibility = View.VISIBLE
            return
        }

        db.collection("ilanlar")
            .whereEqualTo("kullaniciId", kullaniciId)
            .get()
            .addOnSuccessListener { sonuc ->

                ilanListesi.clear()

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

                    ilanListesi.add(urun)
                }

                adapter.notifyDataSetChanged()

                if (ilanListesi.isEmpty()) {
                    txtStokBos.text = "Düzenlenecek ilan bulunamadı"
                    txtStokBos.visibility = View.VISIBLE
                } else {
                    txtStokBos.visibility = View.GONE
                }
            }
            .addOnFailureListener {
                txtStokBos.text = "İlanlar yüklenemedi"
                txtStokBos.visibility = View.VISIBLE
            }
    }
}