package com.example.tarimpazari.ortak

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Seçilen fotoğrafları Firestore'a yazılabilecek boyuta getirir.
 *
 * Firestore'da bir belge en fazla 1 MiB olabilir. Bu yüzden:
 *  - her fotoğrafın büyük hâli en uzun kenarı 1280 px, ~500 KB'ı geçmeyen JPEG olur
 *    ve ilanın "fotolar" alt koleksiyonunda ayrı bir belgede durur;
 *  - ilk fotoğrafın küçük bir önizlemesi (480 px, ~60 KB) ilan belgesinin içine konur,
 *    böylece liste ekranları büyük fotoğrafları hiç indirmeden hızlı açılır.
 * Eski sürümdeki gibi fotoğraf 500x500'e sündürülmez; en-boy oranı korunur ve telefonun
 * kaydettiği yön (EXIF) düzeltilir. Tüm işler arka planda (Dispatchers.IO) yapılır.
 */
object FotoIsleyici {

    const val EN_FAZLA_FOTO = 5

    private const val TAM_KENAR = 1280
    private const val ONIZLEME_KENAR = 480
    private const val DENETIM_KENAR = 512

    // Base64 metin uzunluğu sınırları (Base64, dosyayı ~%33 büyütür)
    private const val TAM_SINIR = 700_000
    private const val ONIZLEME_SINIR = 80_000
    private const val PROFIL_KENAR = 400
    private const val PROFIL_SINIR = 60_000

    class HazirFoto(
        val tamBase64: String,
        /** Yapay zeka denetimine gönderilecek küçük kopya (veri ve kota tasarrufu). */
        val denetimBitmap: Bitmap
    )

    suspend fun hazirla(context: Context, uri: Uri): HazirFoto = withContext(Dispatchers.IO) {
        val bitmap = oku(context, uri, TAM_KENAR)
        HazirFoto(
            tamBase64 = sikistir(bitmap, TAM_SINIR, 82),
            denetimBitmap = kucult(bitmap, DENETIM_KENAR)
        )
    }

    /** Profil fotoğrafı: ortası kare kırpılır, 400 px, ~45 KB. */
    class ProfilFotografi(val base64: String, val denetimBitmap: Bitmap)

    suspend fun profilFotografiHazirla(context: Context, uri: Uri): ProfilFotografi = withContext(Dispatchers.IO) {
        val bitmap = oku(context, uri, PROFIL_KENAR * 2)
        val kenar = minOf(bitmap.width, bitmap.height)
        val kare = Bitmap.createBitmap(bitmap, (bitmap.width - kenar) / 2, (bitmap.height - kenar) / 2, kenar, kenar)
        val kucuk = if (kenar > PROFIL_KENAR) Bitmap.createScaledBitmap(kare, PROFIL_KENAR, PROFIL_KENAR, true) else kare
        ProfilFotografi(sikistir(kucuk, PROFIL_SINIR, 80), kucuk)
    }

    suspend fun onizlemeOlustur(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        sikistir(oku(context, uri, ONIZLEME_KENAR), ONIZLEME_SINIR, 72)
    }

    /** Fotoğrafı belleği şişirmeden, yönü düzeltilmiş ve en uzun kenarı [hedefKenar] olacak şekilde okur. */
    private fun oku(context: Context, uri: Uri, hedefKenar: Int): Bitmap {
        val cozucu = context.contentResolver

        // 1) Önce sadece boyutları oku
        val sinirlar = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // (inJustDecodeBounds ile decodeStream her zaman null döner; sonuç "sinirlar"a yazılır)
        val akis = cozucu.openInputStream(uri) ?: throw IOException("Fotoğraf açılamadı")
        akis.use { BitmapFactory.decodeStream(it, null, sinirlar) }
        if (sinirlar.outWidth <= 0 || sinirlar.outHeight <= 0) throw IOException("Fotoğraf okunamadı")

        // 2) Gereğinden büyükse 2'nin katlarıyla küçülterek oku
        var ornekleme = 1
        while (max(sinirlar.outWidth, sinirlar.outHeight) / (ornekleme * 2) >= hedefKenar) {
            ornekleme *= 2
        }
        val secenekler = BitmapFactory.Options().apply { inSampleSize = ornekleme }
        val ham = cozucu.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, secenekler) }
            ?: throw IOException("Fotoğraf okunamadı")

        // 3) Kameranın kaydettiği yönü uygula
        val yon = try {
            cozucu.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val donmus = yonuDuzelt(ham, yon)

        return kucult(donmus, hedefKenar)
    }

    private fun yonuDuzelt(bitmap: Bitmap, yon: Int): Bitmap {
        val matris = Matrix()
        when (yon) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matris.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matris.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matris.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matris.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matris.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matris, true)
    }

    /** En-boy oranını koruyarak en uzun kenarı [hedefKenar]'a indirir; şeffaf alanları beyaz yapar. */
    private fun kucult(bitmap: Bitmap, hedefKenar: Int): Bitmap {
        val uzunKenar = max(bitmap.width, bitmap.height)
        val oran = if (uzunKenar > hedefKenar) hedefKenar.toFloat() / uzunKenar else 1f
        val genislik = (bitmap.width * oran).roundToInt().coerceAtLeast(1)
        val yukseklik = (bitmap.height * oran).roundToInt().coerceAtLeast(1)

        val sonuc = Bitmap.createBitmap(genislik, yukseklik, Bitmap.Config.ARGB_8888)
        val tuval = Canvas(sonuc)
        tuval.drawColor(Color.WHITE) // PNG'deki şeffaflık JPEG'de siyah olmasın
        val olcekli = Bitmap.createScaledBitmap(bitmap, genislik, yukseklik, true)
        tuval.drawBitmap(olcekli, 0f, 0f, null)
        return sonuc
    }

    /** JPEG kalitesini (gerekirse boyutu da) düşürerek Base64 metni [sinir] karakterin altına indirir. */
    private fun sikistir(bitmap: Bitmap, sinir: Int, baslangicKalitesi: Int): String {
        var resim = bitmap
        while (true) {
            var kalite = baslangicKalitesi
            while (kalite >= 40) {
                val cikti = ByteArrayOutputStream()
                resim.compress(Bitmap.CompressFormat.JPEG, kalite, cikti)
                val metin = Base64.encodeToString(cikti.toByteArray(), Base64.NO_WRAP)
                if (metin.length <= sinir) return metin
                kalite -= 10
            }
            // Kalite yetmediyse fotoğrafı %80'ine küçültüp tekrar dene
            resim = Bitmap.createScaledBitmap(
                resim,
                (resim.width * 0.8f).roundToInt().coerceAtLeast(1),
                (resim.height * 0.8f).roundToInt().coerceAtLeast(1),
                true
            )
        }
    }
}
