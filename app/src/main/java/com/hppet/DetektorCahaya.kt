package com.hppet.elus

/** Gelap/terang dengan histeresis supaya tidak bolak-balik di sekitar ambang. */
class DetektorCahaya {
    private var gelap: Boolean? = null

    fun proses(lux: Float): Masukan? {
        val g = gelap
        if (g == null) {
            gelap = lux < Konfig.GELAP_LUX
            return if (gelap == true) Masukan.GELAP else null
        }
        if (!g && lux < Konfig.GELAP_LUX) { gelap = true; return Masukan.GELAP }
        if (g && lux > Konfig.TERANG_LUX) { gelap = false; return Masukan.TERANG }
        return null
    }
}
