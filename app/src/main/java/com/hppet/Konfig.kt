package com.hppet.elus

/** Semua angka yang bisa disetel ada di sini. Satuan waktu: milidetik. */
object Konfig {
    // ---------- getaran ----------
    const val UKURAN_JENDELA = 25           // jumlah sampel (~0,5 dtk pada SENSOR_DELAY_GAME)
    const val ALPHA_GRAVITASI = 0.05f       // kecepatan estimasi gravitasi mengikuti

    // ---------- elus ----------
    const val ELUS_MIN = 0.03f              // rata-rata simpangan, sebelum kalibrasi
    const val ELUS_MAX = 0.60f
    const val ELUS_MIN_LANTAI = 0.02f
    const val KASAR_PUNCAK = 6.0f           // simpangan puncak = dibanting/diguncang
    const val ELUS_BUTUH_MS = 1500L
    const val ELUS_BUTUH_DEKAT_MS = 800L    // jika sensor jarak tertutup telapak tangan
    const val COOLDOWN_ELUS_MS = 6000L
    const val COOLDOWN_KASAR_MS = 4000L
    const val DURASI_KALIBRASI_MS = 5000L
    const val KALIBRASI_MIN_VALID = 0.015f  // di bawah ini = HP tergeletak, bukan dipegang

    // ---------- gerak ----------
    const val JATUH_MAG = 2.0f              // percepatan total di bawah ini = jatuh bebas
    const val JATUH_BUTUH_MS = 100L
    const val JATUH_COOLDOWN_MS = 3000L
    const val DIAM_RATA = 0.05f             // dianggap tergeletak jika getaran sekecil ini
    const val DIAM_PUNCAK = 0.12f
    const val DIAM_BUTUH_MS = 1500L
    const val ANGKAT_PUNCAK = 0.5f          // gerakan minimal agar dianggap diangkat
    const val ANGKAT_RATA = 0.12f           // dan harus berlangsung (bukan sentakan sesaat di meja)
    const val TERBALIK_Z = -7.0f            // layar menghadap bawah (saat dibawa)
    const val TEGAK_Z = 5.0f
    const val TERBALIK_BUTUH_MS = 4000L

    // ---------- cahaya (lux) ----------
    const val GELAP_LUX = 3f
    const val TERANG_LUX = 15f

    // ---------- suasana hati & waktu ----------
    const val SENANG_MS = 120_000L
    const val KESAL_MS = 60_000L
    const val TAKUT_MS = 20_000L
    const val BOSAN_SETELAH_MS = 600_000L           // 10 menit tanpa interaksi
    const val NGANTUK_SETELAH_MS = 1_800_000L       // 30 menit tanpa interaksi
    const val TIDUR_SETELAH_NGANTUK_MS = 120_000L
    const val GELAP_TIDUR_MS = 20_000L              // gelap + tergeletak selama ini = tidur
    const val TENANG_TIDUR_MS = 60_000L             // di jam tenang, tidur setelah sepi segini
    const val JAM_TIDUR = 22
    const val JAM_BANGUN = 6
    const val CELOTEH_MIN_MS = 300_000L             // celoteh sendiri tiap 5-12 menit
    const val CELOTEH_ACAK_MS = 420_000L
    const val DIAM_SAPA_MS = 10_000L                // tidak berkomentar "mendarat" tepat setelah start

    // ---------- suara & fitur HP ----------
    const val SUARA_TUNGGU_PERINTAH_MS = 8000L      // setelah "Ya?", tunggu perintah selama ini
    const val SUARA_TUNGGU_ISI_MS = 10_000L         // setelah "Mau dicatat apa?"
    const val SUARA_ULANG_MS = 300L                 // jeda sebelum mendengar lagi
    const val SUARA_BACKOFF_MAKS_MS = 10_000L
    const val MEMO_MAKS = 50
    const val MEMO_DIBACA = 3
    const val BATERAI_RENDAH_PERSEN = 15
    const val RAM_PENUH_PERSEN = 90
    const val SUHU_PANAS_C = 70f

    // ---------- perawatan rutin & ngomel ----------
    const val PERAWATAN_CEK_MENIT = 3               // seberapa sering memeriksa kondisi HP
    const val NGOMEL_JEDA_ANTAR_MS = 1_800_000L     // minimal 30 menit antar omelan apa pun
    const val NGOMEL_MAKS_PER_HARI = 4
    const val NGOMEL_SESI_MAKS = 3                  // omelan cas: paling banyak 3x per sesi cas
    const val TUNDA_NGOMEL_MS = 10_800_000L         // "tunda" = diam 3 jam
    const val TUNDA_NGOMEL_LAMA_MS = 43_200_000L    // "jangan ngomel hari ini" = 12 jam
    const val JEDA_HARIAN_MS = 86_400_000L
    const val JEDA_CAS_BATAS_MS = 900_000L
    const val JEDA_CAS_LAMA_MS = 3_600_000L
    const val JEDA_CAS_PANAS_MS = 1_200_000L
    const val RESTART_SETELAH_HARI = 7
    const val PENYIMPANAN_PENUH_PERSEN = 10         // sisa ruang sebanyak ini atau kurang = ngomel
    const val BATAS_CAS_PERSEN = 85                 // cabut charger di angka ini (baterai awet)
    const val CAS_LAMA_MENIT = 60                   // sudah 100% dan masih dicas selama ini = ngomel
    const val CAS_PANAS_C = 40f
    const val CAS_PANAS_PULIH_C = 38f

    // jaga CPU tetap hidup saat layar mati (lebih boros baterai, tapi sensor tetap jalan)
    const val PAKAI_WAKE_LOCK = true
}
