package com.hppet.elus

import kotlin.random.Random

/**
 * Otak ala Vector: punya suasana hati, bosan, ngantuk, tidur-bangun sendiri, dan
 * bereaksi pada masukan sensor. Logika murni (tanpa API Android) supaya mudah diuji.
 */
class Kepribadian(private val acak: Random = Random.Default) {

    var suasana = Suasana.NETRAL
        private set

    private var suasanaSampai = 0L          // 0 = tidak ada batas waktu
    private var terakhirInteraksi = 0L
    private var waktuMulai = 0L
    private var celotehBerikut = 0L
    private var dibawa = true               // belum tahu di awal: anggap dibawa
    private var dicas = false
    private var gelap = false
    private var gelapSejak = -1L
    private var terbalik = false
    private var tidurMalam = false

    fun setDicas(nilai: Boolean) { dicas = nilai }

    fun mulai(now: Long, jam: Int): Reaksi {
        waktuMulai = now
        terakhirInteraksi = now
        jadwalCeloteh(now)
        return if (jamTenang(jam)) {
            atur(Suasana.NGANTUK, 0L)
            Reaksi(Ucapan.ambil(Kategori.SAPA_NGANTUK, acak), Pola.NGANTUK, Suasana.NGANTUK)
        } else {
            atur(Suasana.SENANG, now + Konfig.SENANG_MS)
            Reaksi(Ucapan.ambil(Kategori.SAPA, acak), Pola.SENANG, Suasana.SENANG)
        }
    }

    fun masuk(m: Masukan, now: Long, jam: Int): Reaksi? {
        val tidur = suasana == Suasana.TIDUR
        return when (m) {
            Masukan.ELUS -> {
                catat(now)
                if (tidur) {
                    // tetap tidur, hanya mendengkur; kadang mengigau
                    val teks = if (acak.nextFloat() < 0.3f) Ucapan.ambil(Kategori.ELUS_TIDUR, acak) else null
                    Reaksi(teks, Pola.DENGKUR, Suasana.TIDUR)
                } else {
                    atur(Suasana.SENANG, now + Konfig.SENANG_MS)
                    Reaksi(Ucapan.ambil(Kategori.ELUS, acak), Pola.DENGKUR, Suasana.SENANG)
                }
            }
            Masukan.KASAR -> {
                val kat = if (tidur) Kategori.KASAR_TIDUR else Kategori.KASAR
                terjaga(now, Suasana.KESAL, now + Konfig.KESAL_MS)
                Reaksi(Ucapan.ambil(kat, acak), Pola.KESAL, Suasana.KESAL)
            }
            Masukan.DIANGKAT -> {
                dibawa = true
                if (tidur) {
                    terjaga(now, Suasana.NETRAL, 0L)
                    Reaksi(Ucapan.ambil(Kategori.ANGKAT_TIDUR, acak), Pola.KAGET, Suasana.NETRAL)
                } else {
                    catat(now)
                    if (acak.nextFloat() < 0.5f) Reaksi(Ucapan.ambil(Kategori.ANGKAT, acak), Pola.PENDEK, suasana)
                    else null
                }
            }
            Masukan.DITARUH -> {
                dibawa = false
                terbalik = false
                if (gelap && !tidur) gelapSejak = now
                if (tidur) {
                    null
                } else {
                    catat(now)
                    if (now - waktuMulai < Konfig.DIAM_SAPA_MS || acak.nextFloat() >= 0.5f) null
                    else Reaksi(Ucapan.ambil(Kategori.TARUH, acak), Pola.PENDEK, suasana)
                }
            }
            Masukan.JATUH -> {
                terjaga(now, Suasana.TAKUT, now + Konfig.TAKUT_MS)
                Reaksi(Ucapan.ambil(Kategori.JATUH, acak), Pola.KAGET, Suasana.TAKUT)
            }
            Masukan.TERBALIK -> {
                if (tidur || suasana == Suasana.NGANTUK) {
                    null
                } else {
                    terbalik = true
                    atur(Suasana.KESAL, now + Konfig.KESAL_MS)
                    Reaksi(Ucapan.ambil(Kategori.TERBALIK, acak), Pola.KESAL, Suasana.KESAL)
                }
            }
            Masukan.TEGAK_LAGI -> {
                if (!terbalik) {
                    null
                } else {
                    terbalik = false
                    if (tidur) {
                        null
                    } else {
                        atur(Suasana.NETRAL, 0L)
                        Reaksi(Ucapan.ambil(Kategori.TEGAK, acak), Pola.PENDEK, Suasana.NETRAL)
                    }
                }
            }
            Masukan.GELAP -> {
                gelap = true
                if (!tidur && !dibawa) gelapSejak = now
                null
            }
            Masukan.TERANG -> {
                gelap = false
                gelapSejak = -1L
                if (tidur && !jamTenang(jam)) {
                    terjaga(now, Suasana.NETRAL, 0L)
                    Reaksi(Ucapan.ambil(Kategori.BANGUN, acak), Pola.SENANG, Suasana.NETRAL)
                } else {
                    null
                }
            }
            Masukan.DICAS -> {
                dicas = true
                if (tidur) {
                    null
                } else {
                    catat(now)
                    atur(Suasana.SENANG, now + Konfig.SENANG_MS)
                    Reaksi(Ucapan.ambil(Kategori.DICAS, acak), Pola.SENANG, Suasana.SENANG)
                }
            }
            Masukan.DICABUT -> {
                dicas = false
                if (tidur) {
                    null
                } else {
                    catat(now)
                    Reaksi(Ucapan.ambil(Kategori.DICABUT, acak), Pola.PENDEK, suasana)
                }
            }
            Masukan.DIPANGGIL -> {
                // dipanggil lewat suara: bangun jika tidur, dan dihitung sebagai interaksi
                if (tidur) terjaga(now, Suasana.NETRAL, 0L) else catat(now)
                null
            }
            Masukan.BATERAI_RENDAH -> {
                if (tidur || dicas) null
                else Reaksi(Ucapan.ambil(Kategori.LAPAR, acak), Pola.NGANTUK, Suasana.NGANTUK)
            }
        }
    }

    /** Dipanggil tiap detik. */
    fun detak(now: Long, jam: Int): Reaksi? {
        if (suasanaSampai > 0 && now >= suasanaSampai) atur(Suasana.NETRAL, 0L)

        if (suasana == Suasana.TIDUR) {
            // tidur malam: bangun sendiri saat pagi tiba dan tidak gelap
            if (tidurMalam && !jamTenang(jam) && !gelap) {
                terjaga(now, Suasana.NETRAL, 0L)
                return Reaksi(Ucapan.ambil(Kategori.BANGUN, acak), Pola.SENANG, Suasana.NETRAL)
            }
            return null
        }

        val diam = now - terakhirInteraksi

        if (gelap && !dibawa && gelapSejak >= 0 && now - gelapSejak >= Konfig.GELAP_TIDUR_MS) {
            return tidurkan(jam)
        }
        if (jamTenang(jam) && !dibawa && diam >= Konfig.TENANG_TIDUR_MS) return tidurkan(jam)
        if (!dibawa && suasana == Suasana.NGANTUK &&
            diam >= Konfig.NGANTUK_SETELAH_MS + Konfig.TIDUR_SETELAH_NGANTUK_MS) return tidurkan(jam)

        if (!dibawa && suasana != Suasana.NGANTUK && diam >= Konfig.NGANTUK_SETELAH_MS) {
            atur(Suasana.NGANTUK, 0L)
            return Reaksi(Ucapan.ambil(Kategori.NGANTUK, acak), Pola.NGANTUK, Suasana.NGANTUK)
        }
        if (suasana == Suasana.NETRAL && diam >= Konfig.BOSAN_SETELAH_MS) {
            atur(Suasana.BOSAN, 0L)
            return Reaksi(Ucapan.ambil(Kategori.BOSAN, acak), Pola.PENDEK, Suasana.BOSAN)
        }

        if (now >= celotehBerikut) {
            jadwalCeloteh(now)
            if (!jamTenang(jam) &&
                (suasana == Suasana.NETRAL || suasana == Suasana.SENANG || suasana == Suasana.BOSAN)) {
                val kat = when (suasana) {
                    Suasana.SENANG -> Kategori.CELOTEH_SENANG
                    Suasana.BOSAN -> Kategori.CELOTEH_BOSAN
                    else -> Kategori.CELOTEH_NETRAL
                }
                return Reaksi(Ucapan.ambil(kat, acak), Pola.PENDEK, suasana)
            }
        }
        return null
    }

    // ---------- bantu ----------

    private fun atur(s: Suasana, sampai: Long) { suasana = s; suasanaSampai = sampai }

    /** Catat interaksi; interaksi mengusir bosan dan ngantuk. */
    private fun catat(now: Long) {
        terakhirInteraksi = now
        if (suasana == Suasana.BOSAN || suasana == Suasana.NGANTUK) atur(Suasana.NETRAL, 0L)
    }

    /** Bangun (atau tetap terjaga) dengan suasana baru. */
    private fun terjaga(now: Long, s: Suasana, sampai: Long) {
        atur(s, sampai)
        tidurMalam = false
        terakhirInteraksi = now
        gelapSejak = if (gelap && !dibawa) now else -1L
    }

    private fun tidurkan(jam: Int): Reaksi {
        atur(Suasana.TIDUR, 0L)
        tidurMalam = jamTenang(jam)
        gelapSejak = -1L
        return Reaksi(Ucapan.ambil(Kategori.TIDUR, acak), Pola.NGANTUK, Suasana.TIDUR)
    }

    private fun jadwalCeloteh(now: Long) {
        celotehBerikut = now + Konfig.CELOTEH_MIN_MS + acak.nextLong(Konfig.CELOTEH_ACAK_MS)
    }

    private fun jamTenang(jam: Int) = jam >= Konfig.JAM_TIDUR || jam < Konfig.JAM_BANGUN
}
