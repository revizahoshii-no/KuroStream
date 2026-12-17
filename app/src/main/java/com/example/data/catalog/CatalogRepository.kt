package com.example.data.catalog

import com.example.R
import com.example.data.model.AnimeDonghuaSeries
import com.example.data.model.EpisodeItem
import com.example.data.model.ReleaseStatus
import com.example.data.model.SeriesCategory

object CatalogRepository {
    private val sampleStreams = listOf(
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/WeAreGoingOnBullrun.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
    )

    private fun buildEpisodes(
        seriesId: String,
        episodeTitles: List<String>,
        durations: List<String>,
        streamOffset: Int,
    ): List<EpisodeItem> {
        return episodeTitles.mapIndexed { index, title ->
            EpisodeItem(
                id = "${seriesId}_ep_${index + 1}",
                seriesId = seriesId,
                number = index + 1,
                title = title,
                durationLabel = durations.getOrElse(index) { "24:00" },
                videoUrl = sampleStreams[(streamOffset + index) % sampleStreams.size],
                qualityLabel = if (index % 2 == 0) "1080p Full HD" else "720p HD",
                releaseLabel = if (index == episodeTitles.lastIndex) "Terbaru" else "Sub Indo",
            )
        }
    }

    val allSeries: List<AnimeDonghuaSeries> = listOf(
        AnimeDonghuaSeries(
            id = "jade-sovereign-ascension",
            title = "Jade Sovereign: Ascension",
            altTitle = "Cang Qiong Jian Zun",
            category = SeriesCategory.DONGHUA,
            status = ReleaseStatus.ONGOING,
            rating = 9.5,
            releaseYear = 2026,
            releaseDay = "Minggu",
            studio = "Sparkly Key Studio",
            genres = listOf("Cultivation", "Action", "Xianxia", "Fantasy"),
            synopsis = "Lin Qingyun, murid terbuang dari Sekte Puncak Giok, membangkitkan Pedang Roh Langit kuno setelah menemukan prasasti abadi di jurang awan. Kini ia menantang sembilan alam kultivasi demi membalas kehormatan klannya.",
            posterRes = R.drawable.img_donghua_star_poster_1797541304050,
            bannerRes = R.drawable.img_donghua_jade_banner_1797541303431,
            accentHex = 0xFFFFB020,
            featured = true,
            episodes = buildEpisodes(
                seriesId = "jade-sovereign-ascension",
                episodeTitles = listOf(
                    "Kebangkitan Prasasti Giok",
                    "Ujian Lembah Kabut Abadi",
                    "Tebasan Pertama Qi Langit",
                    "Konspirasi Sekte Darah",
                    "Puncak Sembilan Awan",
                ),
                durations = listOf("21:40", "22:15", "23:05", "21:50", "24:10"),
                streamOffset = 0,
            ),
        ),
        AnimeDonghuaSeries(
            id = "cyber-katana-zero",
            title = "Cyber Katana: Neo Edo",
            altTitle = "Kurenai no Zangetsu",
            category = SeriesCategory.ANIME,
            status = ReleaseStatus.ONGOING,
            rating = 9.3,
            releaseYear = 2026,
            releaseDay = "Sabtu",
            studio = "Ufotable Pulse",
            genres = listOf("Action", "Cyberpunk", "Sci-Fi", "Shonen"),
            synopsis = "Di kota distopia Neo Edo yang diguyur hujan neon abadi, Renji Sato mewarisi katana energi Crimson-09 untuk memburu sindikat sibernetika yang mencuri ingatan warga kota.",
            posterRes = R.drawable.img_anime_crimson_poster_1797541303704,
            bannerRes = R.drawable.img_anime_crimson_poster_1797541303704,
            accentHex = 0xFFFF3B5C,
            featured = true,
            episodes = buildEpisodes(
                seriesId = "cyber-katana-zero",
                episodeTitles = listOf(
                    "Hujan Merah di Shibuya Bawah",
                    "Protokol Pedang Tanpa Nama",
                    "Benturan Sirkuit Bayangan",
                    "Overclock Jantung Baja",
                ),
                durations = listOf("23:50", "24:05", "23:45", "24:20"),
                streamOffset = 1,
            ),
        ),
        AnimeDonghuaSeries(
            id = "stellar-dragon-chronicle",
            title = "Stellar Dragon Chronicle",
            altTitle = "Xing Chen Long Ji",
            category = SeriesCategory.DONGHUA,
            status = ReleaseStatus.ONGOING,
            rating = 9.4,
            releaseYear = 2026,
            releaseDay = "Senin",
            studio = "Motion Magic",
            genres = listOf("Cultivation", "Martial Arts", "Fantasy"),
            synopsis = "Ketika naga bintang emas memilih seorang pemuda bertubuh fana sebagai pewaris inti galaksi, keseimbangan tiga alam surgawi dan iblis mulai bergeser.",
            posterRes = R.drawable.img_donghua_star_poster_1797541304050,
            bannerRes = R.drawable.img_donghua_jade_banner_1797541303431,
            accentHex = 0xFF1DE9B6,
            featured = true,
            episodes = buildEpisodes(
                seriesId = "stellar-dragon-chronicle",
                episodeTitles = listOf(
                    "Darah Naga di Langit Utara",
                    "Formasi Bintang Tujuh",
                    "Duel Istana Teratai",
                    "Gerbang Alam Abadi",
                ),
                durations = listOf("20:15", "21:00", "21:45", "22:30"),
                streamOffset = 2,
            ),
        ),
        AnimeDonghuaSeries(
            id = "crimson-eclipse-academy",
            title = "Crimson Eclipse Academy",
            altTitle = "Gesshoku no Mahou Gakuen",
            category = SeriesCategory.ANIME,
            status = ReleaseStatus.ONGOING,
            rating = 9.1,
            releaseYear = 2026,
            releaseDay = "Jumat",
            studio = "CloverArc",
            genres = listOf("Fantasy", "Magic", "Mystery", "School"),
            synopsis = "Setiap gerhana bulan darah, Akademi Sihir Noctis membuka gerbang dimensi terlarang. Aria harus menguasai sihir rune kuno sebelum kutukan gerhana menelan seluruh kota.",
            posterRes = R.drawable.img_anime_eclipse_poster_1797541304518,
            bannerRes = R.drawable.img_anime_eclipse_poster_1797541304518,
            accentHex = 0xFFA855F7,
            featured = false,
            episodes = buildEpisodes(
                seriesId = "crimson-eclipse-academy",
                episodeTitles = listOf(
                    "Bulan Darah di Menara Barat",
                    "Lingkaran Sihir Terlarang",
                    "Kontrak Penyihir Bayangan",
                    "Rahasia Perpustakaan Bawah Tanah",
                ),
                durations = listOf("24:00", "23:55", "24:10", "24:05"),
                streamOffset = 3,
            ),
        ),
        AnimeDonghuaSeries(
            id = "eternal-sword-domain",
            title = "Eternal Sword Domain",
            altTitle = "Wan Gu Jian Yu",
            category = SeriesCategory.DONGHUA,
            status = ReleaseStatus.COMPLETED,
            rating = 9.0,
            releaseYear = 2025,
            releaseDay = "Rabu",
            studio = "Foch Film",
            genres = listOf("Cultivation", "Martial Arts", "Action"),
            synopsis = "Reinkarnasi sang Kaisar Pedang setelah seribu tahun tertidur. Dengan ingatan dari masa lalu, ia membangun kembali akademi pedang yang hampir punah.",
            posterRes = R.drawable.img_donghua_jade_banner_1797541303431,
            bannerRes = R.drawable.img_donghua_jade_banner_1797541303431,
            accentHex = 0xFF38BDF8,
            episodes = buildEpisodes(
                seriesId = "eternal-sword-domain",
                episodeTitles = listOf(
                    "Kembalinya Sang Kaisar",
                    "Pukulan Inti Roh",
                    "Turnamen Lima Klan",
                    "Tebasan Penentu Takdir",
                ),
                durations = listOf("19:45", "20:20", "21:10", "23:00"),
                streamOffset = 4,
            ),
        ),
        AnimeDonghuaSeries(
            id = "phantom-blade-shibuya",
            title = "Phantom Blade: Zero Hour",
            altTitle = "Kageba Zero",
            category = SeriesCategory.ANIME,
            status = ReleaseStatus.COMPLETED,
            rating = 8.9,
            releaseYear = 2025,
            releaseDay = "Selasa",
            studio = "MAPPA Core",
            genres = listOf("Action", "Supernatural", "Mystery"),
            synopsis = "Korps pemburu roh modern bertempur di stasiun kereta bawah tanah Tokyo melawan anomali dimensi yang lahir dari ketakutan manusia.",
            posterRes = R.drawable.img_anime_crimson_poster_1797541303704,
            bannerRes = R.drawable.img_anime_crimson_poster_1797541303704,
            accentHex = 0xFFFF3B5C,
            episodes = buildEpisodes(
                seriesId = "phantom-blade-shibuya",
                episodeTitles = listOf(
                    "Kereta Terakhir Pukul 00:00",
                    "Segel Peron Keempat",
                    "Tarian Pedang Hampa",
                ),
                durations = listOf("23:40", "24:00", "24:15"),
                streamOffset = 5,
            ),
        ),
        AnimeDonghuaSeries(
            id = "celestial-alchemy-emperor",
            title = "Celestial Alchemy Emperor",
            altTitle = "Dan Dao Tian Zun",
            category = SeriesCategory.DONGHUA,
            status = ReleaseStatus.ONGOING,
            rating = 9.2,
            releaseYear = 2026,
            releaseDay = "Kamis",
            studio = "B.CMAY Pictures",
            genres = listOf("Cultivation", "Fantasy", "Adventure"),
            synopsis = "Berbekal tungku alkimia surgawi dan api abadi, Su Yan meracik pil dewa yang menggemparkan seluruh pasar gelap dunia persilatan.",
            posterRes = R.drawable.img_donghua_star_poster_1797541304050,
            bannerRes = R.drawable.img_donghua_jade_banner_1797541303431,
            accentHex = 0xFFFFB020,
            episodes = buildEpisodes(
                seriesId = "celestial-alchemy-emperor",
                episodeTitles = listOf(
                    "Api Teratai Merah",
                    "Lelang Pil Tingkat Sembilan",
                    "Pertarungan Alkemis Muda",
                ),
                durations = listOf("21:10", "21:30", "22:05"),
                streamOffset = 0,
            ),
        ),
        AnimeDonghuaSeries(
            id = "astral-grimoire-isekai",
            title = "Astral Grimoire Chronicles",
            altTitle = "Hoshizora no Madousho",
            category = SeriesCategory.ANIME,
            status = ReleaseStatus.ONGOING,
            rating = 8.8,
            releaseYear = 2026,
            releaseDay = "Minggu",
            studio = "A-1 Horizon",
            genres = listOf("Isekai", "Fantasy", "Adventure", "Magic"),
            synopsis = "Seorang pengembang perangkat lunak terpanggil ke dunia sihir dengan Grimoire Bintang yang memungkinkannya menulis ulang mantra seperti kode program.",
            posterRes = R.drawable.img_anime_eclipse_poster_1797541304518,
            bannerRes = R.drawable.img_anime_eclipse_poster_1797541304518,
            accentHex = 0xFF818CF8,
            episodes = buildEpisodes(
                seriesId = "astral-grimoire-isekai",
                episodeTitles = listOf(
                    "Kompilasi Sihir Pertama",
                    "Labirin Menara Kaca",
                    "Bos Lantai Ketujuh",
                ),
                durations = listOf("23:55", "24:00", "24:12"),
                streamOffset = 2,
            ),
        ),
    )

    val allGenres: List<String> = allSeries
        .flatMap { it.genres }
        .distinct()
        .sorted()

    val daysOfWeek: List<String> = listOf(
        "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"
    )

    fun findSeries(seriesId: String): AnimeDonghuaSeries? =
        allSeries.firstOrNull { it.id == seriesId }

    fun findEpisode(seriesId: String, episodeId: String): EpisodeItem? =
        findSeries(seriesId)?.episodes?.firstOrNull { it.id == episodeId }
}
