HP Elus - HP tanpa wajah dengan perilaku ala robot Vector

STRUKTUR KODE (app/src/main/java/com/hppet/elus)
  -- suara & fitur HP --
  NamaHp.kt         nama panggilan = nama perangkat HP itu sendiri (bisa diganti di aplikasi)
  Bahasa.kt         pencocok nama yang toleran salah dengar (redmy ~ redmi)
  Perintah.kt       pengurai perintah: baterai, RAM, suhu CPU/GPU, laporan, memo
  SesiSuara.kt      alur: "<nama> <perintah>" atau "<nama>" -> "Ya?" -> perintah
  Pendengar.kt      SpeechRecognizer yang mendengar terus (dijeda saat HP bicara)
  InfoHp.kt         pembaca baterai, RAM, dan suhu (/sys/class/thermal)
  Termal.kt         pengolah angka suhu CPU/GPU
  Pelapor.kt        pembuat kalimat jawaban
  TokoMemo.kt       penyimpan memo
  Eksekutor.kt      menjalankan perintah (dipakai suara dan tombol)
  -- perawatan rutin & ngomel --
  Perawatan.kt      daftar tugas rutin dan teks omelan tiga tingkat
  Pengomel.kt       logika perawatan & ngomel (murni, bisa diuji)
  PenyimpanPrefs.kt penyimpan status agar bertahan saat HP dimulai ulang
  PenerimaBoot.kt   menyalakan pendamping setelah HP menyala
  -- perilaku Vector --
  Konfig.kt         semua angka yang bisa disetel
  Model.kt          Suasana, Masukan, Pola getar, Reaksi
  StatistikGetar.kt penyaring akselerometer (gravitasi, simpangan, jendela)
  DetektorElus.kt   elus, bantingan, kalibrasi
  DetektorGerak.kt  jatuh bebas, diangkat, ditaruh, terbalik
  DetektorCahaya.kt gelap/terang
  Kepribadian.kt    otak: suasana hati, bosan, ngantuk, tidur-bangun, ocehan
  Ucapan.kt         kumpulan kalimat per situasi
  PetService.kt     sensor, getar, suara (nada ikut suasana), notifikasi
  MainActivity.kt   tombol: Kalibrasi, Mulai, Berhenti, Suara nyala/mati, Hemat baterai

PERINTAH SUARA (nyalakan lewat tombol "Perintah suara" di aplikasi)
  Panggil dengan nama HP-mu, misalnya HP bernama "Redmi Note 10":
    "Redmi, cek baterai"        -> persen, status cas, suhu baterai
    "Redmi, cek RAM"            -> RAM terpakai / total / sisa
    "Redmi, suhu CPU" / "suhu GPU" / "cek suhu"
    "Redmi, laporan"            -> baterai + RAM + suhu sekaligus
    "Redmi, catat beli susu"    -> simpan memo (kalimat "catat" saja -> ditanya isinya)
    "Redmi, baca memo" / "hapus memo"
    "Redmi" saja -> dijawab "Ya?", lalu ucapkan perintahnya dalam 8 detik
  Boleh juga "cek baterai dong, Redmi" (nama di belakang) dan beberapa topik sekaligus
  ("cek baterai dan RAM"). Nama bisa diganti di aplikasi (kolom Nama panggilan).
  Dipanggil lewat suara akan membangunkan HP yang sedang tidur.
  Semua perintah juga ada sebagai tombol di aplikasi (tanpa mikrofon).
  Jawaban tampil di notifikasi dan diucapkan (kecuali Suara bicara dimatikan).

PERAWATAN RUTIN & NGOMEL (aktif selama aplikasi berjalan; pemeriksaan tiap 3 menit)
  Otomatis (tanpa perlu diberi tahu):
    Belum restart 7 hari          -> "Restart dong!"
    Sisa penyimpanan <= 10%        -> ngomel hapus file
    Dicas sampai 85%               -> "Cabut charger-nya" (maks 3x per sesi cas)
    Sudah 100% dan masih dicas 1 jam -> ngomel
    Baterai >= 40 C saat dicas     -> ngomel panas
  Tugas rutin (kamu yang melakukan, lalu bilang sudah):
    bersihkan layar & casing (7 hari), perbarui aplikasi (14), hapus sampah & cache (14),
    bersihkan port charger (30), cadangkan foto & data (30).
    Hitungan dimulai sejak aplikasi pertama dijalankan.
  Makin sering diabaikan, omelan naik tingkat: sopan -> tegas -> ngambek. Beres = tingkat turun.
  Agar tidak menyebalkan: diam jam 22.00-06.00, jeda minimal 30 menit antar omelan,
  maksimal 4 omelan per hari, tugas bergiliran, dan bisa ditunda.
  Perintah suara / tombol:
    "Redmi, cek perawatan"          -> daftar yang perlu perhatian
    "Redmi, sudah bersihkan layar"  -> tandai selesai (juga: port, update, backup, sampah)
    "Redmi, ngomel dong"            -> ngomelin sekarang (atau omelan iseng bila semua aman)
    "Redmi, jangan ngomel"          -> diam 3 jam ("... hari ini" -> 12 jam)
  Tombol "Ngomel perawatan" di aplikasi mematikan/menyalakan semua omelan perawatan.
  Catatan: pengomel hanya jalan saat aplikasi aktif. Agar jalan otomatis setelah HP
  dinyalakan perlu fitur "mulai saat boot" (belum ada).

MULAI OTOMATIS SAAT HP MENYALA
  - Aktif jika tombol "Mulai otomatis saat HP menyala" menyala (bawaan: nyala) DAN terakhir
    kali pendamping sedang berjalan. Kalau kamu menekan Berhenti, ia tidak menyala sendiri
    setelah restart sampai kamu menekan Mulai lagi.
  - Android hanya mengirim sinyal boot ke aplikasi yang sudah pernah dibuka sekali.
  - Menyala diam-diam (tanpa sapaan). Perawatan, sensor, dan ngomel langsung jalan.
  - Perintah suara menunggu: Android melarang mikrofon dimulai dari latar belakang saat boot.
    Buka aplikasi sekali setelah HP menyala, suara pulih otomatis.
  - Di HP Xiaomi/Redmi, Oppo, Vivo, Realme, dll: buka "Pengaturan aplikasi (izin mulai
    otomatis)" lalu izinkan "Mulai otomatis" dan set hemat baterai ke "Tanpa batasan".
    Tanpa ini, pabrikan sering memblokir mulai otomatis.

CATATAN SUARA & SUHU
  - Mendengar terus-menerus memakai mikrofon dan layanan suara Google: lebih boros baterai,
    dan sebagian HP berbunyi "bip" tiap kali mulai mendengar. Matikan bila tidak perlu.
  - Suhu CPU/GPU tidak punya API resmi Android. Aplikasi mencoba membaca
    /sys/class/thermal, tidak semua HP mengizinkan. Kalau tidak terbaca, HP akan bilang
    terus terang dan memberi status termal serta suhu baterai sebagai gantinya.
  - Angka suhu yang dibaca adalah zona terpanas dari tiap jenis (CPU/GPU).

PERILAKU
  Dielus/dipegang lembut  -> senang, mendengkur (getar pelan), bergumam
  Dibanting/diguncang     -> kesal, ngomel
  Jatuh bebas             -> takut, "Aaaah!", lalu kesal kalau membentur
  Diangkat dari meja      -> kadang berkomentar; kalau sedang tidur, terbangun
  Ditaruh kembali         -> kadang berkomentar
  Dibawa layar menghadap bawah 4 dtk -> protes "kebalik!", lega saat dibalik
  Gelap + tergeletak 20 dtk -> tidur; terang -> bangun (siang hari)
  Jam 22.00-06.00         -> ngantuk, tidur kalau sepi 1 menit, bangun sendiri pagi hari
  Sepi 10 menit -> bosan; 30 menit -> ngantuk; 2 menit kemudian tidur
  Celoteh sendiri tiap 5-12 menit saat terjaga (tidak di jam tenang)
  Dicas -> senang "makan"; dicabut -> "yuk jalan"; baterai rendah -> "lapar"
  Di saku (gelap + bergerak) tidak akan tidur atau cerewet.
  Nada dan kecepatan suara berubah sesuai suasana (senang tinggi, ngantuk rendah-lambat).

CARA BUILD (tanpa Android Studio): GitHub Actions
  1. Buat repo kosong di GitHub (boleh Private).
  2. Buat token: GitHub > Settings > Developer settings > Personal access tokens
     (classic), centang "repo" DAN "workflow" (workflow wajib supaya file build bisa diunggah).
  3. Isi proyek ini harus berada di ROOT repo: settings.gradle, build.gradle, app/,
     dan folder .github/ ada di level paling atas, bukan di dalam folder HpPetElus.
  4. Commit dan push dari SPCK Editor (atau unggah lewat browser).
  5. Buka tab Actions di repo: build berjalan sendiri (sekitar 3-6 menit).
  6. Selesai: buka Releases > "APK terbaru" > unduh app-debug.apk, lalu pasang.
  Jika build gagal: buka run yang merah > langkah "Build APK debug" > salin baris error.
  Tombol "Run workflow" di tab Actions menjalankan build ulang tanpa commit baru.
  Opsi lain: Android Studio (Sync Gradle, Build > Build APK; perlu Gradle 8.7+, SDK 34).

CARA PAKAI
  1. Kalibrasi: pegang HP lembut 5 detik (gagal bila HP tergeletak).
  2. Mulai, lalu simpan HP.
  3. Tombol "Suara" mematikan suara (tetap bergetar).
  4. Izinkan jalan terus di pengaturan hemat baterai.

TUNING (Konfig.kt)
  Salah deteksi "diangkat" di meja -> naikkan ANGKAT_RATA / ANGKAT_PUNCAK
  Tidak terdeteksi tergeletak    -> naikkan DIAM_RATA / DIAM_PUNCAK
  Terlalu cerewet                -> naikkan CELOTEH_MIN_MS
  Boros baterai                  -> PAKAI_WAKE_LOCK = false (sensor bisa berhenti saat layar mati)
  Jam tidur/bangun               -> JAM_TIDUR, JAM_BANGUN

VALIDASI
  Struktur, referensi antar-file, dan manifest diperiksa. Seluruh logika (deteksi dan
  kepribadian) disimulasikan dengan data sensor sintetis dalam 14 skenario.
  Belum dikompilasi dengan Kotlin dan belum dites di HP sungguhan.
  Perintah suara, pencocokan nama HP, pengurai perintah, pembaca suhu, kalimat jawaban,
  dan memo diuji dengan 90+ pemeriksaan, serta logika perawatan & ngomel dengan 50+ pemeriksaan
  (simulasi 45 hari, sesi cas, jam tenang, tunda), pada cerminan logikanya.
  Mulai otomatis: tabel jenis layanan semua versi Android (boot tidak pernah memakai mikrofon),
  keputusan boot, dan alur hidup-mati divalidasi; receiver boot sendiri belum bisa diuji di sini. Bagian yang memakai API
  Android (mikrofon, SpeechRecognizer, pembacaan /sys, notifikasi) belum bisa diuji di sini.
  Belum ada: bereaksi pada suara keras/tepukan.
