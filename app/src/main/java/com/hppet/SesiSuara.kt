package com.hppet.elus

/** Hasil satu ucapan: perintah yang dijalankan dan/atau kalimat balasan. */
class Hasil(val perintah: Perintah?, val balas: String?, val dipanggil: Boolean)

/**
 * Alur percakapan: sebut nama HP lalu perintah (satu kalimat), atau sebut nama saja,
 * dijawab "Ya?", lalu ucapkan perintahnya dalam beberapa detik.
 */
class SesiSuara {
    private enum class Tahap { DIAM, TUNGGU_PERINTAH, TUNGGU_ISI }

    private var tahap = Tahap.DIAM
    private var batas = 0L

    /** Nama HP yang dipakai untuk memanggil. */
    var nama: String = ""

    /** null = abaikan (bukan untuk HP ini). */
    fun proses(kandidat: List<String>, now: Long): Hasil? {
        if (kandidat.isEmpty()) return null
        if (tahap != Tahap.DIAM && now > batas) tahap = Tahap.DIAM

        if (tahap == Tahap.TUNGGU_ISI) {
            tahap = Tahap.DIAM
            val isi = Bahasa.normal(kandidat[0])
            if (isi.isEmpty()) return Hasil(null, "Tidak terdengar. Coba lagi.", false)
            return Hasil(Perintah(setOf(Aksi.MEMO_TULIS), isi), null, false)
        }

        if (tahap == Tahap.TUNGGU_PERINTAH) {
            for (k in kandidat) {
                val p = Pengurai.urai(Bahasa.sisaSetelahNama(k, nama) ?: k)
                if (!p.kosong) return selesai(p, now, false)
            }
            tahap = Tahap.DIAM
            return Hasil(null, "Maaf, aku belum paham.", false)
        }

        for (k in kandidat) {
            val sisa = Bahasa.sisaSetelahNama(k, nama) ?: continue
            val p = Pengurai.urai(sisa)
            if (!p.kosong) return selesai(p, now, true)
            tahap = Tahap.TUNGGU_PERINTAH
            batas = now + Konfig.SUARA_TUNGGU_PERINTAH_MS
            return Hasil(null, "Ya?", true)
        }
        return null
    }

    private fun selesai(p: Perintah, now: Long, dipanggil: Boolean): Hasil {
        if (Aksi.MEMO_TULIS in p.aksi && p.isi == null) {
            tahap = Tahap.TUNGGU_ISI
            batas = now + Konfig.SUARA_TUNGGU_ISI_MS
            return Hasil(null, "Mau dicatat apa?", dipanggil)
        }
        tahap = Tahap.DIAM
        return Hasil(p, null, dipanggil)
    }
}
