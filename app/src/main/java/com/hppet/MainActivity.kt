package com.hppet.elus

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var hasil: TextView
    private lateinit var tombolSuara: Button
    private lateinit var tombolSenyap: Button
    private lateinit var tombolNgomel: Button
    private lateinit var tombolBoot: Button
    private lateinit var memo: TokoMemo
    private lateinit var pengomel: Pengomel

    private fun prefs() = getSharedPreferences(PetService.PREFS, Context.MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        memo = TokoMemo.untuk(this)
        pengomel = Pengomel(PenyimpanPrefs(prefs()))
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        val info = TextView(this).apply {
            text = "HP Elus\n\n1. Kalibrasi: pegang HP lembut 5 detik.\n" +
                "2. Mulai, lalu simpan HP.\n" +
                "3. Izinkan jalan terus di pengaturan baterai.\n" +
                "4. Mulai otomatis saat HP menyala: lihat tombol di bawah. Di HP Xiaomi, Oppo, Vivo dan sejenisnya, izinkan juga \"Mulai otomatis\" di pengaturan aplikasi."
            textSize = 16f
        }

        tombolSenyap = Button(this).apply {
            setOnClickListener {
                prefs().edit().putBoolean(PetService.KEY_SENYAP, !prefs().getBoolean(PetService.KEY_SENYAP, false)).apply()
                segarkan()
            }
        }
        tombolSuara = Button(this).apply { setOnClickListener { ubahSuara() } }
        tombolBoot = Button(this).apply {
            setOnClickListener {
                prefs().edit().putBoolean(PetService.KEY_MULAI_BOOT, !prefs().getBoolean(PetService.KEY_MULAI_BOOT, true)).apply()
                segarkan()
            }
        }
        tombolNgomel = Button(this).apply {
            setOnClickListener {
                prefs().edit().putBoolean(PetService.KEY_NGOMEL, !prefs().getBoolean(PetService.KEY_NGOMEL, true)).apply()
                segarkan()
            }
        }

        val namaHp = EditText(this).apply {
            hint = "Nama panggilan HP (kosong = ${NamaHp.deteksi(this@MainActivity)})"
            setText(prefs().getString(NamaHp.KEY, "") ?: "")
            inputType = InputType.TYPE_CLASS_TEXT
        }
        val isiMemo = EditText(this).apply {
            hint = "Isi memo"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        hasil = TextView(this).apply { textSize = 15f; setPadding(0, 16, 0, 16) }

        val pad = (24 * resources.displayMetrics.density).toInt()
        val kolom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, pad, pad, pad)
            addView(info)
            addView(tombol("Kalibrasi (pegang lembut 5 detik)") { kirim(PetService.ACTION_CALIBRATE) })
            addView(tombol("Mulai") { kirim(PetService.ACTION_START) })
            addView(tombol("Berhenti") { kirim(PetService.ACTION_STOP) })
            addView(tombolSenyap)
            addView(tombol("Pengaturan hemat baterai") {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            })
            addView(tombolBoot)
            addView(tombol("Pengaturan aplikasi (izin mulai otomatis)") {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            })

            addView(TextView(context).apply { text = "\nPerintah suara"; textSize = 16f })
            addView(tombolSuara)
            addView(namaHp)
            addView(tombol("Simpan nama panggilan") {
                prefs().edit().putString(NamaHp.KEY, namaHp.text.toString().trim()).apply()
                hasil.text = "Nama panggilan: ${NamaHp.aktif(this@MainActivity)}"
            })

            addView(TextView(context).apply { text = "\nPerawatan rutin"; textSize = 16f })
            addView(tombolNgomel)
            addView(tombol("Cek perawatan") { jalankan("cek perawatan") })
            addView(tombol("Tandai sudah dilakukan...") { pilihTugas() })
            addView(tombol("Ngomel sekarang") { jalankan("ngomel dong") })
            addView(tombol("Tunda omelan 3 jam") { jalankan("tunda") })

            addView(TextView(context).apply { text = "\nFitur HP (sekali tekan)"; textSize = 16f })
            addView(tombol("Cek baterai") { jalankan("cek baterai") })
            addView(tombol("Cek RAM") { jalankan("cek ram") })
            addView(tombol("Suhu CPU dan GPU") { jalankan("cek suhu") })
            addView(tombol("Laporan lengkap") { jalankan("laporan") })
            addView(isiMemo)
            addView(tombol("Simpan memo") {
                val teks = isiMemo.text.toString()
                if (teks.isNotBlank()) {
                    hasil.text = Eksekutor.jalankan(this@MainActivity, Perintah(setOf(Aksi.MEMO_TULIS), teks), memo, pengomel)
                    isiMemo.setText("")
                }
            })
            addView(tombol("Baca memo") { jalankan("baca memo") })
            addView(tombol("Hapus semua memo") { jalankan("hapus memo") })
            addView(hasil)
        }
        setContentView(ScrollView(this).apply { addView(kolom) })
        segarkan()
    }

    override fun onResume() {
        super.onResume()
        // setelah HP menyala, layanan dimulai tanpa mikrofon; membuka aplikasi memulihkan perintah suara
        val p = prefs()
        if (p.getBoolean(PetService.KEY_INGIN_JALAN, false) && p.getBoolean(PetService.KEY_SUARA, false) &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            kirim(PetService.ACTION_ATUR_SUARA)
        }
    }

    private fun jalankan(kalimat: String) {
        hasil.text = Eksekutor.jalankan(this, Pengurai.urai(kalimat), memo, pengomel)
    }

    private fun pilihTugas() {
        val daftar = DaftarTugas.semua
        AlertDialog.Builder(this)
            .setTitle("Sudah dilakukan?")
            .setItems(daftar.map { it.nama }.toTypedArray()) { _, i ->
                hasil.text = Eksekutor.jalankan(this, Perintah(setOf(Aksi.SELESAI_TUGAS), daftar[i].id), memo, pengomel)
            }
            .show()
    }

    private fun segarkan() {
        tombolBoot.text = if (prefs().getBoolean(PetService.KEY_MULAI_BOOT, true))
            "Mulai otomatis saat HP menyala: nyala" else "Mulai otomatis saat HP menyala: mati"
        tombolNgomel.text = if (prefs().getBoolean(PetService.KEY_NGOMEL, true))
            "Ngomel perawatan: nyala" else "Ngomel perawatan: mati"
        tombolSenyap.text = if (prefs().getBoolean(PetService.KEY_SENYAP, false))
            "Suara bicara: mati (hanya getar)" else "Suara bicara: nyala"
        tombolSuara.text = if (prefs().getBoolean(PetService.KEY_SUARA, false))
            "Perintah suara: nyala (ketuk untuk mematikan)" else "Perintah suara: mati (ketuk untuk menyalakan)"
    }

    private fun ubahSuara() {
        val nyalakan = !prefs().getBoolean(PetService.KEY_SUARA, false)
        if (nyalakan && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2)
            return
        }
        setSuara(nyalakan)
    }

    private fun setSuara(nyala: Boolean) {
        prefs().edit().putBoolean(PetService.KEY_SUARA, nyala).apply()
        segarkan()
        if (prefs().getBoolean(PetService.KEY_INGIN_JALAN, false)) kirim(PetService.ACTION_ATUR_SUARA)
        hasil.text = if (nyala) "Perintah suara dinyalakan. Panggil: ${NamaHp.aktif(this)}" else "Perintah suara dimatikan."
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 2) {
            val diizinkan = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (diizinkan) setSuara(true) else hasil.text = "Izin mikrofon ditolak, perintah suara tidak bisa dinyalakan."
        }
    }

    private fun tombol(teks: String, aksi: () -> Unit) = Button(this).apply {
        text = teks
        setOnClickListener { aksi() }
    }

    private fun kirim(aksi: String) {
        val i = Intent(this, PetService::class.java).setAction(aksi)
        if (aksi == PetService.ACTION_STOP) startService(i) else startForegroundService(i)
    }
}
