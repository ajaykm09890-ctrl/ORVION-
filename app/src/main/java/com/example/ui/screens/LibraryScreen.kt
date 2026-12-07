package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogCategory
import com.example.data.model.CatalogItem
import com.example.data.model.DownloadedItem
import com.example.ui.theme.CoralError
import com.example.ui.theme.WarmAmber

@Composable
fun LibraryScreen(
    catalogItems: List<CatalogItem>,
    downloads: List<DownloadedItem>,
    onOpenItem: (CatalogItem) -> Unit,
    onUpdateItem: (CatalogItem) -> Unit,
    onOpenDetails: (CatalogItem) -> Unit,
    onUninstallDownload: (DownloadedItem) -> Unit,
    onBrowseStore: () -> Unit
) {
    var filterCategory by remember { mutableStateOf<String?>(null) }

    val filtered = if (filterCategory == null) {
        downloads
    } else {
        downloads.filter { it.category == filterCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Downloaded Library",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${downloads.size} installed ebooks, apps & games • Uninstall or update anytime",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterCategory == null,
                    onClick = { filterCategory = null },
                    label = { Text("All (${downloads.size})") }
                )
                listOf("EBOOK" to "Ebooks", "APP" to "Apps", "GAME" to "Games").forEach { (key, label) ->
                    val count = downloads.count { it.category == key }
                    FilterChip(
                        selected = filterCategory == key,
                        onClick = { filterCategory = key },
                        label = { Text("$label ($count)") }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "No downloads yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Download ebooks, apps, and games from the Store. Paid items stay owned even if uninstalled.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onBrowseStore,
                            modifier = Modifier.testTag("empty_library_browse_button")
                        ) {
                            Text("Explore Store")
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { downloaded ->
                val catEnum = CatalogCategory.fromRuleValue(downloaded.category)
                val accent = categoryAccent(catEnum)
                val catalogMatch = catalogItems.firstOrNull { it.id == downloaded.itemId }
                val hasUpdate = catalogMatch != null && downloaded.installedVersion != catalogMatch.latestVersion

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (hasUpdate) WarmAmber.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.16f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = categoryIcon(catEnum),
                                        contentDescription = catEnum.label,
                                        tint = accent
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = downloaded.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${catEnum.label} • ${downloaded.sizeMb} MB • v${downloaded.installedVersion}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (catalogMatch != null) {
                                IconButton(onClick = { onOpenDetails(catalogMatch) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.RateReview,
                                        contentDescription = "Rate & Review ${downloaded.title}",
                                        tint = WarmAmber
                                    )
                                }
                            }
                        }

                        if (hasUpdate && catalogMatch != null) {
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
                                        text = "Update available: v${downloaded.installedVersion} → v${catalogMatch.latestVersion}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmAmber
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (catalogMatch != null) {
                                Button(
                                    onClick = { onOpenItem(catalogMatch) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("library_open_${downloaded.itemId}")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (catEnum == CatalogCategory.EBOOK) "Read" else "Open")
                                }
                                if (hasUpdate) {
                                    Button(
                                        onClick = { onUpdateItem(catalogMatch) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = WarmAmber,
                                            contentColor = Color(0xFF1F1400)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("library_update_${downloaded.itemId}")
                                    ) {
                                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Update")
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { onUninstallDownload(downloaded) },
                                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("library_remove_${downloaded.itemId}")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralError, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Uninstall", color = CoralError)
                            }
                        }
                    }
                }
            }
        }
    }
}
