package com.hppet.elus

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Menyaring data akselerometer: estimasi gravitasi (low-pass), simpangan terhadapnya,
 * serta rata-rata dan puncak simpangan dalam jendela geser.
 */
class StatistikGetar {
    private val buf = FloatArray(Konfig.UKURAN_JENDELA)
    private var isi = 0
    private var idx = 0
    private var mulai = false
    private var gMag = 0f

    var mag = 0f          // percepatan total sesaat
        private set
    var gx = 0f           // vektor gravitasi (tersaring)
        private set
    var gy = 0f
        private set
    var gz = 0f
        private set
    var rata = 0f         // rata-rata simpangan dalam jendela
        private set
    var puncak = 0f       // simpangan terbesar dalam jendela
        private set

    val siap: Boolean get() = isi >= buf.size

    fun tambah(x: Float, y: Float, z: Float) {
        mag = sqrt(x * x + y * y + z * z)
        if (!mulai) { gMag = mag; gx = x; gy = y; gz = z; mulai = true }
        val a = Konfig.ALPHA_GRAVITASI
        gMag += a * (mag - gMag)
        gx += a * (x - gx); gy += a * (y - gy); gz += a * (z - gz)

        buf[idx] = abs(mag - gMag)
        idx = (idx + 1) % buf.size
        if (isi < buf.size) isi++
        if (!siap) return

        var total = 0f
        var p = 0f
        for (v in buf) { total += v; if (v > p) p = v }
        rata = total / buf.size
        puncak = p
    }
}
