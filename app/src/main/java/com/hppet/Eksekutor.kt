package com.hppet.elus

import android.content.Context
import kotlin.random.Random

/** Menjalankan perintah dan menghasilkan kalimat jawaban. Dipakai oleh suara maupun tombol. */
object Eksekutor {
    fun jalankan(ctx: Context, p: Perintah, memo: TokoMemo, pengomel: Pengomel): String {
        val a = p.aksi
        if (Aksi.MEMO_TULIS in a) {
            if (p.isi.isNullOrBlank()) return "Memonya kosong."
            memo.tambah(p.isi)
            return "Oke, kucatat."
        }
        if (Aksi.MEMO_HAPUS in a) {
            memo.hapusSemua()
            return "Semua memo sudah dihapus."
        }
        if (Aksi.MEMO_BACA in a) return Pelapor.memoBaca(memo.daftar())

        if (Aksi.SELESAI_TUGAS in a) {
            val t = p.isi?.let { DaftarTugas.cari(it) } ?: return "Tugas apa yang sudah selesai?"
            pengomel.selesai(t.id, System.currentTimeMillis())
            return "Oke, ${t.nama} sudah kucatat. Kuingatkan lagi ${t.intervalHari} hari lagi."
        }
        if (Aksi.TUNDA in a) {
            val lama = p.isi == "lama"
            pengomel.tunda(System.currentTimeMillis(), if (lama) Konfig.TUNDA_NGOMEL_LAMA_MS else Konfig.TUNDA_NGOMEL_MS)
            return if (lama) "Baik, aku diam dulu selama 12 jam." else "Baik, aku diam dulu selama 3 jam."
        }
        if (Aksi.PERAWATAN in a) return pengomel.ringkasan(InfoHp.kondisi(ctx))
        if (Aksi.NGOMEL in a) {
            val o = pengomel.paksa(InfoHp.kondisi(ctx))
            return o?.teks ?: Ucapan.ambil(Kategori.NGOMEL_ISENG, Random.Default)
        }

        if (Aksi.LAPORAN in a) {
            return Pelapor.laporan(InfoHp.baterai(ctx), InfoHp.ram(ctx), InfoHp.suhu(ctx))
        }

        val bagian = ArrayList<String>()
        if (Aksi.BATERAI in a) bagian.add(Pelapor.baterai(InfoHp.baterai(ctx)))
        if (Aksi.RAM in a) bagian.add(Pelapor.ram(InfoHp.ram(ctx)))
        if (Aksi.SUHU_CPU in a || Aksi.SUHU_GPU in a) {
            bagian.add(Pelapor.suhu(InfoHp.suhu(ctx), Aksi.SUHU_CPU in a, Aksi.SUHU_GPU in a))
        }
        return if (bagian.isEmpty()) "Aku belum paham." else bagian.joinToString(" ")
    }
}
