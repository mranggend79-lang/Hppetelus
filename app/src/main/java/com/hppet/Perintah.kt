package com.hppet.elus

enum class Aksi {
    BATERAI, RAM, SUHU_CPU, SUHU_GPU, LAPORAN, MEMO_TULIS, MEMO_BACA, MEMO_HAPUS,
    SELESAI_TUGAS, TUNDA, PERAWATAN, NGOMEL
}

class Perintah(val aksi: Set<Aksi>, val isi: String? = null) {
    val kosong: Boolean get() = aksi.isEmpty()
}

/** Mengenali perintah dari kalimat (tanpa nama HP). */
object Pengurai {
    private val PEMICU_KUAT = setOf("catat", "catatkan")
    private val PEMICU_LEMAH = setOf("tulis", "tuliskan", "simpan", "simpankan", "tambah", "tambahkan", "buat", "bikin", "bikinkan")
    private val BUANG_AWAL = setOf("memo", "catatan", "bahwa", "baru", "untuk", "ini", "itu")
    private val KATA_TUNDA = setOf("jangan", "tidak", "gak", "nggak", "stop", "berhenti", "diam", "tunda", "nanti", "berisik", "cukup")
    private val KATA_OMEL = setOf("ngomel", "ngomelin", "omelin", "marahin", "cerewet")

    fun urai(teks: String): Perintah {
        val t = Bahasa.kata(teks)
        fun ada(vararg k: String) = k.any { it in t }
        val sebutMemo = ada("memo", "catatan")

        // memo
        if (sebutMemo && ada("hapus", "buang", "bersihkan", "reset")) return Perintah(setOf(Aksi.MEMO_HAPUS))
        val idx = t.indexOfFirst { it in PEMICU_KUAT || (sebutMemo && it in PEMICU_LEMAH) }
        if (idx >= 0) {
            val isi = t.drop(idx + 1).dropWhile { it in BUANG_AWAL }.joinToString(" ")
            return Perintah(setOf(Aksi.MEMO_TULIS), isi.ifEmpty { null })
        }
        if (sebutMemo) return Perintah(setOf(Aksi.MEMO_BACA))

        // perawatan: "sudah <tugas>"
        if (ada("sudah", "udah", "selesai", "beres")) {
            val tugas = DaftarTugas.semua.firstOrNull { tg -> tg.kata.any { it in t } }
            if (tugas != null) return Perintah(setOf(Aksi.SELESAI_TUGAS), tugas.id)
        }

        // info HP: topik spesifik didahulukan, boleh lebih dari satu
        val a = mutableSetOf<Aksi>()
        if (ada("baterai", "batre", "batere", "baterei", "battery", "daya")) a.add(Aksi.BATERAI)
        if (ada("ram", "memori", "memory")) a.add(Aksi.RAM)
        val suhu = ada("suhu", "temperatur", "temperature", "panas", "hangat", "demam")
        val cpu = ada("cpu", "prosesor", "processor")
        val gpu = ada("gpu")
        if (cpu || (suhu && !gpu)) a.add(Aksi.SUHU_CPU)
        if (gpu || (suhu && !cpu)) a.add(Aksi.SUHU_GPU)
        if (a.isNotEmpty()) return Perintah(a)

        // ngomel: kata penyetop menang ("jangan ngomel" = tunda), kalau tidak, ngomel sekarang
        if (t.any { it in KATA_TUNDA }) {
            return Perintah(setOf(Aksi.TUNDA), if (ada("hari", "besok")) "lama" else null)
        }
        if (t.any { it in KATA_OMEL }) return Perintah(setOf(Aksi.NGOMEL))

        if (ada("perawatan", "pemeliharaan", "rawat")) return Perintah(setOf(Aksi.PERAWATAN))

        if (ada("laporan", "status", "kondisi", "semua", "semuanya") ||
            (ada("cek", "periksa") && ada("hp", "ponsel", "telepon"))) {
            return Perintah(setOf(Aksi.LAPORAN))
        }
        return Perintah(emptySet())
    }
}
