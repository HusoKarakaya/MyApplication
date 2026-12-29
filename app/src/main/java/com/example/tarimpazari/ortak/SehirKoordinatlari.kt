package com.example.tarimpazari.ortak

/**
 * İl merkezlerinin yaklaşık koordinatları (harita ve "yakınımdaki ilanlar" için).
 * Kaynak: herkese açık il merkezi koordinat listesi (gist.github.com/mebaysan).
 */
object SehirKoordinatlari {

    data class Konum(val enlem: Double, val boylam: Double)

    val KONUMLAR: Map<String, Konum> = mapOf(
        "Adana" to Konum(37.0, 35.3213333),
        "Adıyaman" to Konum(37.7641667, 38.2761667),
        "Afyonkarahisar" to Konum(38.76376, 30.54034),
        "Ağrı" to Konum(39.7216667, 43.0566667),
        "Aksaray" to Konum(38.36869, 34.03698),
        "Amasya" to Konum(40.65, 35.8333333),
        "Ankara" to Konum(39.92077, 32.85411),
        "Antalya" to Konum(36.88414, 30.70563),
        "Ardahan" to Konum(41.110481, 42.702171),
        "Artvin" to Konum(41.1833333, 41.8166667),
        "Aydın" to Konum(37.8444, 27.8458),
        "Balıkesir" to Konum(39.648369, 27.88261),
        "Bartın" to Konum(41.6344444, 32.3375),
        "Batman" to Konum(37.881168, 41.13509),
        "Bayburt" to Konum(40.255169, 40.22488),
        "Bilecik" to Konum(40.150131, 29.983061),
        "Bingöl" to Konum(38.885349, 40.498291),
        "Bitlis" to Konum(38.4, 42.1166667),
        "Bolu" to Konum(40.739479, 31.611561),
        "Burdur" to Konum(37.726909, 30.288876),
        "Bursa" to Konum(40.18257, 29.06687),
        "Çanakkale" to Konum(40.155312, 26.41416),
        "Çankırı" to Konum(40.6, 33.6166667),
        "Çorum" to Konum(40.5505556, 34.9555556),
        "Denizli" to Konum(37.77652, 29.08639),
        "Diyarbakır" to Konum(37.91441, 40.230629),
        "Düzce" to Konum(40.843849, 31.15654),
        "Edirne" to Konum(41.6666667, 26.5666667),
        "Elazığ" to Konum(38.680969, 39.226398),
        "Erzincan" to Konum(39.75, 39.5),
        "Erzurum" to Konum(39.9043189, 41.2678853),
        "Eskişehir" to Konum(39.784302, 30.51922),
        "Gaziantep" to Konum(37.06622, 37.38332),
        "Giresun" to Konum(40.912811, 38.38953),
        "Gümüşhane" to Konum(40.4602778, 39.4813889),
        "Hakkari" to Konum(37.5833333, 43.7333333),
        "Hatay" to Konum(36.4018488, 36.3498097),
        "Iğdır" to Konum(39.9166667, 44.0333333),
        "Isparta" to Konum(37.7666667, 30.55),
        "İstanbul" to Konum(41.00527, 28.97696),
        "İzmir" to Konum(38.41885, 27.12872),
        "Kahramanmaraş" to Konum(37.5833333, 36.9333333),
        "Karabük" to Konum(41.2, 32.6333333),
        "Karaman" to Konum(37.17593, 33.228748),
        "Kars" to Konum(40.59267, 43.077831),
        "Kastamonu" to Konum(41.38871, 33.78273),
        "Kayseri" to Konum(38.7333333, 35.4833333),
        "Kilis" to Konum(36.718399, 37.12122),
        "Kırıkkale" to Konum(39.846821, 33.515251),
        "Kırklareli" to Konum(41.7333333, 27.2166667),
        "Kırşehir" to Konum(39.15, 34.1666667),
        "Kocaeli" to Konum(40.8532704, 29.8815203),
        "Konya" to Konum(37.8666667, 32.4833333),
        "Kütahya" to Konum(39.4166667, 29.9833333),
        "Malatya" to Konum(38.35519, 38.30946),
        "Manisa" to Konum(38.619099, 27.428921),
        "Mardin" to Konum(37.3122361, 40.735112),
        "Mersin" to Konum(36.8, 34.6333333),
        "Muğla" to Konum(37.2152778, 28.3636111),
        "Muş" to Konum(38.7432926, 41.5064823),
        "Nevşehir" to Konum(38.62442, 34.723969),
        "Niğde" to Konum(37.9666667, 34.6833333),
        "Ordu" to Konum(40.9833333, 37.8833333),
        "Osmaniye" to Konum(37.06805, 36.261589),
        "Rize" to Konum(41.02005, 40.523449),
        "Sakarya" to Konum(40.7568793, 30.378138),
        "Samsun" to Konum(41.292782, 36.33128),
        "Siirt" to Konum(37.94429, 41.93288),
        "Sinop" to Konum(42.0264222, 35.1550745),
        "Sivas" to Konum(39.747662, 37.017879),
        "Şanlıurfa" to Konum(37.15, 38.8),
        "Şırnak" to Konum(37.5163889, 42.4611111),
        "Tekirdağ" to Konum(40.9833333, 27.5166667),
        "Tokat" to Konum(40.3166667, 36.55),
        "Trabzon" to Konum(41.0, 39.7333333),
        "Tunceli" to Konum(39.1079868, 39.5401672),
        "Uşak" to Konum(38.682301, 29.40819),
        "Van" to Konum(38.4941667, 43.38),
        "Yalova" to Konum(40.65, 29.2666667),
        "Yozgat" to Konum(39.82, 34.8044444),
        "Zonguldak" to Konum(41.456409, 31.798731),
    )

    /** İki nokta arası kuş uçuşu mesafe (km), haversine formülü. */
    fun mesafeKm(a: Konum, b: Konum): Double {
        val r = 6371.0
        val dEnlem = Math.toRadians(b.enlem - a.enlem)
        val dBoylam = Math.toRadians(b.boylam - a.boylam)
        val h = Math.sin(dEnlem / 2).let { it * it } +
            Math.cos(Math.toRadians(a.enlem)) * Math.cos(Math.toRadians(b.enlem)) *
            Math.sin(dBoylam / 2).let { it * it }
        return 2 * r * Math.asin(Math.sqrt(h))
    }
}
