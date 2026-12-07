package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppRegion
import com.example.data.model.CatalogCategory
import com.example.data.model.CatalogItem
import com.example.data.model.DownloadedItem
import com.example.data.model.ItemReview
import com.example.data.model.RegionCatalog
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricJade
import com.example.ui.theme.WarmAmber

@Composable
fun ItemDetailScreen(
    item: CatalogItem,
    downloadedItem: DownloadedItem?,
    isPurchased: Boolean,
    downloadProgress: Float?,
    reviews: List<ItemReview>,
    walletBalanceRupees: Long,
    activeRegion: AppRegion,
    isBusy: Boolean,
    onBuyOrDownload: () -> Unit,
    onUpdateVersion: () -> Unit,
    onOpenItem: () -> Unit,
    onUninstall: () -> Unit,
    onCloudPlay: () -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val isDownloaded = downloadedItem != null
    val hasUpdate = downloadedItem != null && downloadedItem.installedVersion != item.latestVersion
    val accent = categoryAccent(item.category)
    val localizedPrice = RegionCatalog.formatPrice(item.priceRupees.toLong(), activeRegion)
    val localizedWallet = RegionCatalog.formatBaseAmount(walletBalanceRupees, activeRegion)
    val localizedCloud = RegionCatalog.formatBaseAmount(10L, activeRegion)

    var myRating by remember { mutableIntStateOf(5) }
    var myComment by remember { mutableStateOf("") }

    val avgRating = if (reviews.isNotEmpty()) {
        reviews.map { it.rating.toFloat() }.average().toFloat()
    } else {
        item.rating
    }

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
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_detail_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_close)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${item.category.label} • v${item.latestVersion}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = "Wallet: $localizedWallet",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = accent.copy(alpha = 0.16f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = categoryIcon(item.category),
                                        contentDescription = item.category.label,
                                        tint = accent,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    item.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "%.1f (%d)".format(avgRating, reviews.size),
                                            style = MaterialTheme.typography.labelMedium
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
                                                item.category == CatalogCategory.CLOUD -> "Cloud $localizedCloud/hr"
                                                item.priceRupees == 0 -> "FREE"
                                                isPurchased -> "OWNED (Paid $localizedPrice)"
                                                else -> "PAID • $localizedPrice"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.priceRupees == 0 || isPurchased) ElectricJade else WarmAmber,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(item.description, style = MaterialTheme.typography.bodyLarge)

                        if (hasUpdate) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = WarmAmber)
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Update Present: v${downloadedItem?.installedVersion} → v${item.latestVersion}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = WarmAmber
                                        )
                                        if (item.updateNotes.isNotBlank()) {
                                            Text(
                                                text = item.updateNotes,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (downloadProgress != null) {
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { downloadProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        if (item.category != CatalogCategory.CLOUD) {
                            if (isDownloaded) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onOpenItem,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (item.category == CatalogCategory.EBOOK) "Read" else "Open")
                                    }
                                    if (hasUpdate) {
                                        Button(
                                            onClick = onUpdateVersion,
                                            enabled = downloadProgress == null,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = WarmAmber,
                                                contentColor = MaterialTheme.colorScheme.onSecondary
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("detail_update_button")
                                        ) {
                                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Update")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = onUninstall,
                                        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.7f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("detail_uninstall_button")
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Uninstall", tint = CoralError, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Uninstall", color = CoralError)
                                    }
                                }
                            } else {
                                Button(
                                    onClick = onBuyOrDownload,
                                    enabled = downloadProgress == null,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("detail_download_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPurchased) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            downloadProgress != null -> "Downloading..."
                                            isPurchased -> "Download (Already Owned • Free)"
                                            item.priceRupees == 0 -> "Download Free (${item.sizeMb} MB)"
                                            else -> "Pay $localizedPrice & Download"
                                        }
                                    )
                                }
                            }
                        }

                        if (item.cloudSupported) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onCloudPlay,
                                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = WarmAmber)
                                Spacer(Modifier.width(6.dp))
                                Text("Play Cloud Stream ($localizedCloud / 1 Hour)", color = WarmAmber)
                            }
                        }
                    }
                }
            }

            // Rate & Review Form (Unlocked after download or purchase)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Rate & Review", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))

                        if (isDownloaded || isPurchased) {
                            Text(
                                text = "Tap stars to rate and share your review:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (star in 1..5) {
                                    IconButton(
                                        onClick = { myRating = star },
                                        modifier = Modifier.testTag("rate_star_$star")
                                    ) {
                                        Icon(
                                            imageVector = if (star <= myRating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = "$star stars",
                                            tint = WarmAmber,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = myComment,
                                onValueChange = { myComment = it.take(500) },
                                label = { Text("Your review") },
                                placeholder = { Text("Share what you liked...") },
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("review_comment_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    onSubmitReview(myRating, myComment)
                                    myComment = ""
                                },
                                enabled = !isBusy && myComment.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_review_button")
                            ) {
                                Text("Submit Review")
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Download this ${item.category.label.dropLast(1).lowercase()} first to add a rating & review.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "User Reviews (${reviews.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (reviews.isEmpty()) {
                item {
                    Text(
                        text = "No reviews yet. Download to be the first to review!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(reviews, key = { it.id }) { rev ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rev.reviewerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    repeat(rev.rating.toInt().coerceIn(1, 5)) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = WarmAmber,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = rev.comment,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
