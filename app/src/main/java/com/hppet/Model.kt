package com.hppet.elus

enum class Suasana(val label: String) {
    SENANG("senang"), NETRAL("tenang"), BOSAN("bosan"), KESAL("kesal"),
    TAKUT("takut"), NGANTUK("ngantuk"), TIDUR("tidur")
}

/** Segala hal yang bisa "dirasakan" HP. */
enum class Masukan {
    ELUS, KASAR, DIANGKAT, DITARUH, JATUH, TERBALIK, TEGAK_LAGI,
    GELAP, TERANG, DICAS, DICABUT, BATERAI_RENDAH, DIPANGGIL
}

/** Pola getar sebagai "suara badan". */
enum class Pola { DENGKUR, SENANG, KAGET, KESAL, NGANTUK, PENDEK }

/** Hasil dari kepribadian: apa yang diucapkan, bagaimana getarnya, dengan nada suasana apa. */
class Reaksi(val teks: String?, val pola: Pola?, val suasana: Suasana)
