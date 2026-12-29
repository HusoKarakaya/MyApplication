package com.example.tarimpazari.ui.teklif

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tarimpazari.R
import com.example.tarimpazari.ortak.EkranDurumu
import com.example.tarimpazari.ortak.ListeDurumu
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.ui.mesaj.SohbetActivity
import com.example.tarimpazari.ui.pazar.UrunDetayActivity
import com.example.tarimpazari.veri.Teklif
import com.example.tarimpazari.veri.TeklifKurallari
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Teklifler ekranı (MVVM): veriyi [TekliflerViewModel] tutar, bu sınıf sadece çizer ve
 * dokunuşları ViewModel'e iletir.
 */
class TekliflerActivity : TemelActivity(), TeklifAdapter.Dinleyici {

    private val viewModel: TekliflerViewModel by viewModels()
    private lateinit var mod: TekliflerViewModel.Mod
    private lateinit var benimId: String
    private lateinit var adapter: TeklifAdapter
    private lateinit var listeDurumu: ListeDurumu

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teklifler)

        benimId = FirebaseAuth.getInstance().currentUser?.uid ?: run {
            finish()
            return
        }
        mod = if (intent.getStringExtra(EK_MOD) == TekliflerViewModel.Mod.VERDIGIM.name)
            TekliflerViewModel.Mod.VERDIGIM else TekliflerViewModel.Mod.GELEN
        val satici = mod == TekliflerViewModel.Mod.GELEN
        ustCubuk?.title = if (satici) "Gelen Teklifler" else "Verdiğim Teklifler"

        listeDurumu = ListeDurumu(findViewById(R.id.layoutBosDurum))
        val progress = findViewById<LinearProgressIndicator>(R.id.progressTeklifler)
        val recycler = findViewById<RecyclerView>(R.id.recyclerTeklifler)
        val chipBekleyen = findViewById<Chip>(R.id.chipTeklifBekleyen)
        val chipTumu = findViewById<Chip>(R.id.chipTeklifTumu)
        adapter = TeklifAdapter(satici, this)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        findViewById<ChipGroup>(R.id.chipTeklifFiltre).setOnCheckedStateChangeListener { _, secililer ->
            viewModel.filtreyiDegistir(R.id.chipTeklifTumu !in secililer)
        }

        viewModel.baslat(mod)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.durum.collect { durum ->
                        progress.visibility = if (durum is EkranDurumu.Yukleniyor) View.VISIBLE else View.GONE
                        when (durum) {
                            is EkranDurumu.Yukleniyor -> listeDurumu.gizle()
                            is EkranDurumu.Hata -> {
                                adapter.ayarla(emptyList())
                                listeDurumu.hata(durum.mesaj) { viewModel.tekrarDene() }
                            }
                            is EkranDurumu.Hazir -> {
                                val liste = durum.veri
                                chipBekleyen.text = "Yanıt bekleyenler (${liste.bekleyenSayisi})"
                                chipTumu.text = "Tümü (${liste.toplamSayi})"
                                adapter.ayarla(liste.teklifler)
                                when {
                                    liste.teklifler.isNotEmpty() -> listeDurumu.gizle()
                                    liste.toplamSayi == 0 && satici -> listeDurumu.bos(
                                        "Henüz teklif gelmedi",
                                        "Alıcılar ilanlarına fiyat teklif ettiğinde burada görünecek."
                                    )
                                    liste.toplamSayi == 0 -> listeDurumu.bos(
                                        "Henüz teklif vermedin",
                                        "Bir ilanın detayında \"Teklif Ver\"e dokunarak satıcıya fiyat önerebilirsin."
                                    )
                                    else -> listeDurumu.bos("Yanıt bekleyen teklif yok", "Tüm teklifleri görmek için \"Tümü\"ne dokun.")
                                }
                            }
                        }
                    }
                }
                launch { viewModel.islemde.collect { adapter.islemdekileriAyarla(it) } }
                launch {
                    viewModel.mesajlar.collect {
                        Toast.makeText(this@TekliflerActivity, it, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    override fun kabulEt(teklif: Teklif) {
        val tutar = TeklifKurallari.sayiYazisi(teklif.fiyat)
        MaterialAlertDialogBuilder(this)
            .setTitle("Teklifi kabul et")
            .setMessage(
                "${teklif.aliciAdi} adlı alıcının $tutar TL/${teklif.birim} teklifini kabul ediyorsun. " +
                    "Alıcıya mesaj gider; satış ve teslimatı mesajlaşarak kendi aranızda yaparsınız."
            )
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kabul Et") { _, _ -> viewModel.kabulEt(teklif) }
            .show()
    }

    override fun reddet(teklif: Teklif) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Teklifi reddet")
            .setMessage("Alıcı isterse yeni bir fiyatla tekrar teklif verebilir.")
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Reddet") { _, _ -> viewModel.reddet(teklif) }
            .show()
    }

    override fun geriCek(teklif: Teklif) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Teklifi geri çek")
            .setMessage("Satıcı bu teklifi artık yanıtlayamaz. İstersen sonra yeni teklif verebilirsin.")
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Geri Çek") { _, _ -> viewModel.geriCek(teklif) }
            .show()
    }

    override fun mesajAc(teklif: Teklif) = SohbetActivity.teklifIcinAc(this, teklif, benimId)

    override fun ilaniAc(teklif: Teklif) {
        startActivity(
            Intent(this, UrunDetayActivity::class.java)
                .putExtra("ilanId", teklif.ilanId)
                .putExtra("kendiIlani", teklif.saticiId == benimId)
        )
    }

    companion object {
        private const val EK_MOD = "mod"

        fun gelenleriAc(context: Context) = context.startActivity(
            Intent(context, TekliflerActivity::class.java).putExtra(EK_MOD, TekliflerViewModel.Mod.GELEN.name)
        )

        fun verdiklerimiAc(context: Context) = context.startActivity(
            Intent(context, TekliflerActivity::class.java).putExtra(EK_MOD, TekliflerViewModel.Mod.VERDIGIM.name)
        )
    }
}
