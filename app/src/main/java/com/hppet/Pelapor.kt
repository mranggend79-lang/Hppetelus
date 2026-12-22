package com.hppet.elus

import java.util.Locale
import kotlin.math.roundToInt

/** Mengubah data jadi kalimat yang enak didengar (dan dibaca). */
object Pelapor {

    fun angka(x: Double): String {
        val s = String.format(Locale.US, "%.1f", x)
        return (if (s.endsWith(".0")) s.dropLast(2) else s).replace('.', ',')
    }

    private fun derajat(x: Float) = x.roundToInt().toString()

    fun baterai(b: DataBaterai): String {
        val sb = StringBuilder("Baterai ${b.persen} persen")
        if (b.penuh) sb.append(", penuh") else if (b.mengisi) sb.append(", sedang diisi")
        b.suhuC?.let { sb.append(", suhu ${derajat(it)} derajat") }
        sb.append('.')
        if (!b.mengisi && !b.penuh && b.persen <= Konfig.BATERAI_RENDAH_PERSEN) {
            sb.append(" Hampir habis, cas aku dong.")
        }
        return sb.toString()
    }

    fun ram(r: DataRam): String {
        if (r.totalByte <= 0) return "RAM tidak terbaca."
        val gb = 1024.0 * 1024.0 * 1024.0
        val total = r.totalByte / gb
        val sisa = r.sisaByte / gb
        val pakai = total - sisa
        val sb = StringBuilder("RAM terpakai ${angka(pakai)} dari ${angka(total)} gigabita, sisa ${angka(sisa)}.")
        if (pakai / total * 100 >= Konfig.RAM_PENUH_PERSEN) sb.append(" RAM hampir penuh.")
        return sb.toString()
    }

    fun suhu(s: DataSuhu, cpu: Boolean, gpu: Boolean): String {
        val kalimat = ArrayList<String>()
        if (cpu && gpu && s.cpuC == null && s.gpuC == null) {
            kalimat.add("Angka suhu CPU dan GPU tidak terbaca di HP ini.")
        } else {
            if (cpu) kalimat.add(
                if (s.cpuC != null) "Suhu CPU ${derajat(s.cpuC)} derajat." else "Sensor CPU tidak terbaca di HP ini."
            )
            if (gpu) kalimat.add(
                if (s.gpuC != null) "Suhu GPU ${derajat(s.gpuC)} derajat." else "Sensor GPU tidak terbaca di HP ini."
            )
        }
        val terbaca = listOfNotNull(if (cpu) s.cpuC else null, if (gpu) s.gpuC else null)
        if (terbaca.isEmpty()) {
            s.statusTermal?.let { kalimat.add("Status termal: $it.") }
            s.bateraiC?.let { kalimat.add("Suhu baterai ${derajat(it)} derajat.") }
        } else if (terbaca.max() >= Konfig.SUHU_PANAS_C) {
            kalimat.add("Aduh, agak panas.")
        }
        return kalimat.joinToString(" ")
    }

    fun laporan(b: DataBaterai, r: DataRam, s: DataSuhu): String =
        listOf(baterai(b), ram(r), suhu(s, true, true)).joinToString(" ")

    fun memoBaca(daftar: List<String>): String {
        if (daftar.isEmpty()) return "Belum ada memo."
        val urut = listOf("Pertama", "Kedua", "Ketiga", "Keempat", "Kelima")
        val terbaru = daftar.asReversed().take(Konfig.MEMO_DIBACA)
        val isi = terbaru.mapIndexed { i, m -> "${urut.getOrElse(i) { "Berikutnya" }}, $m." }
        return "Ada ${daftar.size} memo, dari yang terbaru. " + isi.joinToString(" ")
    }
}
