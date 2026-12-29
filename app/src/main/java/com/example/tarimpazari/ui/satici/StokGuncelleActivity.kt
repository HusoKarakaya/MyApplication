package com.example.tarimpazari.ui.satici

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.veri.Urun
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class StokGuncelleActivity : TemelActivity() {

    lateinit var adapter: StokAdapter
    lateinit var txtStokBos: TextView
    private lateinit var swipe: SwipeRefreshLayout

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
        swipe = findViewById(R.id.swipeStok)
        swipe.setColorSchemeResources(R.color.yesil)
        swipe.setOnRefreshListener { ilanlariGetir() }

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

        swipe.isRefreshing = true
        db.collection("ilanlar")
            .whereEqualTo("kullaniciId", kullaniciId)
            .get()
            .addOnSuccessListener { sonuc ->
                swipe.isRefreshing = false

                ilanListesi.clear()

                for (document in sonuc) {
                    val urun = Urun.belgedenOlustur(document)

                    ilanListesi.add(urun)
                }
                ilanListesi.sortByDescending { it.ilanTarihi }

                adapter.notifyDataSetChanged()

                if (ilanListesi.isEmpty()) {
                    txtStokBos.text = "Düzenlenecek ilan bulunamadı"
                    txtStokBos.visibility = View.VISIBLE
                } else {
                    txtStokBos.visibility = View.GONE
                }
            }
            .addOnFailureListener {
                swipe.isRefreshing = false
                txtStokBos.text = "İlanlar yüklenemedi. Yenilemek için aşağı çekin."
                txtStokBos.visibility = View.VISIBLE
            }
    }
}