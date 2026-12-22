package com.hppet.elus

import android.content.Context
import java.io.File

/** Memo sederhana: satu memo per baris di berkas teks. */
class TokoMemo(private val berkas: File) {

    companion object {
        fun untuk(ctx: Context) = TokoMemo(File(ctx.filesDir, "memo.txt"))
    }

    fun daftar(): List<String> =
        if (!berkas.exists()) emptyList() else berkas.readLines().filter { it.isNotBlank() }

    fun tambah(isi: String) {
        val baris = isi.replace('\n', ' ').trim().replaceFirstChar { it.uppercase() }
        if (baris.isEmpty()) return
        val baru = (daftar() + baris).takeLast(Konfig.MEMO_MAKS)
        berkas.writeText(baru.joinToString("\n") + "\n")
    }

    fun hapusSemua() {
        berkas.delete()
    }
}
