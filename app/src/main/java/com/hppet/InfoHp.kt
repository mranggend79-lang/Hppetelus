package com.hppet.elus

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import java.io.File
import java.util.Calendar
import java.util.TimeZone

/** Pembaca data HP (butuh Context). Tidak perlu izin khusus. */
object InfoHp {

    fun baterai(ctx: Context): DataBaterai {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val skala = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val suhu10 = i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val persen = if (level >= 0 && skala > 0) level * 100 / skala else 0
        val terpasang = i?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        return DataBaterai(
            persen = persen,
            mengisi = status == BatteryManager.BATTERY_STATUS_CHARGING,
            penuh = status == BatteryManager.BATTERY_STATUS_FULL,
            terhubung = terpasang != 0,
            suhuC = if (suhu10 == Int.MIN_VALUE) null else suhu10 / 10f
        )
    }

    fun ram(ctx: Context): DataRam {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return DataRam(mi.totalMem, mi.availMem)
    }

    fun suhu(ctx: Context): DataSuhu {
        val bacaan = ArrayList<Pair<String, Long>>()
        try {
            File("/sys/class/thermal").listFiles { f -> f.name.startsWith("thermal_zone") }?.forEach { zona ->
                try {
                    val tipe = File(zona, "type").readText().trim()
                    val mentah = File(zona, "temp").readText().trim().toLong()
                    bacaan.add(tipe to mentah)
                } catch (e: Exception) {
                    // zona ini tidak bisa dibaca; lewati
                }
            }
        } catch (e: Exception) {
            // seluruh direktori tidak bisa diakses
        }
        val h = Termal.ringkas(bacaan)
        val status = if (Build.VERSION.SDK_INT >= 29) {
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
            Termal.teksStatus(pm.currentThermalStatus)
        } else null
        return DataSuhu(h.cpu, h.gpu, status, baterai(ctx).suhuC)
    }

    /** Potret kondisi HP untuk pemeriksaan perawatan rutin. */
    fun kondisi(ctx: Context): Kondisi {
        val b = baterai(ctx)
        val now = System.currentTimeMillis()
        val offset = TimeZone.getDefault().getOffset(now)
        val sd = StatFs(Environment.getDataDirectory().path)
        val total = sd.totalBytes
        val bebas = if (total > 0) (sd.availableBytes * 100 / total).toInt() else -1
        return Kondisi(
            nowMs = now,
            hari = (now + offset) / 86_400_000L,
            jam = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            uptimeMs = SystemClock.elapsedRealtime(),
            bebasPersen = bebas,
            persen = b.persen,
            terhubung = b.terhubung,
            penuh = b.penuh,
            mengisi = b.mengisi,
            suhuBateraiC = b.suhuC
        )
    }
}
