package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppRegion
import com.example.data.model.CatalogCategory
import com.example.data.model.CatalogItem
import com.example.data.model.CloudGameSession
import com.example.data.model.DownloadedItem
import com.example.data.model.RegionCatalog
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricJade
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.WarmAmber

@Composable
fun StoreScreen(
    catalogItems: List<CatalogItem>,
    selectedCategory: CatalogCategory?,
    downloads: List<DownloadedItem>,
    purchasedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    activeSessions: List<CloudGameSession>,
    nowMillis: Long,
    activeRegion: AppRegion,
    onSelectCategory: (CatalogCategory?) -> Unit,
    onDownloadOrBuyClick: (CatalogItem, Boolean) -> Unit,
    onUpdateClick: (CatalogItem) -> Unit,
    onOpenItemClick: (CatalogItem) -> Unit,
    onUninstallClick: (CatalogItem) -> Unit,
    onItemDetailsClick: (CatalogItem) -> Unit,
    onCloudPlayClick: (CatalogItem) -> Unit,
    onNavigateToCloud: () -> Unit
) {
    val downloadMap = downloads.associateBy { it.itemId }
    val filteredItems = if (selectedCategory == null) {
        catalogItems
    } else {
        catalogItems.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CloudHeroBanner(
                cloudRateLabel = RegionCatalog.formatCloudRate(activeRegion),
                onClick = onNavigateToCloud
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryFilterChip(
                    label = "All Store",
                    selected = selectedCategory == null,
                    icon = null,
                    onClick = { onSelectCategory(null) },
                    testTag = "filter_all"
                )
                CatalogCategory.entries.forEach { category ->
                    CategoryFilterChip(
                        label = category.label,
                        selected = selectedCategory == category,
                        icon = categoryIcon(category),
                        onClick = { onSelectCategory(category) },
                        testTag = "filter_${category.ruleValue.lowercase()}"
                    )
                }
            }
        }

        if (selectedCategory == null || selectedCategory == CatalogCategory.EBOOK || selectedCategory == CatalogCategory.GAME) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpotlightTile(
                        title = "Digital Ebooks",
                        subtitle = "Paid & Select Free",
                        drawableRes = R.drawable.img_ebook_collection_1796654282217,
                        contentDescription = stringResource(R.string.cd_ebook_collection),
                        accent = WarmAmber,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectCategory(CatalogCategory.EBOOK) }
                    )
                    SpotlightTile(
                        title = "Cyber Arcade",
                        subtitle = "Games & Updates",
                        drawableRes = R.drawable.img_cyber_arcade_1796654282522,
                        contentDescription = stringResource(R.string.cd_cyber_arcade),
                        accent = ElectricJade,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectCategory(CatalogCategory.GAME) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedCategory?.label ?: "Featured Downloads & Cloud",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${filteredItems.size} items",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(filteredItems, key = { it.id }) { item ->
            val downloaded = downloadMap[item.id]
            val isPurchased = purchasedIds.contains(item.id)
            val progress = downloadProgress[item.id]
            val hasActiveCloud = activeSessions.any {
                it.gameId == item.id && it.status == "ACTIVE" && it.expiresAtMillis > nowMillis
            }
            CatalogItemCard(
                item = item,
                downloadedItem = downloaded,
                isPurchased = isPurchased,
                downloadProgress = progress,
                hasActiveCloudPass = hasActiveCloud,
                activeRegion = activeRegion,
                onDownloadOrBuyClick = { onDownloadOrBuyClick(item, isPurchased) },
                onUpdateClick = { onUpdateClick(item) },
                onOpenClick = { onOpenItemClick(item) },
                onUninstallClick = { onUninstallClick(item) },
                onDetailsClick = { onItemDetailsClick(item) },
                onCloudPlayClick = { onCloudPlayClick(item) }
            )
        }

        item {
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CloudHeroBanner(
    cloudRateLabel: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("cloud_hero_banner")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_cloud_arena_banner_1796654282658),
                contentDescription = stringResource(R.string.cd_cloud_arena_hero),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = "CLOUD PLAY • $cloudRateLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Column {
                    Text(
                        text = "Instant Cloud Arcade",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Spend your email wallet on apps, games, ebooks, or $cloudRateLabel cloud play.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotlightTile(
    title: String,
    subtitle: String,
    drawableRes: Int,
    contentDescription: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .height(106.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    icon: ImageVector?,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        leadingIcon = if (icon != null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.primary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
fun CatalogItemCard(
    item: CatalogItem,
    downloadedItem: DownloadedItem?,
    isPurchased: Boolean,
    downloadProgress: Float?,
    hasActiveCloudPass: Boolean,
    activeRegion: AppRegion = RegionCatalog.defaultRegion,
    onDownloadOrBuyClick: () -> Unit,
    onUpdateClick: () -> Unit,
    onOpenClick: () -> Unit,
    onUninstallClick: () -> Unit,
    onDetailsClick: () -> Unit,
    onCloudPlayClick: () -> Unit
) {
    val localizedPrice = RegionCatalog.formatPrice(item.priceRupees.toLong(), activeRegion)
    val localizedCloudRate = RegionCatalog.formatCloudRate(activeRegion)
    val isDownloaded = downloadedItem != null
    val hasUpdate = downloadedItem != null && downloadedItem.installedVersion != item.latestVersion
    val accent = categoryAccent(item.category)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (hasUpdate) WarmAmber.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onDetailsClick)
            .testTag("catalog_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = categoryIcon(item.category),
                            contentDescription = item.category.label,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = item.category.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = if (item.priceRupees == 0 || isPurchased) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = when {
                                    item.category == CatalogCategory.CLOUD -> localizedCloudRate
                                    item.priceRupees == 0 -> "FREE"
                                    isPurchased -> "OWNED"
                                    else -> localizedPrice
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.priceRupees == 0 || isPurchased) ElectricJade else WarmAmber,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = WarmAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = item.rating.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.subtitle} • v${item.latestVersion}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDetailsClick,
                    modifier = Modifier.testTag("reviews_button_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RateReview,
                        contentDescription = "Ratings & Reviews for ${item.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (hasUpdate) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Update available: v${downloadedItem?.installedVersion} → v${item.latestVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmAmber
                        )
                    }
                }
            } else if (item.initialInstallVersion != item.latestVersion && !isDownloaded) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Patch v${item.latestVersion} available after install",
                    style = MaterialTheme.typography.labelSmall,
                    color = SkyCyan
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(visible = downloadProgress != null) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    val pct = ((downloadProgress ?: 0f) * 100).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Installing package...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress ?: 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.category != CatalogCategory.CLOUD) {
                    if (isDownloaded) {
                        Button(
                            onClick = onOpenClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_item_${item.id}")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when (item.category) {
                                    CatalogCategory.EBOOK -> "Read"
                                    CatalogCategory.APP -> "Open"
                                    else -> "Play"
                                }
                            )
                        }
                        if (hasUpdate) {
                            Button(
                                onClick = onUpdateClick,
                                enabled = downloadProgress == null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WarmAmber,
                                    contentColor = Color(0xFF1F1400)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("update_item_${item.id}")
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Update")
                            }
                        }
                        IconButton(
                            onClick = onUninstallClick,
                            modifier = Modifier.testTag("uninstall_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Uninstall ${item.title}",
                                tint = CoralError
                            )
                        }
                    } else {
                        Button(
                            onClick = onDownloadOrBuyClick,
                            enabled = downloadProgress == null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    downloadProgress != null -> "Downloading..."
                                    item.priceRupees == 0 -> "Download"
                                    isPurchased -> "Download"
                                    else -> "Buy $localizedPrice"
                                }
                            )
                        }
                    }
                }

                if (item.cloudSupported) {
                    OutlinedButton(
                        onClick = onCloudPlayClick,
                        border = BorderStroke(
                            1.dp,
                            if (hasActiveCloudPass) ElectricJade else WarmAmber.copy(alpha = 0.7f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cloud_play_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (hasActiveCloudPass) Icons.Rounded.PlayArrow else Icons.Rounded.CloudQueue,
                            contentDescription = null,
                            tint = if (hasActiveCloudPass) ElectricJade else WarmAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (hasActiveCloudPass) "Resume Cloud" else "Cloud $localizedCloudRate",
                            color = if (hasActiveCloudPass) ElectricJade else WarmAmber
                        )
                    }
                }
            }
        }
    }
}

fun categoryIcon(category: CatalogCategory): ImageVector = when (category) {
    CatalogCategory.EBOOK -> Icons.Rounded.AutoStories
    CatalogCategory.APP -> Icons.Rounded.Apps
    CatalogCategory.GAME -> Icons.Rounded.SportsEsports
    CatalogCategory.CLOUD -> Icons.Rounded.CloudQueue
}

fun categoryAccent(category: CatalogCategory): Color = when (category) {
    CatalogCategory.EBOOK -> WarmAmber
    CatalogCategory.APP -> SkyCyan
    CatalogCategory.GAME -> ElectricJade
    CatalogCategory.CLOUD -> Color(0xFF9F8CFF)
}
