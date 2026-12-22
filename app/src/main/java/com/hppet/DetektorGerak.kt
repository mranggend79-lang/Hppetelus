package com.hppet.elus

/**
 * Mendeteksi: jatuh bebas, diangkat dari meja, ditaruh kembali, dan terbalik (saat dibawa).
 * "Tergeletak" = nyaris tanpa getaran (tangan manusia selalu bergetar halus).
 */
class DetektorGerak {
    private var tergeletak = false
    private var dibawa = true           // awalnya belum tahu: anggap dibawa
    private var diamSejak = -1L
    private var jatuhSejak = -1L
    private var cooldownJatuh = 0L
    private var terbalikSejak = -1L
    private var terbalik = false

    fun proses(s: StatistikGetar, now: Long): Masukan? {
        // 1. jatuh bebas: percepatan total mendekati nol
        if (s.mag < Konfig.JATUH_MAG) {
            if (jatuhSejak < 0) jatuhSejak = now
            if (now - jatuhSejak >= Konfig.JATUH_BUTUH_MS && now >= cooldownJatuh) {
                cooldownJatuh = now + Konfig.JATUH_COOLDOWN_MS
                jatuhSejak = -1L
                tergeletak = false
                dibawa = true
                diamSejak = -1L
                terbalikSejak = -1L
                return Masukan.JATUH
            }
        } else {
            jatuhSejak = -1L
        }
        if (!s.siap) return null

        val diam = s.rata < Konfig.DIAM_RATA && s.puncak < Konfig.DIAM_PUNCAK

        // 2. sedang tergeletak: tunggu sampai diangkat
        if (tergeletak) {
            if (!diam && s.rata > Konfig.ANGKAT_RATA &&
                s.puncak > Konfig.ANGKAT_PUNCAK && s.puncak <= Konfig.KASAR_PUNCAK) {
                tergeletak = false
                dibawa = true
                diamSejak = -1L
                return Masukan.DIANGKAT
            }
            return null
        }

        // 3. diam cukup lama = ditaruh
        if (diam) {
            if (diamSejak < 0) diamSejak = now
            if (now - diamSejak >= Konfig.DIAM_BUTUH_MS) {
                tergeletak = true
                dibawa = false
                diamSejak = -1L
                terbalikSejak = -1L
                terbalik = false
                return Masukan.DITARUH
            }
        } else {
            diamSejak = -1L
        }

        // 4. terbalik: layar menghadap bawah selama dibawa
        if (!terbalik) {
            if (s.gz < Konfig.TERBALIK_Z) {
                if (terbalikSejak < 0) terbalikSejak = now
                if (now - terbalikSejak >= Konfig.TERBALIK_BUTUH_MS) {
                    terbalik = true
                    terbalikSejak = -1L
                    return Masukan.TERBALIK
                }
            } else {
                terbalikSejak = -1L
            }
        } else if (s.gz > Konfig.TEGAK_Z) {
            terbalik = false
            return Masukan.TEGAK_LAGI
        }
        return null
    }
}
