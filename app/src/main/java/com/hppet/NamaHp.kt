package com.hppet.elus

import android.content.Context
import android.os.Build
import android.provider.Settings

/** Nama panggilan HP: bisa diubah pengguna, kalau tidak, memakai nama perangkat HP itu sendiri. */
object NamaHp {
    const val KEY = "nama_hp"

    fun deteksi(ctx: Context): String {
        val cr = ctx.contentResolver
        val sumber = listOf<() -> String?>(
            { Settings.Global.getString(cr, "device_name") },
            { Settings.Secure.getString(cr, "bluetooth_name") }
        )
        for (s in sumber) {
            try {
                val v = s()?.trim()
                if (!v.isNullOrEmpty()) return v
            } catch (e: Exception) {
                // tidak boleh dibaca di HP ini; coba sumber berikutnya
            }
        }
        return Build.MODEL ?: "HP"
    }

    fun aktif(ctx: Context): String {
        val p = ctx.getSharedPreferences(PetService.PREFS, Context.MODE_PRIVATE)
        val buatan = p.getString(KEY, null)?.trim()
        return if (!buatan.isNullOrEmpty()) buatan else deteksi(ctx)
    }
}
