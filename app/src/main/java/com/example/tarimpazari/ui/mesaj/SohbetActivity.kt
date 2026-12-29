package com.example.tarimpazari.ui.mesaj

import com.example.tarimpazari.R
import com.example.tarimpazari.veri.depo.Moderasyon
import com.example.tarimpazari.ortak.HataYardimcisi
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.example.tarimpazari.ortak.TemelActivity
import com.example.tarimpazari.veri.Teklif
import com.example.tarimpazari.veri.Urun
import com.example.tarimpazari.veri.depo.MesajDeposu
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch

/** Bir ilan hakkında alıcı ile satıcı arasındaki yazışma ekranı (anlık güncellenir). */
class SohbetActivity : TemelActivity() {

    private lateinit var sohbetId: String
    private var yeniSohbet: MesajDeposu.YeniSohbet? = null
    private var dinleyici: ListenerRegistration? = null
    private var sohbetHazir = false

    private lateinit var adapter: MesajAdapter
    private lateinit var recycler: RecyclerView
    private lateinit var txtBos: TextView
    private lateinit var progress: LinearProgressIndicator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sohbet)

        val benimId = FirebaseAuth.getInstance().currentUser?.uid
        sohbetId = intent.getStringExtra(EK_SOHBET_ID) ?: ""
        if (benimId == null || sohbetId.isBlank()) {
            finish()
            return
        }
        val ilanId = intent.getStringExtra(EK_ILAN_ID)
        val saticiId = intent.getStringExtra(EK_SATICI_ID)
        if (!ilanId.isNullOrBlank() && !saticiId.isNullOrBlank()) {
            yeniSohbet = MesajDeposu.YeniSohbet(ilanId, intent.getStringExtra(EK_ILAN_ADI) ?: "", saticiId)
        }

        findViewById<TextView>(R.id.txtSohbetBaslik).text = intent.getStringExtra(EK_KARSI_TARAF) ?: "Sohbet"
        findViewById<TextView>(R.id.txtSohbetAltBaslik).text = intent.getStringExtra(EK_ILAN_ADI) ?: ""

        progress = findViewById(R.id.progressSohbet)
        txtBos = findViewById(R.id.txtSohbetBos)
        recycler = findViewById(R.id.recyclerMesajlar)
        adapter = MesajAdapter(benimId)
        recycler.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        recycler.adapter = adapter

        val edtMesaj = findViewById<EditText>(R.id.edtMesaj)
        val btnGonder = findViewById<Button>(R.id.btnMesajGonder)
        btnGonder.setOnClickListener {
            val metin = edtMesaj.text.toString().trim()
            if (metin.isEmpty()) return@setOnClickListener
            if (metin.length > MesajDeposu.EN_UZUN_MESAJ) {
                Toast.makeText(this, "Mesaj en fazla ${MesajDeposu.EN_UZUN_MESAJ} karakter olabilir", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btnGonder.isEnabled = false
            lifecycleScope.launch {
                // Küfür, hakaret, tehdit ve dolandırıcılık gönderilmeden önce engellenir
                val denetim = Moderasyon.mesajKontrolEt(metin)
                val engel = when (denetim) {
                    is Moderasyon.Sonuc.Uygun -> null
                    is Moderasyon.Sonuc.Uygunsuz -> denetim.sebep
                    is Moderasyon.Sonuc.Hata -> if (Moderasyon.MESAJ_HATADA_GONDER) null else denetim.mesaj
                }
                if (engel != null) {
                    btnGonder.isEnabled = true
                    MaterialAlertDialogBuilder(this@SohbetActivity)
                        .setTitle("Mesaj gönderilmedi")
                        .setMessage(engel)
                        .setPositiveButton("Düzenle", null)
                        .show()
                    return@launch
                }
                try {
                    MesajDeposu.mesajGonder(sohbetId, metin, if (sohbetHazir) null else yeniSohbet)
                    edtMesaj.setText("")
                    if (!sohbetHazir) {
                        sohbetHazir = true
                        dinlemeyeBasla()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@SohbetActivity, HataYardimcisi.aciklama(e, "Mesajı gönderme"), Toast.LENGTH_LONG).show()
                }
                btnGonder.isEnabled = true
            }
        }

        lifecycleScope.launch {
            sohbetHazir = try {
                MesajDeposu.sohbetVarMi(sohbetId)
            } catch (e: Exception) {
                false
            }
            progress.visibility = View.GONE
            if (sohbetHazir) {
                dinlemeyeBasla()
            } else {
                txtBos.visibility = View.VISIBLE
                if (yeniSohbet == null) {
                    txtBos.text = "Sohbet bulunamadı"
                    btnGonder.isEnabled = false
                }
            }
        }
    }

    private fun dinlemeyeBasla() {
        if (dinleyici != null || isFinishing) return
        dinleyici = MesajDeposu.mesajlariDinle(sohbetId,
            onDegisti = { mesajlar ->
                adapter.mesajlariAyarla(mesajlar)
                txtBos.visibility = if (mesajlar.isEmpty()) View.VISIBLE else View.GONE
                if (mesajlar.isNotEmpty()) recycler.scrollToPosition(mesajlar.size - 1)
            },
            onHata = {
                Toast.makeText(this, "Mesajlar yüklenemedi", Toast.LENGTH_SHORT).show()
            }
        )
    }

    override fun onDestroy() {
        dinleyici?.remove()
        super.onDestroy()
    }

    companion object {
        private const val EK_SOHBET_ID = "sohbetId"
        private const val EK_ILAN_ID = "ilanId"
        private const val EK_ILAN_ADI = "ilanAdi"
        private const val EK_SATICI_ID = "saticiId"
        private const val EK_KARSI_TARAF = "karsiTaraf"

        /** Alıcının ilan detayından satıcıya yazması (sohbet yoksa ilk mesajla açılır). */
        fun ilanIcinAc(context: Context, urun: Urun, saticiAdi: String, aliciId: String) {
            context.startActivity(
                Intent(context, SohbetActivity::class.java)
                    .putExtra(EK_SOHBET_ID, MesajDeposu.sohbetId(urun.ilanId, aliciId))
                    .putExtra(EK_ILAN_ID, urun.ilanId)
                    .putExtra(EK_ILAN_ADI, urun.urunAdi)
                    .putExtra(EK_SATICI_ID, urun.kullaniciId)
                    .putExtra(EK_KARSI_TARAF, saticiAdi)
            )
        }

        /**
         * Teklifler ekranından ilgili sohbeti açmak. Alıcı için sohbet yoksa ilk mesajla açılır;
         * satıcı sadece alıcının başlattığı sohbete yazabilir.
         */
        fun teklifIcinAc(context: Context, teklif: Teklif, benimId: String) {
            val alici = teklif.aliciId == benimId
            val intent = Intent(context, SohbetActivity::class.java)
                .putExtra(EK_SOHBET_ID, MesajDeposu.sohbetId(teklif.ilanId, teklif.aliciId))
                .putExtra(EK_ILAN_ADI, teklif.ilanAdi)
                .putExtra(EK_KARSI_TARAF, if (alici) "Satıcı" else teklif.aliciAdi)
            if (alici) {
                intent.putExtra(EK_ILAN_ID, teklif.ilanId).putExtra(EK_SATICI_ID, teklif.saticiId)
            }
            context.startActivity(intent)
        }

        /** Mesajlarım listesinden var olan bir sohbeti açmak. */
        fun sohbetiAc(context: Context, sohbet: MesajDeposu.Sohbet, benimId: String) {
            context.startActivity(
                Intent(context, SohbetActivity::class.java)
                    .putExtra(EK_SOHBET_ID, sohbet.id)
                    .putExtra(EK_ILAN_ADI, sohbet.ilanAdi)
                    .putExtra(EK_KARSI_TARAF, sohbet.karsiTarafAdi(benimId))
            )
        }
    }
}
