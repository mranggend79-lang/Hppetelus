package com.hppet.elus

import kotlin.math.max

enum class Kejadian { TIDAK_ADA, ELUS, KASAR, KALIBRASI_SELESAI, KALIBRASI_GAGAL }

/** Mendeteksi elusan (getaran halus stabil) dan bantingan, serta kalibrasi ambang elus. */
class DetektorElus(
    var batasMin: Float = Konfig.ELUS_MIN,
    var batasMax: Float = Konfig.ELUS_MAX
) {
    var dekat = false

    private var stabilSejak = -1L
    private var cooldownSampai = 0L
    private var kalMulai = -1L
    private var kalJumlah = 0
    private var kalTotal = 0f

    val sedangKalibrasi: Boolean get() = kalMulai >= 0

    fun mulaiKalibrasi(now: Long) {
        kalMulai = now
        kalJumlah = 0
        kalTotal = 0f
        stabilSejak = -1L
    }

    fun proses(s: StatistikGetar, now: Long): Kejadian {
        if (!s.siap) return Kejadian.TIDAK_ADA
        if (sedangKalibrasi) return prosesKalibrasi(s.rata, now)

        if (now < cooldownSampai) { stabilSejak = -1L; return Kejadian.TIDAK_ADA }

        // lonjakan saat mulai jatuh bebas (percepatan total ~0) bukan bantingan; benturannya nanti yang dihitung
        if (s.puncak > Konfig.KASAR_PUNCAK && s.mag >= Konfig.JATUH_MAG) {
            cooldownSampai = now + Konfig.COOLDOWN_KASAR_MS
            stabilSejak = -1L
            return Kejadian.KASAR
        }

        val stabil = s.rata in batasMin..batasMax && s.puncak < Konfig.KASAR_PUNCAK / 3f
        if (!stabil) { stabilSejak = -1L; return Kejadian.TIDAK_ADA }

        if (stabilSejak < 0) stabilSejak = now
        val butuh = if (dekat) Konfig.ELUS_BUTUH_DEKAT_MS else Konfig.ELUS_BUTUH_MS
        if (now - stabilSejak >= butuh) {
            cooldownSampai = now + Konfig.COOLDOWN_ELUS_MS
            stabilSejak = -1L
            return Kejadian.ELUS
        }
        return Kejadian.TIDAK_ADA
    }

    private fun prosesKalibrasi(rata: Float, now: Long): Kejadian {
        kalTotal += rata
        kalJumlah++
        if (now - kalMulai < Konfig.DURASI_KALIBRASI_MS) return Kejadian.TIDAK_ADA

        kalMulai = -1L
        val r = kalTotal / kalJumlah
        if (r < Konfig.KALIBRASI_MIN_VALID) return Kejadian.KALIBRASI_GAGAL
        batasMin = max(r * 0.3f, Konfig.ELUS_MIN_LANTAI)
        batasMax = r * 3f + 0.1f
        return Kejadian.KALIBRASI_SELESAI
    }
}
