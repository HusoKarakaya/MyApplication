package com.example.tarimpazari.ortak

import com.example.tarimpazari.R
import android.app.Activity
import android.view.LayoutInflater
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Uzun süren işlemlerde (fotoğraf hazırlama, yapay zeka kontrolü, yükleme) gösterilen pencere. */
class YukleniyorDialog(private val activity: Activity) {

    private var dialog: AlertDialog? = null
    private var txtMesaj: TextView? = null

    fun goster(mesaj: String) {
        if (dialog == null) {
            val gorunum = LayoutInflater.from(activity).inflate(R.layout.dialog_yukleniyor, null)
            txtMesaj = gorunum.findViewById(R.id.txtYukleniyorMesaj)
            dialog = MaterialAlertDialogBuilder(activity)
                .setView(gorunum)
                .setCancelable(false)
                .create()
        }
        txtMesaj?.text = mesaj
        if (dialog?.isShowing != true && !activity.isFinishing) dialog?.show()
    }

    fun kapat() {
        if (dialog?.isShowing == true) dialog?.dismiss()
    }
}
