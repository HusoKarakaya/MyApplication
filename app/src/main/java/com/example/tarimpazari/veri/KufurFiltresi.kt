package com.example.tarimpazari.veri

import com.example.tarimpazari.ortak.MetinYardimcisi

/**
 * Mesajlar için hızlı, internetsiz küfür/hakaret ön kontrolü. Açık küfürleri yapay zekaya
 * gitmeden yakalar (hızlı ve ücretsiz). Tehdit, dolandırıcılık ve dolaylı hakaret gibi
 * bağlam isteyen durumları yapay zeka denetler.
 *
 * Tarım uygulaması olduğu için "hıyar", "eşek", "mal", "domuz" gibi ürün ve hayvan adları
 * bilerek listede yok. Türkçe harfler sadeleşince masum kelimelere benzeyen kökler de yok
 * ("sık sık", "sıkıştı", "puslu", "ananın"); onları bağlama bakan yapay zeka değerlendirir.
 * Kısa küfürler sadece kelimenin tamamı olarak aranır.
 */
object KufurFiltresi {

    /** Kelime bu köklerle başlıyorsa küfür sayılır (kökler masum kelimelerin başında geçmez). */
    private val KOKLER = listOf(
        "orospu", "orosbu", "amcik", "amina",
        "sikerim", "sikeyim", "siktir", "sikiyim",
        "yarrak", "dalyarak", "pezevenk", "kahpe", "kaltak", "surtuk", "gavat",
        "yavsak", "serefsiz", "gerizekali", "dangalak", "ibne", "gotveren",
        "piclik", "salak", "aptal", "haysiyetsiz"
    )

    /** Sadece kelimenin tamamı olarak aranan kısa küfürler. */
    private val TAM_KELIMELER = setOf("amk", "aq", "amq", "mk", "oc", "got", "pic", "yarak", "pust")

    fun kufurVarMi(metin: String): Boolean = kelimeler(metin).any { kelime ->
        kelime in TAM_KELIMELER || KOKLER.any { kelime.startsWith(it) }
    }

    /**
     * Metni kelimelere ayırır: Türkçe harfler sadeleşir, rakamla yazılmış harfler
     * (0→o, 1→i, 3→e, 4→a, 5→s, @→a, $→s) düzelir, "siiiktir" gibi uzatmalar teke iner.
     */
    internal fun kelimeler(metin: String): List<String> {
        val duz = MetinYardimcisi.aramaIcinDuzenle(metin)
            .map {
                when (it) {
                    '0' -> 'o'; '1' -> 'i'; '3' -> 'e'; '4' -> 'a'; '5' -> 's'; '@' -> 'a'; '$' -> 's'
                    '*', '.', '_', '-' -> '\u0000' // "s.i.k" gibi araya konan işaretler
                    else -> it
                }
            }
            .filter { it != '\u0000' }
            .joinToString("")
        return duz.split(Regex("[^a-z]+"))
            .filter { it.isNotEmpty() }
            .map { uzatmayiKaldir(it) }
    }

    private fun uzatmayiKaldir(kelime: String): String {
        val sb = StringBuilder()
        for (c in kelime) if (sb.isEmpty() || sb.last() != c) sb.append(c)
        return sb.toString()
    }

    /**
     * Yapay zekaya sormaya değmeyecek kadar kısa/zararsız mesaj mı? ("tamam", "ok", "👍", "15")
     * Bunlar beklemeden gönderilir.
     */
    fun denetimGereksiz(metin: String): Boolean {
        val harfler = metin.count { it.isLetter() }
        return harfler <= 3 || ZARARSIZ.contains(MetinYardimcisi.aramaIcinDuzenle(metin).trim(' ', '.', '!', '?'))
    }

    private val ZARARSIZ = setOf(
        "tamam", "olur", "evet", "hayir", "tesekkurler", "tesekkur ederim", "sagol", "sag ol",
        "merhaba", "selam", "gunaydin", "iyi aksamlar", "iyi gunler", "kolay gelsin", "anlasildi"
    )
}
