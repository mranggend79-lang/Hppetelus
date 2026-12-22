package com.hppet.elus

/** Tugas perawatan rutin yang harus dilakukan manusia; ditandai selesai lewat suara atau tombol. */
class Tugas(val id: String, val nama: String, val intervalHari: Int, val kata: Set<String>)

object DaftarTugas {
    val semua: List<Tugas> = listOf(
        Tugas("port", "bersihkan port charger", 30, setOf("port", "colokan", "lubang")),
        Tugas("layar", "bersihkan layar dan casing", 7, setOf("layar", "casing", "bodi")),
        Tugas("update", "perbarui aplikasi dan sistem", 14, setOf("update", "perbarui", "pembaruan")),
        Tugas("backup", "cadangkan foto dan data", 30, setOf("backup", "cadangan", "cadangkan")),
        Tugas("sampah", "hapus file sampah dan cache", 14, setOf("sampah", "cache"))
    )

    fun cari(id: String): Tugas? = semua.firstOrNull { it.id == id }
}

/** Omelan tiga tingkat: sopan, tegas, ngambek. Makin sering diabaikan, makin galak. */
object TeksOmelan {
    private val teks: Map<String, List<String>> = mapOf(
        "restart" to listOf(
            "HP-mu sudah lama tidak di-restart. Restart sebentar ya, biar segar.",
            "Sudah seminggu lebih aku tidak di-restart. Nanti lemot, lho!",
            "Restart dong! Aku sudah pegal menyala terus!"
        ),
        "ruang" to listOf(
            "Ruang penyimpananku tinggal sedikit. Hapus file yang tidak perlu ya.",
            "Penyimpanan hampir penuh! Hapus foto atau aplikasi yang tidak dipakai.",
            "Penuh! Aku sesak! Hapus sesuatu sekarang!"
        ),
        "batas_cas" to listOf(
            "Baterai sudah cukup, cabut charger-nya ya. Biar awet.",
            "Masih dicas terus. Cabut dong, nanti baterai cepat rusak.",
            "Cabut charger-nya! Aku kekenyangan!"
        ),
        "cas_lama" to listOf(
            "Sudah penuh dari tadi. Cabut charger-nya ya.",
            "Aku sudah penuh satu jam lebih! Jangan dicas terus.",
            "Penuh, penuh, penuh! Cabut charger-nya sekarang!"
        ),
        "cas_panas" to listOf(
            "Aku agak hangat waktu dicas. Pindahkan ke tempat sejuk ya.",
            "Kepanasan nih sambil dicas! Jangan ditutup bantal atau ditumpuk.",
            "Panas banget! Cabut dulu charger-nya!"
        ),
        "port" to listOf(
            "Port chargerku mungkin sudah kotor. Bersihkan pakai sikat lembut ya.",
            "Port charger belum dibersihkan lagi. Nanti cas-nya seret, lho.",
            "Duh, port charger masih kotor! Bersihkan sekarang dong!"
        ),
        "layar" to listOf(
            "Layar dan casingku sudah waktunya dilap. Pakai kain mikrofiber ya.",
            "Layarku pasti sudah penuh sidik jari. Lap dong.",
            "Kotor banget! Lap layarku sekarang!"
        ),
        "update" to listOf(
            "Sudah waktunya cek pembaruan aplikasi dan sistem ya.",
            "Pembaruan belum dicek-cek. Nanti ada celah keamanan, lho.",
            "Update dong! Aku ketinggalan zaman nih!"
        ),
        "backup" to listOf(
            "Sudah lama belum mencadangkan foto dan data. Cadangkan ya.",
            "Kalau aku hilang, fotomu ikut hilang. Cadangkan sekarang.",
            "Backup! Sebelum terlambat! Aku serius!"
        ),
        "sampah" to listOf(
            "File sampah dan cache sudah waktunya dibersihkan ya.",
            "Sampahku menumpuk. Bersihkan cache dan file yang tidak perlu.",
            "Penuh sampah! Bersihkan sekarang, aku tidak tahan!"
        )
    )

    fun ambil(id: String, tingkat: Int): String = teks.getValue(id)[tingkat.coerceIn(0, 2)]
}
