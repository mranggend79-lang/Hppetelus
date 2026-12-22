package com.hppet.elus

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Mendengarkan terus-menerus dengan SpeechRecognizer (mulai ulang otomatis).
 * Semua dipanggil dari thread utama. Dijeda saat HP sedang berbicara agar tidak mendengar dirinya sendiri.
 */
class Pendengar(
    private val ctx: Context,
    private val handler: Handler,
    private val saatTeks: (List<String>) -> Unit,
    private val saatMasalah: (String) -> Unit
) {
    private var sr: SpeechRecognizer? = null
    private var aktif = false
    private var dijeda = false
    private var gagalBeruntun = 0

    private val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
    }

    private val ulang = Runnable { dengar() }

    private val pantau = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onResults(results: Bundle?) {
            if (!aktif) return
            gagalBeruntun = 0
            val daftar = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: arrayListOf()
            if (daftar.isNotEmpty()) saatTeks(daftar)
            if (!dijeda) jadwal(Konfig.SUARA_ULANG_MS)
        }

        override fun onError(error: Int) {
            if (!aktif) return
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    gagalBeruntun = 0                       // hening biasa, dengar lagi
                    jadwal(Konfig.SUARA_ULANG_MS)
                }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    aktif = false
                    saatMasalah("Izin mikrofon belum diberikan")
                }
                else -> {
                    gagalBeruntun++                         // jaringan/layanan bermasalah: mundur bertahap
                    jadwal(minOf(1000L * gagalBeruntun, Konfig.SUARA_BACKOFF_MAKS_MS))
                }
            }
        }
    }

    fun mulai() {
        if (aktif) return
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            saatMasalah("Layanan pengenalan suara tidak tersedia di HP ini")
            return
        }
        aktif = true
        sr = SpeechRecognizer.createSpeechRecognizer(ctx).also { it.setRecognitionListener(pantau) }
        jadwal(0L)
    }

    fun hentikan() {
        aktif = false
        handler.removeCallbacks(ulang)
        sr?.destroy()
        sr = null
    }

    fun jeda(nilai: Boolean) {
        dijeda = nilai
        if (!aktif) return
        handler.removeCallbacks(ulang)
        if (nilai) sr?.cancel() else jadwal(Konfig.SUARA_ULANG_MS)
    }

    private fun jadwal(tunda: Long) {
        handler.removeCallbacks(ulang)
        handler.postDelayed(ulang, tunda)
    }

    private fun dengar() {
        if (!aktif || dijeda) return
        try {
            sr?.startListening(intent)
        } catch (e: Exception) {
            gagalBeruntun++
            jadwal(minOf(1000L * gagalBeruntun, Konfig.SUARA_BACKOFF_MAKS_MS))
        }
    }
}
