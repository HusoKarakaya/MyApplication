package com.example.tarimpazari.ui.satici

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.depo.IlanDeposu
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class UrunlerimActivity : TemelActivity() {

    lateinit var adapter: UrunlerimAdapter
    lateinit var txtUrunlerimBos: TextView
    private lateinit var swipe: SwipeRefreshLayout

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
        swipe = findViewById(R.id.swipeUrunlerim)
        swipe.setColorSchemeResources(R.color.yesil)
        swipe.setOnRefreshListener { ilanlarimiFirebaseDenCek() }

        adapter = UrunlerimAdapter(benimIlanlarim, { urun -> ilaniSil(urun) }, { urun -> ilaniYenile(urun) })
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

        swipe.isRefreshing = true
        db.collection("ilanlar")
            .whereEqualTo("kullaniciId", kullaniciId)
            .get()
            .addOnSuccessListener { sonuc ->
                swipe.isRefreshing = false

                benimIlanlarim.clear()
                // En yeni ilan en üstte

                for (document in sonuc) {
                    val urun = Urun.belgedenOlustur(document)

                    benimIlanlarim.add(urun)
                }
                benimIlanlarim.sortByDescending { it.ilanTarihi }

                adapter.notifyDataSetChanged()
                bosListeKontrol()
            }
            .addOnFailureListener {
                swipe.isRefreshing = false
                txtUrunlerimBos.text = "İlanlar yüklenemedi. Yenilemek için aşağı çekin."
                txtUrunlerimBos.visibility = View.VISIBLE
            }
    }

    private fun ilaniYenile(urun: Urun) {
        lifecycleScope.launch {
            try {
                IlanDeposu.yenile(urun.ilanId)
                urun.yenilenmeTarihi = System.currentTimeMillis()
                val konum = benimIlanlarim.indexOfFirst { it.ilanId == urun.ilanId }
                if (konum != -1) adapter.notifyItemChanged(konum)
                Toast.makeText(this@UrunlerimActivity, "İlan 30 gün daha yayında", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@UrunlerimActivity, "İlan yenilenemedi", Toast.LENGTH_SHORT).show()
            }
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