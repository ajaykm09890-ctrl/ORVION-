package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppRegion
import com.example.data.model.BannedUserRecord
import com.example.data.model.CatalogCategory
import com.example.data.model.CatalogItem
import com.example.data.model.CodePaymentRequest
import com.example.data.model.RedeemCodeRecord
import com.example.data.model.RegionCatalog
import com.example.data.model.UserWalletProfile
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricJade
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.WarmAmber
import java.util.UUID

@Composable
fun AdminStudioScreen(
    adminEmail: String,
    nowMillis: Long,
    availableRegions: List<AppRegion>,
    catalogItems: List<CatalogItem>,
    redeemCodes: List<RedeemCodeRecord>,
    paymentRequests: List<CodePaymentRequest>,
    bannedUsers: List<BannedUserRecord>,
    registeredUsers: List<UserWalletProfile>,
    autoProcessEnabled: Boolean,
    isBusy: Boolean,
    onToggleAutoProcess: (Boolean) -> Unit,
    onProcessPaymentRequest: (CodePaymentRequest) -> Unit,
    onProcessAllPending: () -> Unit,
    onIssueWarning: (email: String, reason: String) -> Unit,
    onIssueTemporaryBan: (email: String, reason: String, durationHours: Long) -> Unit,
    onIssueLifelongBan: (email: String, reason: String) -> Unit,
    onLiftBan: (email: String) -> Unit,
    onRemoveBan: (email: String) -> Unit,
    onAddCurrency: (
        regionCode: String,
        countryName: String,
        flag: String,
        currencyCode: String,
        symbol: String,
        inrPerUnit: Double,
        decimals: Int
    ) -> Unit,
    onPublishItem: (
        title: String,
        subtitle: String,
        category: CatalogCategory,
        nativePrice: Double,
        region: AppRegion,
        sizeMb: Long,
        latestVersion: String,
        description: String,
        cloudSupported: Boolean
    ) -> Unit,
    onUpdateItem: (
        itemId: String,
        category: CatalogCategory,
        title: String,
        subtitle: String,
        nativePrice: Double,
        region: AppRegion,
        sizeMb: Long,
        latestVersion: String,
        description: String,
        cloudSupported: Boolean
    ) -> Unit,
    onDeleteItem: (itemId: String, title: String) -> Unit,
    onBumpVersion: (item: CatalogItem) -> Unit,
    onAtomicInventBatchCodes: (
        countryRegion: AppRegion,
        targetEmailsRaw: String,
        nativeAmount: Double,
        codeType: String,
        label: String
    ) -> Unit,
    onCreateRedeemCode: (
        code: String,
        countryRegion: AppRegion,
        targetEmail: String,
        nativeAmount: Double,
        codeType: String,
        label: String
    ) -> Unit,
    onToggleRedeemCode: (codeId: String, active: Boolean) -> Unit
) {
    // Store publish form
    var category by remember { mutableStateOf(CatalogCategory.EBOOK) }
    var itemCurrencyRegion by remember(availableRegions) {
        mutableStateOf(availableRegions.firstOrNull() ?: RegionCatalog.defaultRegion)
    }
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("25") }
    var sizeText by remember { mutableStateOf("45") }
    var versionText by remember { mutableStateOf("1.0.0") }
    var description by remember { mutableStateOf("") }
    var cloudSupported by remember { mutableStateOf(false) }

    // Inline editor state for any catalog item (built-in or published)
    var editFilterCategory by remember { mutableStateOf<CatalogCategory?>(null) }
    var editingItemId by remember { mutableStateOf<String?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editSubtitle by remember { mutableStateOf("") }
    var editPriceText by remember { mutableStateOf("") }
    var editCurrencyRegion by remember(availableRegions) {
        mutableStateOf(availableRegions.firstOrNull() ?: RegionCatalog.defaultRegion)
    }
    var editSizeText by remember { mutableStateOf("") }
    var editVersionText by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var editCloudSupported by remember { mutableStateOf(false) }

    // Country & Currency creation form (manonith22m@gmail.com only)
    var customRegionCode by remember { mutableStateOf("") }
    var customCountryName by remember { mutableStateOf("") }
    var customFlag by remember { mutableStateOf("\uD83C\uDF0D") }
    var customCurrencyCode by remember { mutableStateOf("") }
    var customSymbol by remember { mutableStateOf("") }
    var customRateText by remember { mutableStateOf("1.0") }
    var customDecimals by remember { mutableIntStateOf(2) }

    // Country-locked, email-bound code & atomic invention form
    var codeCountryRegion by remember(availableRegions) {
        mutableStateOf(availableRegions.firstOrNull() ?: RegionCatalog.defaultRegion)
    }
    var targetEmailsRaw by remember { mutableStateOf("") }
    var codeType by remember { mutableStateOf("INVITATION") }
    var newCode by remember { mutableStateOf("") }
    var codeAmountText by remember { mutableStateOf("100") }
    var codeLabel by remember { mutableStateOf("Reservation Court Invitation") }

    // 3-Stage User Moderation (Warning -> Temporary Ban -> Lifelong Ban) (manonith22m@gmail.com only)
    var banEmail by remember { mutableStateOf("") }
    var banReason by remember { mutableStateOf("Policy violation") }
    var tempBanHours by remember { mutableIntStateOf(24) }

    val knownUserEmails = remember(registeredUsers, paymentRequests, redeemCodes, bannedUsers, adminEmail) {
        (registeredUsers.map { it.userEmail } +
            paymentRequests.map { it.userEmail } +
            redeemCodes.map { it.targetEmail } +
            bannedUsers.map { it.bannedEmail })
            .map { it.trim().lowercase() }
            .filter { it.contains("@") && !it.equals(adminEmail, ignoreCase = true) }
            .distinct()
    }
    val registeredByEmail = remember(registeredUsers) {
        registeredUsers.associateBy { it.userEmail.trim().lowercase() }
    }

    val pendingRequests = paymentRequests.filter { it.status == "PAID_PENDING_CODE" }
    val managedCatalogItems = remember(catalogItems, editFilterCategory) {
        if (editFilterCategory == null) catalogItems else catalogItems.filter { it.category == editFilterCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, ElectricJade.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = ElectricJade,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "ORVION Master Admin Control",
                            style = MaterialTheme.typography.titleLarge,
                            color = ElectricJade
                        )
                        Text(
                            text = "Exclusive Control: $adminEmail",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Automatic Invitation Code Processor After User Payment
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SkyCyan)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Automatic Invitation Process", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Auto-send email-bound codes after payment (${pendingRequests.size} pending)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = autoProcessEnabled,
                            onCheckedChange = onToggleAutoProcess,
                            modifier = Modifier.testTag("admin_auto_process_switch")
                        )
                    }

                    if (pendingRequests.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onProcessAllPending,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SkyCyan,
                                contentColor = Color(0xFF001F29)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_process_all_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Auto-Send Codes to All ${pendingRequests.size} Paid Users")
                        }
                    }

                    if (paymentRequests.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No paid code requests yet. Users pay in their locked currency and only $adminEmail can issue codes here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3-Stage Email Moderation: Warning -> Temporary Ban -> Lifelong Ban (ONLY manonith22m@gmail.com)
        item {
            val cleanBanTarget = banEmail.trim().lowercase()
            val selectedRecord = bannedUsers.firstOrNull { it.bannedEmail.equals(cleanBanTarget, ignoreCase = true) }
            val canModerateTarget = !isBusy &&
                cleanBanTarget.contains("@") &&
                cleanBanTarget.contains(".") &&
                !cleanBanTarget.equals(adminEmail, ignoreCase = true)
            val canIssueTempBan = canModerateTarget && (selectedRecord?.warningCount ?: 0L) >= 1L
            val canIssueLifelongBan = canModerateTarget && (selectedRecord?.tempBanCount ?: 0L) >= 1L

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = CoralError)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Email Moderation: Warn → Temp → Lifelong (${bannedUsers.count { it.isCurrentlyBlocked(nowMillis) }} Blocked)",
                            style = MaterialTheme.typography.titleMedium,
                            color = CoralError
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Only $adminEmail can enforce accounts. Stage 1: Send Warning. Stage 2: Temporary Ban (only after warning). Stage 3: Lifelong Ban (after temporary ban).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (knownUserEmails.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Registered ORVION Users (${knownUserEmails.size}) — tap to Ban or Unban:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            knownUserEmails.forEach { known ->
                                val modRec = bannedUsers.firstOrNull { it.bannedEmail.equals(known, ignoreCase = true) }
                                val regProf = registeredByEmail[known]
                                val statusTag = when {
                                    modRec?.banStage == "LIFELONG" && modRec.active -> " [BANNED]"
                                    modRec?.isCurrentlyBlocked(nowMillis) == true -> " [TEMP BAN]"
                                    modRec?.banStage == "WARNING" -> " [WARNED]"
                                    regProf != null -> " (${regProf.currencyCode})"
                                    else -> ""
                                }
                                FilterChip(
                                    selected = cleanBanTarget == known,
                                    onClick = { banEmail = known },
                                    label = { Text("$known$statusTag") }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = banEmail,
                        onValueChange = { banEmail = it.trim().lowercase().take(120) },
                        label = { Text("Target User Email") },
                        placeholder = { Text("user@gmail.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ban_email_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = banReason,
                        onValueChange = { banReason = it.take(240) },
                        label = { Text("Warning / Ban Reason") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ban_reason_input")
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Temporary Ban Duration:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1 to "1 Hour", 24 to "24 Hours", 72 to "3 Days", 168 to "7 Days").forEach { (hrs, lbl) ->
                            FilterChip(
                                selected = tempBanHours == hrs,
                                onClick = { tempBanHours = hrs },
                                label = { Text(lbl) }
                            )
                        }
                    }

                    if (cleanBanTarget.contains("@")) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (selectedRecord == null) {
                                "Status: Clean — Step 1 required: Send Warning before Temporary Ban."
                            } else {
                                "Status: ${selectedRecord.banStage} • Warnings: ${selectedRecord.warningCount} • Temp Bans: ${selectedRecord.tempBanCount}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyan
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onIssueWarning(banEmail, banReason) },
                            enabled = canModerateTarget,
                            border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.8f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_warn_user_button")
                        ) {
                            Text("1. Warn", color = WarmAmber)
                        }
                        Button(
                            onClick = { onIssueTemporaryBan(banEmail, banReason, tempBanHours.toLong()) },
                            enabled = canIssueTempBan,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarmAmber,
                                contentColor = Color(0xFF1F1400)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_temp_ban_button")
                        ) {
                            Text("2. Temp ${tempBanHours}h")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onIssueLifelongBan(banEmail, banReason) },
                        enabled = canIssueLifelongBan,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralError,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ban_user_button")
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (canIssueLifelongBan) "3. Apply Lifelong Email Ban"
                            else "3. Lifelong Ban (Available After Temp Ban)"
                        )
                    }
                    if (selectedRecord != null && selectedRecord.active) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onLiftBan(cleanBanTarget) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricJade,
                                contentColor = Color(0xFF002116)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_unban_selected_button")
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Unban $cleanBanTarget Now")
                        }
                    }

                    if (bannedUsers.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Moderated Accounts (${bannedUsers.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            bannedUsers.forEach { rec ->
                                val blockedNow = rec.isCurrentlyBlocked(nowMillis)
                                val stageColor = when {
                                    rec.banStage == "LIFELONG" && rec.active -> CoralError
                                    blockedNow -> WarmAmber
                                    rec.banStage == "WARNING" -> WarmAmber
                                    else -> ElectricJade
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = stageColor.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, stageColor.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = rec.bannedEmail,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = stageColor
                                                )
                                                Text(
                                                    text = buildString {
                                                        append(
                                                            when {
                                                                rec.banStage == "LIFELONG" && rec.active -> "LIFELONG BAN"
                                                                rec.banStage == "TEMPORARY" && blockedNow -> {
                                                                    val remMins = ((rec.tempBanUntilMillis - nowMillis) / 60_000L).coerceAtLeast(1L)
                                                                    "TEMP BAN (${remMins}m left)"
                                                                }
                                                                rec.banStage == "TEMPORARY" -> "TEMP BAN EXPIRED"
                                                                rec.banStage == "WARNING" -> "WARNING (${rec.warningCount})"
                                                                else -> "LIFTED"
                                                            }
                                                        )
                                                        append(" • Warnings: ${rec.warningCount} • Temp: ${rec.tempBanCount}")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = rec.reason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { onRemoveBan(rec.bannedEmail) },
                                                modifier = Modifier.testTag("admin_remove_ban_${rec.bannedEmail}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Clear record for ${rec.bannedEmail}",
                                                    tint = ElectricJade
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onIssueWarning(rec.bannedEmail, banReason.ifBlank { rec.reason }) },
                                                enabled = !isBusy
                                            ) {
                                                Text("Warn +1")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onIssueTemporaryBan(rec.bannedEmail, banReason.ifBlank { rec.reason }, tempBanHours.toLong())
                                                },
                                                enabled = !isBusy && rec.warningCount >= 1L
                                            ) {
                                                Text("Temp ${tempBanHours}h")
                                            }
                                            if (rec.tempBanCount >= 1L && rec.banStage != "LIFELONG") {
                                                Button(
                                                    onClick = { onIssueLifelongBan(rec.bannedEmail, banReason.ifBlank { rec.reason }) },
                                                    enabled = !isBusy,
                                                    colors = ButtonDefaults.buttonColors(containerColor = CoralError)
                                                ) {
                                                    Text("Lifelong Ban")
                                                }
                                            }
                                            if (rec.active) {
                                                Button(
                                                    onClick = { onLiftBan(rec.bannedEmail) },
                                                    enabled = !isBusy,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = ElectricJade,
                                                        contentColor = Color(0xFF002116)
                                                    ),
                                                    modifier = Modifier.testTag("admin_lift_ban_${rec.bannedEmail}")
                                                ) {
                                                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Unban User")
                                                }
                                            } else {
                                                OutlinedButton(
                                                    onClick = { onRemoveBan(rec.bannedEmail) },
                                                    enabled = !isBusy
                                                ) {
                                                    Text("Clear Record")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (paymentRequests.isNotEmpty()) {
            items(paymentRequests, key = { it.id.ifBlank { it.requestId } }) { req ->
                val reqRegion = RegionCatalog.findByRegionCode(req.regionCode, availableRegions)
                val amtStr = RegionCatalog.formatNativeAmount(req.nativeAmount, reqRegion)
                val isPending = req.status == "PAID_PENDING_CODE"
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (isPending) WarmAmber.copy(alpha = 0.6f) else ElectricJade.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = req.userEmail,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${reqRegion.flag} ${reqRegion.countryName} • $amtStr ${req.currencyCode} via ${req.paymentMethod}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SkyCyan
                                )
                            }
                            Surface(
                                color = if (isPending) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = if (isPending) "PAID • SEND CODE" else "SENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPending) WarmAmber else ElectricJade,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = buildString {
                                append("Ref: ${req.paymentReference}")
                                if (req.reservationNote.isNotBlank()) append(" • Note: ${req.reservationNote}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        if (isPending) {
                            Button(
                                onClick = { onProcessPaymentRequest(req) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_send_code_${req.requestId}")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Auto-Send Invitation Code to ${req.userEmail}")
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ElectricJade, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Sent Code: ${req.issuedCode} (by ${req.sentByEmail})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricJade
                                )
                            }
                        }
                    }
                }
            }
        }

        // Atomic Invention & Publishing of Email-Bound Codes (manonith22m@gmail.com only)
        item {
            val enteredCodeAmt = codeAmountText.toDoubleOrNull() ?: 0.0
            val codeBaseEq = RegionCatalog.toBaseRupees(enteredCodeAmt, codeCountryRegion)
            val parsedEmailCount = targetEmailsRaw.split(',', '\n', ';')
                .map { it.trim() }
                .filter { it.contains("@") }
                .distinct()
                .size
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = WarmAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("Atomic Code Invention & Publisher", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Atomically invent and publish country-currency codes bound to specific user email(s). Enter 1 email or comma-separated emails for batch atomic creation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = codeType == "INVITATION",
                            onClick = { codeType = "INVITATION" },
                            label = { Text("Auto Reservation Invite") }
                        )
                        FilterChip(
                            selected = codeType == "REDEEM",
                            onClick = { codeType = "REDEEM" },
                            label = { Text("Direct Redeem Code") }
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Target Country (Only ${codeCountryRegion.currencyCode} allowed in ${codeCountryRegion.countryName})",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmAmber
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableRegions.forEach { region ->
                            FilterChip(
                                selected = codeCountryRegion.code == region.code,
                                onClick = {
                                    codeCountryRegion = region
                                    codeAmountText = region.quickAmounts.first().toString()
                                },
                                label = { Text("${region.flag} ${region.countryName} (${region.currencyCode})") },
                                modifier = Modifier.testTag("admin_code_country_${region.code}")
                            )
                        }
                    }

                    if (knownUserEmails.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Tap User to Bind Code & Country:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            knownUserEmails.forEach { known ->
                                val regProf = registeredByEmail[known]
                                FilterChip(
                                    selected = targetEmailsRaw.contains(known),
                                    onClick = {
                                        targetEmailsRaw = known
                                        if (regProf != null) {
                                            val matchedRegion = RegionCatalog.findByRegionCode(regProf.regionCode, availableRegions)
                                            codeCountryRegion = matchedRegion
                                            codeAmountText = matchedRegion.quickAmounts.first().toString()
                                        }
                                    },
                                    label = {
                                        Text(
                                            if (regProf != null) "$known (${regProf.currencyCode})"
                                            else known
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = targetEmailsRaw,
                        onValueChange = { targetEmailsRaw = it.lowercase().take(600) },
                        label = { Text("Recipient Email(s) (comma separated for batch)") },
                        placeholder = { Text("user1@gmail.com, user2@gmail.com") },
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_code_target_email")
                    )

                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCode,
                            onValueChange = { newCode = it.uppercase().replace(" ", "").take(32) },
                            label = { Text("Custom Code (single email)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("admin_code_input")
                        )
                        OutlinedButton(
                            onClick = {
                                val suffix = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
                                newCode = "ORV-${codeCountryRegion.code}-$suffix"
                            }
                        ) {
                            Text("Auto Code")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = codeAmountText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { c -> c.isDigit() || c == '.' }.take(8)
                            if (filtered.count { it == '.' } <= 1) codeAmountText = filtered
                        },
                        label = { Text("Amount (${codeCountryRegion.currencyCode})") },
                        prefix = { Text("${codeCountryRegion.symbol} ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_code_amount_input")
                    )

                    if (enteredCodeAmt > 0.0) {
                        Spacer(Modifier.height(4.dp))
                        val formattedCodeAmt = RegionCatalog.formatNativeAmount(enteredCodeAmt, codeCountryRegion)
                        Text(
                            text = "${codeCountryRegion.flag} $formattedCodeAmt (${codeCountryRegion.currencyCode}) • Sign: ${codeCountryRegion.symbol.trim()} — ${codeCountryRegion.countryName} only",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyan
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = codeLabel,
                        onValueChange = { codeLabel = it.take(80) },
                        label = { Text("Reservation / Registration Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            onAtomicInventBatchCodes(
                                codeCountryRegion,
                                targetEmailsRaw,
                                enteredCodeAmt,
                                codeType,
                                codeLabel
                            )
                            newCode = ""
                            targetEmailsRaw = ""
                        },
                        enabled = !isBusy && parsedEmailCount >= 1 && enteredCodeAmt > 0.0 && codeBaseEq >= 1L,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmAmber,
                            contentColor = Color(0xFF1F1400)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_atomic_invent_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Atomic Invent & Publish ($parsedEmailCount Email${if (parsedEmailCount == 1) "" else "s"})")
                    }

                    if (newCode.isNotBlank() && parsedEmailCount == 1) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                onCreateRedeemCode(
                                    newCode,
                                    codeCountryRegion,
                                    targetEmailsRaw.trim(),
                                    enteredCodeAmt,
                                    codeType,
                                    codeLabel
                                )
                                newCode = ""
                                targetEmailsRaw = ""
                            },
                            enabled = !isBusy && enteredCodeAmt > 0.0 && codeBaseEq >= 1L,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_create_code_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Send Custom Code $newCode")
                        }
                    }
                }
            }
        }

        // Add New Country & Currency Type (manonith22m@gmail.com only)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ElectricJade.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = ElectricJade)
                        Spacer(Modifier.width(8.dp))
                        Text("Add Country & Currency Type", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Only $adminEmail can add new countries and currency exchange rates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customRegionCode,
                            onValueChange = { customRegionCode = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(8) },
                            label = { Text("Country Code (NG)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_currency_region_code")
                        )
                        OutlinedTextField(
                            value = customFlag,
                            onValueChange = { customFlag = it.take(8) },
                            label = { Text("Flag") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customCountryName,
                        onValueChange = { customCountryName = it.take(60) },
                        label = { Text("Country Name (e.g. Nigeria)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_currency_country_name")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customCurrencyCode,
                            onValueChange = { customCurrencyCode = it.uppercase().filter { c -> c.isLetter() }.take(6) },
                            label = { Text("Currency (NGN)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_currency_code")
                        )
                        OutlinedTextField(
                            value = customSymbol,
                            onValueChange = { customSymbol = it.take(6) },
                            label = { Text("Symbol (₦)") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                        OutlinedTextField(
                            value = customRateText,
                            onValueChange = { raw ->
                                val f = raw.filter { it.isDigit() || it == '.' }.take(8)
                                if (f.count { it == '.' } <= 1) customRateText = f
                            },
                            label = { Text("INR Rate") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 2).forEach { dec ->
                            FilterChip(
                                selected = customDecimals == dec,
                                onClick = { customDecimals = dec },
                                label = { Text("$dec decimals") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onAddCurrency(
                                customRegionCode,
                                customCountryName,
                                customFlag,
                                customCurrencyCode,
                                customSymbol,
                                customRateText.toDoubleOrNull() ?: 1.0,
                                customDecimals
                            )
                            customRegionCode = ""
                            customCountryName = ""
                            customCurrencyCode = ""
                            customSymbol = ""
                        },
                        enabled = !isBusy && customRegionCode.length >= 2 && customCountryName.length >= 2 && customCurrencyCode.length >= 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_add_currency_button")
                    ) {
                        Text("Add Country Currency")
                    }
                }
            }
        }

        // Publish App / Game / Ebook / Cloud Game
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Publish App, Game, Ebook, or Cloud Game", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CatalogCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = {
                                    category = cat
                                    if (cat == CatalogCategory.CLOUD) cloudSupported = true
                                },
                                label = { Text(cat.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text("Pricing Country / Currency", style = MaterialTheme.typography.labelMedium, color = SkyCyan)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableRegions.forEach { region ->
                            FilterChip(
                                selected = itemCurrencyRegion.code == region.code,
                                onClick = { itemCurrencyRegion = region },
                                label = { Text("${region.flag} ${region.currencyCode}") }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(100) },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_item_title")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it.take(120) },
                        label = { Text("Author / Studio & Genre") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_item_subtitle")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { c -> c.isDigit() || c == '.' }.take(8)
                                if (filtered.count { it == '.' } <= 1) priceText = filtered
                            },
                            label = { Text("Price (${itemCurrencyRegion.currencyCode}, 0=Free)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = sizeText,
                            onValueChange = { sizeText = it.filter { c -> c.isDigit() }.take(5) },
                            label = { Text("Size (MB)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = versionText,
                            onValueChange = { versionText = it.take(16) },
                            label = { Text("Version") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(500) },
                        label = { Text("Description & Features") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_item_description")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = cloudSupported || category == CatalogCategory.CLOUD,
                            onCheckedChange = { cloudSupported = it }
                        )
                        Text("Allow 1-hr Cloud Stream", style = MaterialTheme.typography.bodyMedium)
                    }
                    Button(
                        onClick = {
                            onPublishItem(
                                title,
                                subtitle,
                                category,
                                priceText.toDoubleOrNull() ?: 0.0,
                                itemCurrencyRegion,
                                (sizeText.toLongOrNull() ?: 25L).coerceAtLeast(1L),
                                versionText.ifBlank { "1.0.0" },
                                description,
                                cloudSupported
                            )
                            title = ""
                            subtitle = ""
                            description = ""
                        },
                        enabled = !isBusy && title.isNotBlank() && subtitle.isNotBlank() && description.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_publish_item_button")
                    ) {
                        Icon(Icons.Rounded.AddCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Publish to Store")
                    }
                }
            }
        }

        if (catalogItems.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Adjust Price & Controls for All Store Items (${managedCatalogItems.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Only $adminEmail can adjust or set download prices. Any email that already downloaded an item keeps it free with no price added.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = editFilterCategory == null,
                            onClick = { editFilterCategory = null },
                            label = { Text("All (${catalogItems.size})") }
                        )
                        CatalogCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = editFilterCategory == cat,
                                onClick = { editFilterCategory = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
            }
            items(managedCatalogItems, key = { it.id }) { item ->
                val itemReg = RegionCatalog.findByCurrencyCode(item.nativeCurrencyCode, availableRegions)
                val priceStr = if (item.priceRupees == 0) {
                    "FREE"
                } else {
                    val amt = item.nativePrice.takeIf { it > 0.0 } ?: RegionCatalog.fromBaseRupees(item.priceRupees.toLong(), itemReg)
                    RegionCatalog.formatNativeAmount(amt, itemReg)
                }
                val isEditing = editingItemId == item.id
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = if (isEditing) BorderStroke(1.dp, SkyCyan.copy(alpha = 0.6f)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${item.category.label} • $priceStr (${itemReg.currencyCode}) • v${item.latestVersion}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (isEditing) {
                                            editingItemId = null
                                        } else {
                                            editingItemId = item.id
                                            editTitle = item.title
                                            editSubtitle = item.subtitle
                                            editCurrencyRegion = itemReg
                                            val initialNative = item.nativePrice.takeIf { it > 0.0 }
                                                ?: RegionCatalog.fromBaseRupees(item.priceRupees.toLong(), itemReg)
                                            editPriceText = if (item.priceRupees == 0) "0" else initialNative.toString()
                                            editSizeText = item.sizeMb.toString()
                                            editVersionText = item.latestVersion
                                            editDescription = item.description
                                            editCloudSupported = item.cloudSupported
                                        }
                                    },
                                    modifier = Modifier.testTag("admin_edit_price_${item.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit price for ${item.title}", tint = SkyCyan)
                                }
                                OutlinedButton(onClick = { onBumpVersion(item) }) {
                                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+Ver")
                                }
                                if (item.adminPublished) {
                                    IconButton(onClick = { onDeleteItem(item.id, item.title) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${item.title}", tint = CoralError)
                                    }
                                }
                            }
                        }

                        if (isEditing) {
                            Spacer(Modifier.height(8.dp))
                            Text("Price Currency", style = MaterialTheme.typography.labelMedium, color = SkyCyan)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableRegions.forEach { region ->
                                    FilterChip(
                                        selected = editCurrencyRegion.code == region.code,
                                        onClick = { editCurrencyRegion = region },
                                        label = { Text("${region.flag} ${region.currencyCode} (${region.symbol.trim()})") }
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = editTitle,
                                onValueChange = { editTitle = it.take(100) },
                                label = { Text("Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = editSubtitle,
                                onValueChange = { editSubtitle = it.take(120) },
                                label = { Text("Subtitle") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = editPriceText,
                                    onValueChange = { raw ->
                                        val filtered = raw.filter { c -> c.isDigit() || c == '.' }.take(8)
                                        if (filtered.count { it == '.' } <= 1) editPriceText = filtered
                                    },
                                    label = { Text("Price (${editCurrencyRegion.currencyCode}, 0=Free)") },
                                    prefix = { Text("${editCurrencyRegion.symbol} ") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("admin_edit_price_input_${item.id}")
                                )
                                OutlinedTextField(
                                    value = editSizeText,
                                    onValueChange = { editSizeText = it.filter { c -> c.isDigit() }.take(5) },
                                    label = { Text("MB") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.6f)
                                )
                                OutlinedTextField(
                                    value = editVersionText,
                                    onValueChange = { editVersionText = it.take(16) },
                                    label = { Text("Version") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = editDescription,
                                onValueChange = { editDescription = it.take(500) },
                                label = { Text("Description & Features") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = editCloudSupported,
                                    onCheckedChange = { editCloudSupported = it }
                                )
                                Text("Cloud Stream Enabled", style = MaterialTheme.typography.bodyMedium)
                            }
                            Button(
                                onClick = {
                                    onUpdateItem(
                                        item.id,
                                        item.category,
                                        editTitle,
                                        editSubtitle,
                                        editPriceText.toDoubleOrNull() ?: 0.0,
                                        editCurrencyRegion,
                                        (editSizeText.toLongOrNull() ?: 25L).coerceAtLeast(1L),
                                        editVersionText.ifBlank { item.latestVersion },
                                        editDescription,
                                        editCloudSupported
                                    )
                                    editingItemId = null
                                },
                                enabled = !isBusy && editTitle.isNotBlank() && editDescription.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_save_price_${item.id}")
                            ) {
                                Text("Save Price & Feature Update")
                            }
                        }
                    }
                }
            }
        }

        if (redeemCodes.isNotEmpty()) {
            item {
                Text("Email-Bound Codes (${redeemCodes.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(redeemCodes, key = { it.id }) { rec ->
                val codeReg = RegionCatalog.findByRegionCode(rec.regionCode, availableRegions)
                val nativeDisp = RegionCatalog.formatNativeAmount(
                    rec.nativeAmount.takeIf { it > 0.0 } ?: rec.amountRupees.toDouble(),
                    codeReg
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${rec.code} • ${codeReg.flag} $nativeDisp ${rec.currencyCode}",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmAmber
                            )
                            Text(
                                text = "Email: ${rec.targetEmail} • ${rec.codeType} • ${if (rec.claimedByEmail.isNotBlank()) "Claimed" else if (rec.active) "Ready" else "Paused"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = rec.active,
                            onCheckedChange = { onToggleRedeemCode(rec.code, it) }
                        )
                    }
                }
            }
        }
    }
}
