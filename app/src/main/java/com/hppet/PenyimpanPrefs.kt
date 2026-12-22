package com.hppet.elus

import android.content.SharedPreferences

/** Menyimpan status perawatan ke SharedPreferences, supaya bertahan walau service/HP dimulai ulang. */
class PenyimpanPrefs(private val p: SharedPreferences) : Penyimpan {
    override fun ambil(kunci: String, bawaan: Long): Long = p.getLong("pr_$kunci", bawaan)

    override fun taruh(kunci: String, nilai: Long) {
        p.edit().putLong("pr_$kunci", nilai).apply()
    }
}
