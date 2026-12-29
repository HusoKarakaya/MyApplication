package com.example.tarimpazari.ui.pazar

import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.ListeDurumu
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.veri.depo.FavoriDeposu
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import kotlinx.coroutines.launch

class FavorilerimActivity : TemelActivity() {

    private lateinit var adapter: UrunAdapter
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var listeDurumu: ListeDurumu

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorilerim)

        swipe = findViewById(R.id.swipeFavoriler)
        listeDurumu = ListeDurumu(findViewById(R.id.layoutBosDurum))
        val recycler = findViewById<RecyclerView>(R.id.recyclerFavoriler)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = UrunAdapter(ArrayList())
        recycler.adapter = adapter

        swipe.setColorSchemeResources(R.color.yesil)
        swipe.setOnChildScrollUpCallback { _, _ -> recycler.canScrollVertically(-1) }
        swipe.setOnRefreshListener { yukle() }
    }

    override fun onResume() {
        super.onResume()
        yukle() // detayda favoriden çıkarılan ilan listeden de kalksın
    }

    private fun yukle() {
        swipe.isRefreshing = true
        lifecycleScope.launch {
            try {
                val ilanlar = FavoriDeposu.favoriIlanlar()
                adapter.listeyiGuncelle(ArrayList(ilanlar))
                if (ilanlar.isEmpty()) {
                    listeDurumu.bos("Henüz favori ilanın yok", "Beğendiğin ilanlarda \"Favorilere Ekle\"ye dokun.")
                } else {
                    listeDurumu.gizle()
                }
            } catch (e: Exception) {
                listeDurumu.hata("Favoriler yüklenemedi") { yukle() }
            }
            swipe.isRefreshing = false
        }
    }
}
