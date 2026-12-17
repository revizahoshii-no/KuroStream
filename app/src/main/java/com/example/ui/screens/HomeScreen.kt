package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AnimeDonghuaSeries
import com.example.data.model.LevelInfo
import com.example.data.model.ReleaseStatus
import com.example.data.model.SeriesCategory
import com.example.ui.components.LevelBadgePill
import com.example.ui.components.SectionHeader
import com.example.ui.components.SeriesPosterCard

private enum class HomeFilter(val label: String) {
    ALL("Semua"),
    ANIME("Anime"),
    DONGHUA("Donghua"),
    ONGOING("Ongoing"),
    COMPLETED("Tamat"),
}

@Composable
fun HomeScreen(
    catalog: List<AnimeDonghuaSeries>,
    levelInfo: LevelInfo,
    subscribedIds: Set<String>,
    onSeriesClick: (AnimeDonghuaSeries) -> Unit,
    onPlayFirstEpisode: (AnimeDonghuaSeries) -> Unit,
    onToggleSubscribe: (AnimeDonghuaSeries) -> Unit,
    onOpenExplore: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(HomeFilter.ALL) }

    val filteredCatalog = remember(catalog, selectedFilter) {
        when (selectedFilter) {
            HomeFilter.ALL -> catalog
            HomeFilter.ANIME -> catalog.filter { it.category == SeriesCategory.ANIME }
            HomeFilter.DONGHUA -> catalog.filter { it.category == SeriesCategory.DONGHUA }
            HomeFilter.ONGOING -> catalog.filter { it.status == ReleaseStatus.ONGOING }
            HomeFilter.COMPLETED -> catalog.filter { it.status == ReleaseStatus.COMPLETED }
        }
    }

    val heroSeries = remember(filteredCatalog) {
        filteredCatalog.firstOrNull { it.featured } ?: filteredCatalog.first()
    }
    val donghuaList = remember(catalog) {
        catalog.filter { it.category == SeriesCategory.DONGHUA }
    }
    val animeList = remember(catalog) {
        catalog.filter { it.category == SeriesCategory.ANIME }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${levelInfo.rankTitle} • ${levelInfo.totalXp} XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onOpenExplore,
                        modifier = Modifier.testTag("home_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Cari anime dan donghua",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    LevelBadgePill(
                        levelInfo = levelInfo,
                        onClick = onOpenProfile,
                    )
                }
            }
        }

        // Hero Spotlight Banner
        item {
            HeroSpotlightCard(
                series = heroSeries,
                isSubscribed = heroSeries.id in subscribedIds,
                onWatchNow = { onPlayFirstEpisode(heroSeries) },
                onToggleSubscribe = { onToggleSubscribe(heroSeries) },
                onOpenDetail = { onSeriesClick(heroSeries) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(HomeFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        // Filtered Highlight Rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = if (selectedFilter == HomeFilter.ALL) "Rekomendasi Terhangat" else "Kategori: ${selectedFilter.label}",
                    subtitle = "Pilih seri untuk streaming HD, unduh offline & diskusi komunitas",
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filteredCatalog, key = { "trend_${it.id}" }) { series ->
                        SeriesPosterCard(
                            series = series,
                            isSubscribed = series.id in subscribedIds,
                            onClick = { onSeriesClick(series) },
                            modifier = Modifier.width(152.dp),
                        )
                    }
                }
            }
        }

        // Donghua Cultivation Rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Donghua Kultivasi & Xianxia",
                    subtitle = "Animasi 3D epik dengan kualitas Sub Indo jernih",
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(donghuaList, key = { "donghua_${it.id}" }) { series ->
                        SeriesPosterCard(
                            series = series,
                            isSubscribed = series.id in subscribedIds,
                            onClick = { onSeriesClick(series) },
                            modifier = Modifier.width(152.dp),
                        )
                    }
                }
            }
        }

        // Anime Pilihan Rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Anime Musim Ini",
                    subtitle = "Episode terbaru setiap pekan • Klaim +25 XP tiap selesai nonton",
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(animeList, key = { "anime_${it.id}" }) { series ->
                        SeriesPosterCard(
                            series = series,
                            isSubscribed = series.id in subscribedIds,
                            onClick = { onSeriesClick(series) },
                            modifier = Modifier.width(152.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSpotlightCard(
    series: AnimeDonghuaSeries,
    isSubscribed: Boolean,
    onWatchNow: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(MaterialTheme.shapes.large)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                MaterialTheme.shapes.large,
            )
            .clickable(onClick = onOpenDetail)
            .testTag("hero_spotlight_card"),
    ) {
        Image(
            painter = painterResource(id = series.bannerRes),
            contentDescription = series.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x220A0D14),
                            Color(0x880A0D14),
                            Color(0xEE0A0D14),
                        )
                    )
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondary,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = "${series.category.label.uppercase()} UNGGULAN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${series.rating} • ${series.episodes.size} Episode",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = series.title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = series.synopsis,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD6DCE8),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onWatchNow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("hero_watch_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.watch_now),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = onToggleSubscribe,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0x660A0D14),
                        contentColor = if (isSubscribed) MaterialTheme.colorScheme.secondary else Color.White,
                    ),
                    modifier = Modifier.testTag("hero_subscribe_button"),
                ) {
                    Icon(
                        imageVector = if (isSubscribed) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSubscribed) stringResource(R.string.subscribed) else stringResource(R.string.subscribe),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
