package com.hppet.elus

import kotlin.random.Random

enum class Kategori {
    ELUS, ELUS_TIDUR, KASAR, KASAR_TIDUR, ANGKAT, ANGKAT_TIDUR, TARUH, JATUH,
    TERBALIK, TEGAK, BANGUN, TIDUR, DICAS, DICABUT, LAPAR, NGANTUK, BOSAN,
    CELOTEH_NETRAL, CELOTEH_SENANG, CELOTEH_BOSAN, SAPA, SAPA_NGANTUK, NGOMEL_ISENG
}

object Ucapan {
    private val daftar: Map<Kategori, List<String>> = mapOf(
        Kategori.ELUS to listOf("Hmm, enak...", "Mmm~", "Iya iya, di situ...", "Adem...", "Ihh, geli tapi enak."),
        Kategori.ELUS_TIDUR to listOf("Zzz... mmm...", "Hmm... zzz..."),
        Kategori.KASAR to listOf("Aduh! Pelan-pelan dong!", "Sakit tau!", "Eh eh, jangan dibanting!"),
        Kategori.KASAR_TIDUR to listOf("Aku lagi tidur!", "Hei! Ganggu orang tidur aja!"),
        Kategori.ANGKAT to listOf("Eh, naik!", "Wuih, tinggi!", "Mau dibawa ke mana?"),
        Kategori.ANGKAT_TIDUR to listOf("Hah? Apa? Aku bangun...", "Hmm? Sudah pagi?"),
        Kategori.TARUH to listOf("Hup, mendarat.", "Oke, parkir.", "Nah, di sini aja."),
        Kategori.JATUH to listOf("Aaaah!", "Waaa, jatuh jatuh!", "Tolong!"),
        Kategori.TERBALIK to listOf("Eh, kebalik! Balikin dong.", "Pusing... terbalik nih."),
        Kategori.TEGAK to listOf("Nah, gini baru enak.", "Lega..."),
        Kategori.BANGUN to listOf("Selamat pagi!", "Wah, terang. Aku bangun!"),
        Kategori.TIDUR to listOf("Selamat malam... zzz.", "Ngantuk... tidur dulu ya."),
        Kategori.DICAS to listOf("Ahh, lagi makan~", "Nyam nyam, makasih listriknya."),
        Kategori.DICABUT to listOf("Yuk jalan-jalan!", "Kenyang! Mau ke mana kita?"),
        Kategori.LAPAR to listOf("Aku lapar... baterai tinggal sedikit.", "Cas aku dong, lemas nih."),
        Kategori.NGANTUK to listOf("Hoaam... ngantuk.", "Mataku berat..."),
        Kategori.BOSAN to listOf("Sepi ya...", "Main yuk, bosan nih.", "Ada orang?"),
        Kategori.CELOTEH_NETRAL to listOf("Hmm...", "Bip bip.", "Lagi mikir.", "Hari yang tenang."),
        Kategori.CELOTEH_SENANG to listOf("La la la~", "Hari ini enak ya.", "Hehe."),
        Kategori.CELOTEH_BOSAN to listOf("Hmph...", "Aku pura-pura sibuk."),
        Kategori.SAPA to listOf("Halo! Aku sudah aktif."),
        Kategori.SAPA_NGANTUK to listOf("Hoaam... aku aktif. Halo."),
        Kategori.NGOMEL_ISENG to listOf(
            "Hmph! Tidak ada yang bisa kuomelin. Kamu rajin juga.",
            "Aku ngomel karena sayang, lho.",
            "Kurang piknik nih kamu. Bwek.",
            "Tidak ada yang salah hari ini. Aku jadi bingung mau ngomel apa."
        )
    )

    fun ambil(k: Kategori, acak: Random): String = daftar.getValue(k).random(acak)
}
