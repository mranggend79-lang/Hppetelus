package com.hppet.elus

/** Pengolah teks hasil pengenalan suara: normalisasi dan pencocokan nama HP yang toleran salah dengar. */
object Bahasa {
    private val UMUM = setOf("hp", "phone", "my", "ponsel")
    private val SAPAAN = setOf("hey", "hei", "hai", "halo", "hallo", "oke", "ok", "eh", "woi")

    fun normal(s: String): String {
        val sb = StringBuilder()
        for (ch in s.lowercase()) sb.append(if (ch.isLetterOrDigit()) ch else ' ')
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }

    fun kata(s: String): List<String> {
        val n = normal(s)
        return if (n.isEmpty()) emptyList() else n.split(" ")
    }

    /** Jarak Levenshtein. */
    fun jarak(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                val biaya = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + biaya)
            }
            prev = cur
        }
        return prev[b.length]
    }

    /** Kata-kata khas dari nama HP; kata umum dan yang terlalu pendek diabaikan. */
    fun tokenNama(nama: String): List<String> {
        val semua = kata(nama)
        val khas = semua.filter { it.length >= 3 && it !in UMUM }
        return if (khas.isNotEmpty()) khas else semua
    }

    private fun cocokKata(k: String, token: String): Boolean =
        k == token || (token.length >= 5 && k.length >= 4 && jarak(k, token) <= 1)

    /**
     * Jika nama HP disebut, kembalikan sisa kalimat (tanpa nama dan sapaan), selain itu null.
     * Nama boleh di depan ("redmi cek baterai") atau di belakang ("cek baterai dong redmi").
     */
    fun sisaSetelahNama(teks: String, nama: String): String? {
        val w = kata(teks)
        val token = tokenNama(nama)
        if (token.isEmpty()) return null
        val semuaNama = kata(nama).toSet()
        val i = w.indexOfFirst { k -> token.any { cocokKata(k, it) } }
        if (i < 0) return null
        var j = i + 1
        while (j < w.size && w[j] in semuaNama) j++
        return (w.take(i) + w.drop(j)).filter { it !in SAPAAN }.joinToString(" ")
    }
}
