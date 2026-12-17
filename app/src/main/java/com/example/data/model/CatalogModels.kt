package com.example.data.model

import androidx.annotation.DrawableRes

enum class SeriesCategory(val label: String) {
    ANIME("Anime"),
    DONGHUA("Donghua"),
}

enum class ReleaseStatus(val label: String) {
    ONGOING("Ongoing"),
    COMPLETED("Tamat"),
}

data class EpisodeItem(
    val id: String,
    val seriesId: String,
    val number: Int,
    val title: String,
    val durationLabel: String,
    val videoUrl: String,
    val qualityLabel: String = "1080p HD",
    val releaseLabel: String = "Baru",
)

data class AnimeDonghuaSeries(
    val id: String,
    val title: String,
    val altTitle: String,
    val category: SeriesCategory,
    val status: ReleaseStatus,
    val rating: Double,
    val releaseYear: Int,
    val releaseDay: String,
    val studio: String,
    val genres: List<String>,
    val synopsis: String,
    @DrawableRes val posterRes: Int,
    @DrawableRes val bannerRes: Int,
    val accentHex: Long,
    val episodes: List<EpisodeItem>,
    val featured: Boolean = false,
)

data class LevelInfo(
    val level: Int,
    val rankTitle: String,
    val totalXp: Long,
    val currentLevelFloorXp: Long,
    val nextLevelXp: Long,
    val progressFraction: Float,
)

data class RankTier(
    val minLevel: Int,
    val title: String,
    val subtitle: String,
)

object LevelingSystem {
    const val XP_WATCH_EPISODE = 25L
    const val XP_POST_COMMENT = 15L
    const val XP_SUBSCRIBE_SERIES = 10L
    const val XP_DOWNLOAD_EPISODE = 10L
    const val XP_LIKE_SERIES = 5L

    val rankTiers = listOf(
        RankTier(1, "Murid Sekte", "Baru memulai perjalanan anime & kultivasi"),
        RankTier(3, "Kultivator Qi", "Mulai menyerap energi spiritual tontonan"),
        RankTier(6, "Pendekar Jiwa", "Penonton setia dengan ratusan menit maraton"),
        RankTier(10, "Ksatria Bayangan", "Aktif berdiskusi & mengoleksi seri pilihan"),
        RankTier(15, "Master Pedang", "Penguasa katalog anime & donghua HD"),
        RankTier(20, "Tetua Abadi", "Legenda komunitas KuroStream"),
        RankTier(30, "Kaisar Langit", "Puncak tertinggi sekte penikmat animasi"),
    )

    fun xpRequiredForLevel(level: Int): Long {
        if (level <= 1) return 0L
        var total = 0L
        for (lv in 1 until level) {
            total += 80L + (lv - 1) * 40L
        }
        return total
    }

    fun calculateLevelInfo(xp: Long): LevelInfo {
        val safeXp = xp.coerceAtLeast(0L)
        var level = 1
        while (level < 999 && safeXp >= xpRequiredForLevel(level + 1)) {
            level++
        }
        val floorXp = xpRequiredForLevel(level)
        val nextXp = xpRequiredForLevel(level + 1)
        val span = (nextXp - floorXp).coerceAtLeast(1L)
        val progress = ((safeXp - floorXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        val rank = rankTiers.lastOrNull { level >= it.minLevel }?.title ?: "Murid Sekte"
        return LevelInfo(
            level = level,
            rankTitle = rank,
            totalXp = safeXp,
            currentLevelFloorXp = floorXp,
            nextLevelXp = nextXp,
            progressFraction = progress,
        )
    }
}
