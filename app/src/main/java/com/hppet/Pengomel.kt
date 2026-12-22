package com.hppet.elus

import kotlin.math.min
import kotlin.math.roundToInt

/** Penyimpan angka sederhana (kunci -> Long). Di Android memakai SharedPreferences. */
interface Penyimpan {
    fun ambil(kunci: String, bawaan: Long): Long
    fun taruh(kunci: String, nilai: Long)
}

/** Potret kondisi HP saat pemeriksaan. [nowMs] adalah waktu nyata (epoch), [hari] nomor hari lokal. */
class Kondisi(
    val nowMs: Long,
    val hari: Long,
    val jam: Int,
    val uptimeMs: Long,
    val bebasPersen: Int,
    val persen: Int,
    val terhubung: Boolean,
    val penuh: Boolean,
    val mengisi: Boolean,
    val suhuBateraiC: Float?
)

class Omelan(val id: String, val teks: String, val tingkat: Int)

/**
 * Perawatan rutin dan omelannya. Logika murni (tanpa API Android).
 *
 * Aturan agar tidak menyebalkan: diam di jam tenang, jeda minimal antar omelan, batas per hari,
 * omelan cas dibatasi per sesi cas, dan bisa ditunda. Makin sering diabaikan, tingkat omelan naik
 * (sopan -> tegas -> ngambek) dan turun lagi begitu masalahnya beres.
 */
class Pengomel(private val s: Penyimpan) {

    companion object {
        private const val HARI_MS = 86_400_000L
        private const val TUNDA = "tunda_semua"
        private const val OMEL_TERAKHIR = "omel_terakhir"
        private const val HARI_NOMOR = "hari_nomor"
        private const val HARI_HITUNG = "hari_hitung"
        private const val PENUH_SEJAK = "penuh_sejak"
        private const val PANAS = "panas_aktif"
    }

    private class Kand(val id: String, val jeda: Long, val batasSesi: Boolean)

    // ---------- aksi dari pengguna ----------

    fun selesai(id: String, nowMs: Long) {
        s.taruh("selesai_$id", nowMs)
        s.taruh("n_$id", 0L)
        s.taruh("t_$id", 0L)
    }

    fun tunda(nowMs: Long, ms: Long) {
        s.taruh(TUNDA, nowMs + ms)
    }

    // ---------- kondisi ----------

    private fun jamTenang(jam: Int) = jam >= Konfig.JAM_TIDUR || jam < Konfig.JAM_BANGUN

    private fun ruangPenuh(k: Kondisi) = k.bebasPersen in 0..Konfig.PENYIMPANAN_PENUH_PERSEN

    private fun perluRestart(k: Kondisi) = k.uptimeMs >= Konfig.RESTART_SETELAH_HARI * HARI_MS

    private fun casPanas(k: Kondisi) = k.terhubung && s.ambil(PANAS, 0L) == 1L

    private fun casLama(k: Kondisi): Boolean {
        val sejak = s.ambil(PENUH_SEJAK, 0L)
        return k.terhubung && (k.persen >= 100 || k.penuh) && sejak != 0L &&
            k.nowMs - sejak >= Konfig.CAS_LAMA_MENIT * 60_000L
    }

    private fun batasCas(k: Kondisi) =
        k.terhubung && k.mengisi && k.persen >= Konfig.BATAS_CAS_PERSEN && k.persen < 100

    private fun terlambatMs(t: Tugas, k: Kondisi): Long =
        k.nowMs - s.ambil("selesai_${t.id}", k.nowMs) - t.intervalHari * HARI_MS

    /** Menjaga status dan mengatur ulang hitungan saat masalah sudah beres. */
    private fun perbarui(k: Kondisi) {
        for (t in DaftarTugas.semua) {
            if (s.ambil("selesai_${t.id}", 0L) == 0L) s.taruh("selesai_${t.id}", k.nowMs)   // mulai dihitung sekarang
        }
        if (!k.terhubung) {
            for (id in listOf("cas_panas", "cas_lama", "batas_cas")) s.taruh("n_$id", 0L)
            s.taruh(PENUH_SEJAK, 0L)
            s.taruh(PANAS, 0L)
        } else {
            if (k.persen < 100 && !k.penuh) {
                s.taruh(PENUH_SEJAK, 0L)
                s.taruh("n_cas_lama", 0L)
            } else if (s.ambil(PENUH_SEJAK, 0L) == 0L) {
                s.taruh(PENUH_SEJAK, k.nowMs)
            }
            val c = k.suhuBateraiC
            if (c != null) {
                if (c >= Konfig.CAS_PANAS_C) {
                    s.taruh(PANAS, 1L)
                } else if (c < Konfig.CAS_PANAS_PULIH_C && s.ambil(PANAS, 0L) == 1L) {
                    s.taruh(PANAS, 0L)
                    s.taruh("n_cas_panas", 0L)
                }
            }
        }
        if (!ruangPenuh(k)) s.taruh("n_ruang", 0L)
        if (!perluRestart(k)) s.taruh("n_restart", 0L)
    }

    /** Masalah yang sedang aktif, urut dari paling mendesak. */
    private fun kandidat(k: Kondisi): List<Kand> {
        val a = ArrayList<Kand>()
        if (casPanas(k)) a.add(Kand("cas_panas", Konfig.JEDA_CAS_PANAS_MS, true))
        if (ruangPenuh(k)) a.add(Kand("ruang", Konfig.JEDA_HARIAN_MS, false))
        if (casLama(k)) a.add(Kand("cas_lama", Konfig.JEDA_CAS_LAMA_MS, true))
        if (batasCas(k)) a.add(Kand("batas_cas", Konfig.JEDA_CAS_BATAS_MS, true))
        if (perluRestart(k)) a.add(Kand("restart", Konfig.JEDA_HARIAN_MS, false))
        // tugas rutin bergiliran: yang paling lama tidak diomeli didahulukan, lalu yang paling telat
        DaftarTugas.semua
            .filter { terlambatMs(it, k) >= 0 }
            .sortedWith(compareBy<Tugas>({ s.ambil("t_${it.id}", 0L) }, { -terlambatMs(it, k) }))
            .forEach { a.add(Kand(it.id, Konfig.JEDA_HARIAN_MS, false)) }
        return a
    }

    // ---------- pemeriksaan ----------

    /** Dipanggil berkala. Mengembalikan paling banyak satu omelan, atau null. */
    fun periksa(k: Kondisi): Omelan? {
        perbarui(k)
        if (jamTenang(k.jam)) return null
        if (k.nowMs < s.ambil(TUNDA, 0L)) return null
        if (k.nowMs - s.ambil(OMEL_TERAKHIR, 0L) < Konfig.NGOMEL_JEDA_ANTAR_MS) return null
        if (s.ambil(HARI_NOMOR, -1L) != k.hari) {
            s.taruh(HARI_NOMOR, k.hari)
            s.taruh(HARI_HITUNG, 0L)
        }
        if (s.ambil(HARI_HITUNG, 0L) >= Konfig.NGOMEL_MAKS_PER_HARI) return null

        for (c in kandidat(k)) {
            val n = s.ambil("n_${c.id}", 0L)
            if (c.batasSesi && n >= Konfig.NGOMEL_SESI_MAKS) continue
            if (k.nowMs - s.ambil("t_${c.id}", 0L) < c.jeda) continue
            val tingkat = min(n, 2L).toInt()
            s.taruh("n_${c.id}", n + 1)
            s.taruh("t_${c.id}", k.nowMs)
            s.taruh(OMEL_TERAKHIR, k.nowMs)
            s.taruh(HARI_HITUNG, s.ambil(HARI_HITUNG, 0L) + 1)
            return Omelan(c.id, TeksOmelan.ambil(c.id, tingkat), tingkat)
        }
        return null
    }

    /** Diminta pengguna ("ngomel dong"): abaikan jeda dan jam tenang, tanpa mengubah hitungan. */
    fun paksa(k: Kondisi): Omelan? {
        perbarui(k)
        val c = kandidat(k).firstOrNull() ?: return null
        val tingkat = min(s.ambil("n_${c.id}", 0L), 2L).toInt()
        return Omelan(c.id, TeksOmelan.ambil(c.id, tingkat), tingkat)
    }

    /** Ringkasan semua yang perlu perhatian, untuk "cek perawatan". */
    fun ringkasan(k: Kondisi): String {
        perbarui(k)
        val a = ArrayList<String>()
        if (casPanas(k)) a.add("baterai panas ${(k.suhuBateraiC ?: 0f).roundToInt()} derajat saat dicas")
        if (ruangPenuh(k)) a.add("ruang penyimpanan tinggal ${k.bebasPersen} persen")
        if (casLama(k)) a.add("charger masih terpasang padahal sudah penuh")
        if (batasCas(k)) a.add("baterai sudah ${k.persen} persen, sebaiknya cabut charger")
        if (perluRestart(k)) a.add("belum di-restart ${k.uptimeMs / HARI_MS} hari")
        for (t in DaftarTugas.semua.sortedByDescending { terlambatMs(it, k) }) {
            val telat = terlambatMs(t, k)
            if (telat >= 0) {
                val hari = telat / HARI_MS
                a.add(if (hari >= 1) "${t.nama}, terlambat $hari hari" else "${t.nama}, sudah jatuh tempo")
            }
        }
        if (a.isEmpty()) return "Semua perawatan aman. Tidak ada yang perlu dilakukan sekarang."
        return "Perlu perhatian: " + a.joinToString("; ") + "."
    }
}
