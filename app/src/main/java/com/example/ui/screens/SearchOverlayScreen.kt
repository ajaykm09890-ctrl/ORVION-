package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppRegion
import com.example.data.model.CatalogItem
import com.example.data.model.CloudGameSession
import com.example.data.model.DownloadedItem
import com.example.data.model.RegionCatalog
import com.example.data.model.SearchFilter
import com.example.data.model.SearchHistoryEntry
import com.example.ui.theme.CoralError

@Composable
fun SearchOverlayScreen(
    query: String,
    filter: SearchFilter,
    results: List<CatalogItem>,
    history: List<SearchHistoryEntry>,
    downloads: List<DownloadedItem>,
    purchasedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    activeSessions: List<CloudGameSession>,
    nowMillis: Long,
    activeRegion: AppRegion,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onApplyHistory: (SearchHistoryEntry) -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
    onClearAllSearchHistory: () -> Unit,
    onDownloadOrBuyClick: (CatalogItem, Boolean) -> Unit,
    onUpdateClick: (CatalogItem) -> Unit,
    onOpenClick: (CatalogItem) -> Unit,
    onUninstallClick: (CatalogItem) -> Unit,
    onDetailsClick: (CatalogItem) -> Unit,
    onCloudPlayClick: (CatalogItem) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val downloadMap = downloads.associateBy { it.itemId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_search_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_close)
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search ebooks, apps, games, cloud...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search text")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(query) }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_input_field")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SearchFilter.entries.forEach { entry ->
                val chipLabel = if (entry == SearchFilter.CLOUD) {
                    "Cloud ${RegionCatalog.formatCloudRate(activeRegion)}"
                } else {
                    entry.label
                }
                FilterChip(
                    selected = filter == entry,
                    onClick = { onFilterChange(entry) },
                    label = { Text(chipLabel) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Search History (${history.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    OutlinedButton(
                        onClick = onClearAllSearchHistory,
                        enabled = history.isNotEmpty(),
                        border = BorderStroke(
                            1.dp,
                            if (history.isNotEmpty()) CoralError.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("clear_search_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.cd_clear_search_history),
                            tint = if (history.isNotEmpty()) CoralError else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.clear_search_history),
                            color = if (history.isNotEmpty()) CoralError else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (history.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No search history saved. Submit a search query to save it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                items(history, key = { it.id }) { entry ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onApplyHistory(entry) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = entry.queryText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Filter: ${entry.categoryFilter}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteHistoryItem(entry.id) },
                                modifier = Modifier.testTag("delete_history_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove ${entry.queryText}"
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Catalog Results (${results.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(results, key = { it.id }) { item ->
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
                    onDownloadOrBuyClick = {
                        onSubmitSearch(query)
                        onDownloadOrBuyClick(item, isPurchased)
                    },
                    onUpdateClick = { onUpdateClick(item) },
                    onOpenClick = { onOpenClick(item) },
                    onUninstallClick = { onUninstallClick(item) },
                    onDetailsClick = { onDetailsClick(item) },
                    onCloudPlayClick = {
                        onSubmitSearch(query)
                        onCloudPlayClick(item)
                    }
                )
            }
        }
    }
}
