package com.example.data.local

data class AdabAdvice(
    val title: String,
    val body: String,
    val arabicShort: String,
    val source: String,
)

object AdabWisdom {
    val DOA_SAFAR_ARABIC =
        "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ"

    val DOA_SAFAR_LATIN =
        "Subhanalladzi sakhkhara lana hadza wa ma kunna lahu muqrinin, wa inna ila Rabbina lamunqalibun."

    val DOA_SAFAR_ARTI =
        "Mahasuci Allah yang telah menundukkan kendaraan ini bagi kami padahal kami sebelumnya tidak mampu menguasainya, dan sesungguhnya kepada Tuhan kami, kami akan kembali. (QS. Az-Zukhruf: 13–14)"

    val ADVICE_LIST = listOf(
        AdabAdvice(
            title = "Nasihat Syariat",
            body = "Berpamitanlah dengan adab terbaik, jagalah hati dan jangan pergi diam-diam.",
            arabicShort = "وَعَاشِرُوهُنَّ بِالْمَعْرُوفِ",
            source = "QS. An-Nisa: 19",
        ),
        AdabAdvice(
            title = "Nasihat Keadilan (Qasm)",
            body = "Keadilan dalam pembagian malam adalah amanah yang menjaga ketenangan seluruh rumah.",
            arabicShort = "اعْدِلُوا هُوَ أَقْرَبُ لِلتَّقْوَىٰ",
            source = "QS. Al-Ma'idah: 8",
        ),
        AdabAdvice(
            title = "Nasihat Ridha & Musyawarah",
            body = "Bila ada halangan atau dinas, sampaikan jujur sejak awal dan sepakati jadwal qadha dengan lapang dada.",
            arabicShort = "وَأَمْرُهُمْ شُورَىٰ بَيْنَهُمْ",
            source = "QS. Asy-Syura: 38",
        ),
        AdabAdvice(
            title = "Nasihat Doa & Keberkahan Safar",
            body = "Awali perjalanan dengan nafkah yang cukup, doa safar, dan kabar hangat setibanya di tujuan.",
            arabicShort = "بِسْمِ اللَّهِ تَوَكَّلْتُ",
            source = "Adab Safar Nabawi",
        ),
    )

    fun defaultChecklistSpecs(city: String, departureTime: String): List<Triple<String, String, String>> = listOf(
        Triple(
            "1. Nafkah & Logistik Rumah",
            "Kebutuhan rumah sebelum berangkat aman",
            "Pastikan belanja pokok, listrik/air, dan uang harian keluarga sudah cukup selama safar."
        ),
        Triple(
            "2. Berpamitan Langsung & Hangat",
            "Doa, cium kening, rida istri",
            "Luangkan beberapa menit untuk berbicara hangat, mendoakan keluarga yang ditinggal, dan memohon rida."
        ),
        Triple(
            "3. Jam Berangkat",
            "Jumat $departureTime",
            "Siapkan kendaraan dan barang lebih awal agar perjalanan ke $city tenang tanpa tergesa-gesa."
        ),
        Triple(
            "4. Doa Safar & Kendaraan",
            "Subhanalladzi sakhkhara lana...",
            DOA_SAFAR_ARTI
        ),
        Triple(
            "5. Kabari Saat Tiba",
            "Sudah sampai dengan selamat",
            "Kirim pesan singkat atau telepon setibanya di $city agar hati keluarga yang ditinggal tenang."
        ),
    )
}
