package com.hppet.elus

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.Locale

class PetService : Service(), SensorEventListener, TextToSpeech.OnInitListener {

    companion object {
        const val ACTION_START = "com.hppet.elus.START"
        const val ACTION_STOP = "com.hppet.elus.STOP"
        const val ACTION_CALIBRATE = "com.hppet.elus.CALIBRATE"
        const val ACTION_ATUR_SUARA = "com.hppet.elus.ATUR_SUARA"
        const val PREFS = "pet"
        const val KEY_SENYAP = "senyap"
        const val KEY_SUARA = "suara_aktif"          // perintah suara dinyalakan pengguna
        const val KEY_INGIN_JALAN = "ingin_jalan"    // pengguna ingin pendamping berjalan (false setelah Berhenti)
        const val KEY_MULAI_BOOT = "mulai_boot"      // mulai otomatis saat HP menyala (bawaan: nyala)
        const val EXTRA_BOOT = "dari_boot"
        const val KEY_NGOMEL = "ngomel_perawatan"    // omelan perawatan rutin (bawaan: nyala)
        private const val CHANNEL_ID = "pet"
        private const val NOTIF_ID = 1
    }

    private lateinit var sm: SensorManager
    private lateinit var vib: Vibrator
    private lateinit var memo: TokoMemo
    private lateinit var pengomel: Pengomel
    private var detikKe = 0L
    private var tts: TextToSpeech? = null
    private var ttsSiap = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var aktif = false
    private var suasanaNotif: Suasana? = null
    private var masalahSuara: String? = null
    private var pendengar: Pendengar? = null
    private var tipeMic = false                      // layanan latar sedang berjenis mikrofon

    private val stat = StatistikGetar()
    private val elus = DetektorElus()
    private val gerak = DetektorGerak()
    private val cahaya = DetektorCahaya()
    private val otak = Kepribadian()
    private val sesi = SesiSuara()

    private val handler = Handler(Looper.getMainLooper())
    private val detakan = object : Runnable {
        override fun run() {
            jalankan(otak.detak(now(), jam()))
            detikKe++
            if (detikKe == 30L || detikKe % (Konfig.PERAWATAN_CEK_MENIT * 60L) == 0L) periksaPerawatan()
            handler.postDelayed(this, 1000L)
        }
    }

    private val penerimaDaya = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> kirim(Masukan.DICAS)
                Intent.ACTION_POWER_DISCONNECTED -> kirim(Masukan.DICABUT)
                Intent.ACTION_BATTERY_LOW -> kirim(Masukan.BATERAI_RENDAH)
            }
        }
    }

    // ---------- siklus hidup ----------

    override fun onCreate() {
        super.onCreate()
        sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        vib = if (Build.VERSION.SDK_INT >= 31) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        memo = TokoMemo.untuk(this)
        pengomel = Pengomel(PenyimpanPrefs(prefs()))
        tts = TextToSpeech(this, this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "HP Elus", NotificationManager.IMPORTANCE_MIN)
        )
        muatAmbang()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                berhenti()
                return START_NOT_STICKY
            }
            ACTION_CALIBRATE -> {
                tampilkanNotif("Kalibrasi: pegang lembut 5 detik")
                mulaiSensor()
                elus.mulaiKalibrasi(now())
                getar(Pola.PENDEK)
            }
            ACTION_ATUR_SUARA -> {
                tampilkanNotif(teksStatus())
                if (aktif) aturPendengar() else mulaiSensor()
            }
            else -> {
                val dariBoot = intent?.getBooleanExtra(EXTRA_BOOT, false) == true
                tampilkanNotif(teksStatus(), tanpaMic = dariBoot)   // saat boot: tanpa jenis mikrofon
                mulaiSensor(dariBoot)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        lepasSensor()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.forLanguageTag("id-ID")
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { handler.post { pendengar?.jeda(false) } }
                @Deprecated("Diperlukan oleh API lama")
                override fun onError(utteranceId: String?) { handler.post { pendengar?.jeda(false) } }
            })
            ttsSiap = true
        }
    }

    // ---------- sensor ----------

    @SuppressLint("WakelockTimeout")
    private fun mulaiSensor(dariBoot: Boolean = false) {
        if (aktif) return
        sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        sm.getDefaultSensor(Sensor.TYPE_LIGHT)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        if (Konfig.PAKAI_WAKE_LOCK) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "HpElus:sensor").apply { acquire() }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_LOW)
        }
        ContextCompat.registerReceiver(this, penerimaDaya, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        val status = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        otak.setDicas((status?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0)

        aktif = true
        prefs().edit().putBoolean(KEY_INGIN_JALAN, true).apply()
        val sapa = otak.mulai(now(), jam())
        if (!dariBoot) jalankan(sapa)            // saat boot: menyala diam-diam, tanpa menyapa
        handler.postDelayed(detakan, 1000L)
        aturPendengar()
    }

    private fun lepasSensor() {
        sm.unregisterListener(this)
        handler.removeCallbacks(detakan)
        pendengar?.hentikan()
        pendengar = null
        if (aktif) {
            try { unregisterReceiver(penerimaDaya) } catch (e: IllegalArgumentException) { /* sudah terlepas */ }
        }
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        aktif = false
    }

    private fun berhenti() {
        prefs().edit().putBoolean(KEY_INGIN_JALAN, false).apply()   // dihentikan pengguna: jangan mulai otomatis
        lepasSensor()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onSensorChanged(e: SensorEvent) {
        when (e.sensor.type) {
            Sensor.TYPE_PROXIMITY -> elus.dekat = e.values[0] < e.sensor.maximumRange
            Sensor.TYPE_LIGHT -> cahaya.proses(e.values[0])?.let { kirim(it) }
            Sensor.TYPE_ACCELEROMETER -> prosesAkselerometer(e.values)
        }
    }

    private fun prosesAkselerometer(v: FloatArray) {
        val t = now()
        stat.tambah(v[0], v[1], v[2])

        when (elus.proses(stat, t)) {
            Kejadian.ELUS -> kirim(Masukan.ELUS)
            Kejadian.KASAR -> kirim(Masukan.KASAR)
            Kejadian.KALIBRASI_SELESAI -> {
                simpanAmbang()
                getar(Pola.SENANG)
                ucap("Oke, sudah hafal.", Suasana.SENANG)
                tampilkanNotif(teksStatus())
            }
            Kejadian.KALIBRASI_GAGAL -> {
                getar(Pola.KESAL)
                ucap("Kurang terasa. Coba pegang HP-nya.", Suasana.NETRAL)
                tampilkanNotif("Kalibrasi gagal, ulangi sambil memegang HP")
            }
            Kejadian.TIDAK_ADA -> Unit
        }
        if (!elus.sedangKalibrasi) gerak.proses(stat, t)?.let { kirim(it) }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    // ---------- suara perintah ----------

    private fun izinMic() =
        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun suaraDiinginkan() = prefs().getBoolean(KEY_SUARA, false)

    /** Menyalakan/mematikan pendengar sesuai pilihan pengguna dan izin. */
    private fun aturPendengar() {
        masalahSuara = null
        val mau = suaraDiinginkan()
        if (mau && !izinMic()) masalahSuara = "izin mikrofon belum diberikan"
        else if (mau && !tipeMic) masalahSuara = "buka aplikasi sekali untuk mengaktifkan suara"

        if (mau && masalahSuara == null) {
            if (pendengar == null) {
                pendengar = Pendengar(this, handler, { saatSuara(it) }, { pesan ->
                    masalahSuara = pesan
                    pendengar?.hentikan()
                    pendengar = null
                    perbaruiNotif(teksStatus())
                }).also { it.mulai() }
            }
        } else {
            pendengar?.hentikan()
            pendengar = null
        }
        perbaruiNotif(teksStatus())
    }

    private fun saatSuara(kandidat: List<String>) {
        sesi.nama = NamaHp.aktif(this)
        val h = sesi.proses(kandidat, now()) ?: return
        if (h.dipanggil) kirim(Masukan.DIPANGGIL)
        h.perintah?.let { balas(Eksekutor.jalankan(this, it, memo, pengomel), Suasana.NETRAL) }
        h.balas?.let { balas(it, Suasana.SENANG) }
    }

    // ---------- perawatan rutin ----------

    private fun periksaPerawatan() {
        if (!prefs().getBoolean(KEY_NGOMEL, true)) return
        if (otak.suasana == Suasana.TIDUR) return
        val o = pengomel.periksa(InfoHp.kondisi(this)) ?: return
        val galak = o.tingkat >= 1
        getar(if (galak) Pola.KESAL else Pola.PENDEK)
        balas(o.teks, if (galak) Suasana.KESAL else Suasana.NETRAL)
    }

    private fun balas(teks: String, s: Suasana) {
        perbaruiNotif(teks)
        ucap(teks, s)
    }

    // ---------- reaksi ----------

    private fun kirim(m: Masukan) = jalankan(otak.masuk(m, now(), jam()))

    private fun jalankan(r: Reaksi?) {
        if (r == null) return
        r.pola?.let { getar(it) }
        r.teks?.let { ucap(it, r.suasana) }
        if (otak.suasana != suasanaNotif) {
            suasanaNotif = otak.suasana
            perbaruiNotif(teksStatus())
        }
    }

    private fun getar(p: Pola) {
        if (!vib.hasVibrator()) return
        val efek = when (p) {
            Pola.DENGKUR -> VibrationEffect.createWaveform(
                longArrayOf(0, 40, 60, 40, 60, 40, 60, 40, 60, 40),
                intArrayOf(0, 60, 0, 60, 0, 60, 0, 60, 0, 60), -1)
            Pola.SENANG -> VibrationEffect.createWaveform(
                longArrayOf(0, 60, 50, 60, 50, 120),
                intArrayOf(0, 120, 0, 120, 0, 200), -1)
            Pola.KAGET -> VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE)
            Pola.KESAL -> VibrationEffect.createWaveform(
                longArrayOf(0, 150, 80, 150), intArrayOf(0, 200, 0, 200), -1)
            Pola.NGANTUK -> VibrationEffect.createOneShot(300, 40)
            Pola.PENDEK -> VibrationEffect.createOneShot(50, 100)
        }
        vib.vibrate(efek)
    }

    /** Nada dan kecepatan suara mengikuti suasana hati: robot kecil yang ekspresif. */
    private fun ucap(teks: String, s: Suasana) {
        if (!ttsSiap) return
        if (prefs().getBoolean(KEY_SENYAP, false)) return
        val (nada, laju) = when (s) {
            Suasana.SENANG -> 1.5f to 1.1f
            Suasana.NETRAL -> 1.25f to 1.0f
            Suasana.BOSAN -> 0.95f to 0.85f
            Suasana.KESAL -> 0.85f to 1.15f
            Suasana.TAKUT -> 1.75f to 1.3f
            Suasana.NGANTUK -> 0.75f to 0.7f
            Suasana.TIDUR -> 0.65f to 0.6f
        }
        pendengar?.jeda(true)           // jangan mendengar suara sendiri
        tts?.setPitch(nada)
        tts?.setSpeechRate(laju)
        tts?.speak(teks, TextToSpeech.QUEUE_FLUSH, null, "pet")
    }

    // ---------- penyimpanan ----------

    private fun prefs() = getSharedPreferences(PREFS, MODE_PRIVATE)

    private fun muatAmbang() {
        elus.batasMin = prefs().getFloat("min", Konfig.ELUS_MIN)
        elus.batasMax = prefs().getFloat("max", Konfig.ELUS_MAX)
    }

    private fun simpanAmbang() {
        prefs().edit().putFloat("min", elus.batasMin).putFloat("max", elus.batasMax).apply()
    }

    // ---------- waktu & notifikasi ----------

    private fun now() = SystemClock.elapsedRealtime()
    private fun jam() = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    private fun teksStatus(): String {
        val sb = StringBuilder("Aktif, suasana: ${otak.suasana.label}")
        if (pendengar != null) sb.append(". Panggil: ${NamaHp.aktif(this)}")
        masalahSuara?.let { sb.append(". Suara mati: $it") }
        return sb.toString()
    }

    private fun buatNotif(teks: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("HP Elus")
            .setContentText(teks)
            .setStyle(NotificationCompat.BigTextStyle().bigText(teks))
            .setSmallIcon(android.R.drawable.ic_menu_myplaces)
            .setOngoing(true)
            .build()

    private fun perbaruiNotif(teks: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buatNotif(teks))
    }

    /** Jenis layanan latar: mikrofon hanya dideklarasikan bila dipakai, diizinkan, dan bukan saat boot. */
    private fun tipeLayanan(tanpaMic: Boolean): Int {
        val mic = !tanpaMic && suaraDiinginkan() && izinMic()
        return when {
            Build.VERSION.SDK_INT >= 34 ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                    (if (mic) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0)
            Build.VERSION.SDK_INT >= 30 && mic -> ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            else -> 0
        }
    }

    private fun jadiForeground(n: Notification, tipe: Int) {
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, tipe)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun tampilkanNotif(teks: String, tanpaMic: Boolean = false) {
        val n = buatNotif(teks)
        try {
            jadiForeground(n, tipeLayanan(tanpaMic))
            tipeMic = !tanpaMic && suaraDiinginkan() && izinMic()
        } catch (e: Exception) {
            // sistem menolak jenis mikrofon (mis. dimulai dari latar belakang): ulangi tanpa mikrofon
            tipeMic = false
            try {
                jadiForeground(n, tipeLayanan(true))
            } catch (e2: Exception) {
                stopSelf()
            }
        }
    }
}
