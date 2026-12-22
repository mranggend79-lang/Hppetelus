package com.hppet.elus

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Menyalakan pendamping setelah HP menyala, bila pengguna mengizinkan dan terakhir kali
 * memang membiarkannya berjalan (tidak menekan Berhenti).
 */
class PenerimaBoot : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val aksi = intent.action
        if (aksi != Intent.ACTION_BOOT_COMPLETED && aksi != "android.intent.action.QUICKBOOT_POWERON") return

        val p = context.getSharedPreferences(PetService.PREFS, Context.MODE_PRIVATE)
        if (!KebijakanBoot.harusMulai(
                p.getBoolean(PetService.KEY_MULAI_BOOT, true),
                p.getBoolean(PetService.KEY_INGIN_JALAN, false)
            )
        ) return

        val i = Intent(context, PetService::class.java)
            .setAction(PetService.ACTION_START)
            .putExtra(PetService.EXTRA_BOOT, true)
        try {
            context.startForegroundService(i)
        } catch (e: Exception) {
            // ditolak sistem (mis. pembatasan baterai pabrikan); pengguna bisa menekan Mulai manual
        }
    }
}

object KebijakanBoot {
    /** Mulai saat boot hanya jika diizinkan DAN terakhir kali sedang dibiarkan berjalan. */
    fun harusMulai(izinMulaiBoot: Boolean, inginJalan: Boolean): Boolean = izinMulaiBoot && inginJalan
}
