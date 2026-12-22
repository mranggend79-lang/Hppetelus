package com.hppet.elus

/**
 * Android tidak punya API resmi untuk suhu CPU/GPU. Cara yang dicoba: membaca
 * /sys/class/thermal/thermal_zone* (tidak semua HP mengizinkan). Bagian ini hanya
 * mengolah pasangan (nama zona, angka mentah) sehingga mudah diuji.
 */
object Termal {
    enum class Jenis { CPU, GPU, LAIN }

    class Hasil(val cpu: Float?, val gpu: Float?)

    private val ABAIKAN = listOf("batt", "skin", "charg", "modem", "wlan", "wifi", "quiet", "xo", "pm8", "bms", "usb")
    private val KATA_CPU = listOf("cpu", "kryo", "apc", "cluster", "big", "little")

    /** Angka mentah bisa berupa derajat, persepuluh, atau milidegree; hasil di luar 5..125 ditolak. */
    fun normalisasi(mentah: Long): Float? {
        val c = when {
            mentah >= 1000 || mentah <= -1000 -> mentah / 1000f
            mentah in 150L..999L -> mentah / 10f
            else -> mentah.toFloat()
        }
        return if (c in 5f..125f) c else null
    }

    fun jenis(tipe: String): Jenis {
        val t = tipe.lowercase()
        if (ABAIKAN.any { it in t }) return Jenis.LAIN
        if ("gpu" in t) return Jenis.GPU
        if (KATA_CPU.any { it in t }) return Jenis.CPU
        return Jenis.LAIN
    }

    /** Ambil yang terpanas dari tiap jenis. */
    fun ringkas(bacaan: List<Pair<String, Long>>): Hasil {
        var cpu: Float? = null
        var gpu: Float? = null
        for ((tipe, mentah) in bacaan) {
            val c = normalisasi(mentah) ?: continue
            when (jenis(tipe)) {
                Jenis.CPU -> if (cpu == null || c > cpu) cpu = c
                Jenis.GPU -> if (gpu == null || c > gpu) gpu = c
                Jenis.LAIN -> Unit
            }
        }
        return Hasil(cpu, gpu)
    }

    /** Teks untuk PowerManager.getCurrentThermalStatus (API 29+). */
    fun teksStatus(status: Int): String? = when (status) {
        0 -> "normal"
        1 -> "sedikit hangat"
        2 -> "hangat"
        3 -> "panas"
        4 -> "sangat panas"
        5 -> "darurat"
        6 -> "kritis"
        else -> null
    }
}
