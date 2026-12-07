package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.auth.AccountPasswordStore
import com.example.data.CatalogData
import com.example.data.model.AppRegion
import com.example.data.model.CodePaymentRequest
import com.example.data.model.RedeemCodeRecord
import com.example.data.model.RegionCatalog
import com.example.data.model.UserWalletProfile
import com.example.data.model.WalletTransaction
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricJade
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.WarmAmber

@Composable
fun WalletScreen(
    profile: UserWalletProfile?,
    userEmail: String,
    activeRegion: AppRegion,
    isCurrencyLocked: Boolean,
    availableRegions: List<AppRegion>,
    myPaymentRequests: List<CodePaymentRequest>,
    myIssuedCodes: List<RedeemCodeRecord>,
    transactions: List<WalletTransaction>,
    isBusy: Boolean,
    onLockCurrency: (AppRegion) -> Unit,
    onDeleteEmailWallet: () -> Unit,
    onAddRegionalFunds: (nativeAmount: Double, sourceLabel: String) -> Unit,
    onSubmitPaidCodeRequest: (
        nativeAmount: Double,
        paymentMethod: String,
        paymentReference: String,
        reservationNote: String
    ) -> Unit,
    onRedeemToWallet: (code: String) -> Unit,
    onRedeemFromWallet: (methodLabel: String, nativeAmount: Double) -> Unit
) {
    val balanceRupees = profile?.walletBalanceRupees ?: 0L
    val redeemCount = profile?.redeemCount ?: 0L
    val totalRedeemedRupees = profile?.totalRedeemedRupees ?: 0L

    val walletDisplay = RegionCatalog.formatBaseAmount(balanceRupees, activeRegion)
    val totalRedeemedDisplay = RegionCatalog.formatBaseAmount(totalRedeemedRupees, activeRegion)
    val cloudRateDisplay = RegionCatalog.formatCloudRate(activeRegion)

    var pendingRegionChoice by remember(activeRegion.code) { mutableStateOf(activeRegion) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var depositAmountText by remember(activeRegion.code) {
        mutableStateOf(activeRegion.quickAmounts.first().toString())
    }
    var depositSource by remember { mutableStateOf("Card / Digital Pay") }

    var requestAmountText by remember(activeRegion.code) {
        mutableStateOf(activeRegion.quickAmounts.first().toString())
    }
    var requestPaymentMethod by remember { mutableStateOf("Card / Digital Pay") }
    var requestPaymentRef by remember { mutableStateOf("") }
    var requestNote by remember { mutableStateOf("") }

    var voucherCode by remember { mutableStateOf("") }
    var payoutMethod by remember { mutableStateOf("Bank / UPI Instant") }
    var payoutAmount by remember(activeRegion.code) {
        mutableDoubleStateOf(activeRegion.quickAmounts.first().toDouble())
    }

    LaunchedEffect(activeRegion.code) {
        pendingRegionChoice = activeRegion
        depositAmountText = activeRegion.quickAmounts.first().toString()
        requestAmountText = activeRegion.quickAmounts.first().toString()
        payoutAmount = activeRegion.quickAmounts.first().toDouble()
    }

    val activeCodesForEmail = myIssuedCodes.filter { it.active }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Email Wallet & Wipe Money?") },
            text = {
                Text(
                    "Your current currency (${activeRegion.flag} ${activeRegion.currencyCode}) is locked to ${userEmail.ifBlank { "this email" }} for life. Deleting the wallet will permanently delete ALL remaining money ($walletDisplay) to 0 so you can pick a new currency."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteEmailWallet()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralError),
                    modifier = Modifier.testTag("confirm_delete_wallet_button")
                ) {
                    Text("Delete & Wipe Money")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Keep Currency & Wallet")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.height(190.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallet_vault_1796654298037),
                        contentDescription = stringResource(R.string.cd_wallet_vault),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.74f),
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.45f)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ORVION EMAIL WALLET",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarmAmber
                                )
                                Text(
                                    text = userEmail.ifBlank { profile?.displayName ?: "Signed-in Email" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SkyCyan,
                                    maxLines = 1
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier.testTag("redeem_count_badge")
                            ) {
                                Text(
                                    text = "Redeem Count: $redeemCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricJade,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = walletDisplay,
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                modifier = Modifier.testTag("wallet_balance_text")
                            )
                            Text(
                                text = buildString {
                                    append("${activeRegion.flag} ${activeRegion.countryName} (${activeRegion.currencyCode})")
                                    if (isCurrencyLocked) append(" • 🔒 Lifetime Lock")
                                    else append(" • Unlocked (Select Currency)")
                                    append(" • Cloud $cloudRateDisplay")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Lifetime Email Currency Selection / Lock & Delete-to-Reset Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (isCurrencyLocked) ElectricJade.copy(alpha = 0.55f) else SkyCyan.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isCurrencyLocked) Icons.Rounded.Lock else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (isCurrencyLocked) ElectricJade else SkyCyan
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isCurrencyLocked) {
                                "Lifetime Currency Locked (${activeRegion.currencyCode})"
                            } else {
                                "Select & Lock Lifetime Currency"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isCurrencyLocked) {
                            "${userEmail.ifBlank { "This email" }} is permanently locked to ${activeRegion.flag} ${activeRegion.countryName} (${activeRegion.currencyCode}). To switch currency, you must delete the email wallet (wipes all money to 0)."
                        } else {
                            "Choose your country's currency once. Once locked, only this currency works for ${userEmail.ifBlank { "your email" }} for full life until wallet deletion."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableRegions.forEach { region ->
                            val isSelected = if (isCurrencyLocked) {
                                activeRegion.code == region.code
                            } else {
                                pendingRegionChoice.code == region.code
                            }
                            FilterChip(
                                selected = isSelected,
                                enabled = !isCurrencyLocked || activeRegion.code == region.code,
                                onClick = {
                                    if (!isCurrencyLocked) pendingRegionChoice = region
                                },
                                label = { Text("${region.flag} ${region.countryName} (${region.currencyCode})") },
                                modifier = Modifier.testTag("region_chip_${region.code}")
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (!isCurrencyLocked) {
                        Button(
                            onClick = { onLockCurrency(pendingRegionChoice) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("lock_currency_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Lock ${pendingRegionChoice.flag} ${pendingRegionChoice.currencyCode} for Email Lifetime")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.75f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("delete_email_wallet_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = CoralError, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Delete Email Wallet (Wipe Money & Reset Currency)", color = CoralError)
                        }
                    }
                }
            }
        }

        // Pay for Email-Bound Redeem / Reservation Invitation Code
        item {
            val reqDouble = requestAmountText.toDoubleOrNull() ?: 0.0
            val reqBaseRupees = RegionCatalog.toBaseRupees(reqDouble, activeRegion)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, tint = WarmAmber)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Pay for Redeem / Invitation Code (${activeRegion.currencyCode})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isCurrencyLocked) {
                            "After payment in ${activeRegion.currencyCode}, only ${CatalogData.ADMIN_EMAIL} can send your code. Only ${userEmail.ifBlank { "your email" }} can redeem it."
                        } else {
                            "Lock your lifetime currency above first before requesting or redeeming codes."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeRegion.quickAmounts.forEach { amt ->
                            FilterChip(
                                selected = requestAmountText == amt.toString(),
                                onClick = { requestAmountText = amt.toString() },
                                label = { Text("${activeRegion.symbol}$amt") }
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
                        listOf("Card / Digital Pay", "UPI / Bank", "Global PayPal / SEPA").forEach { m ->
                            FilterChip(
                                selected = requestPaymentMethod == m,
                                onClick = { requestPaymentMethod = m },
                                label = { Text(m) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = requestAmountText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' }.take(10)
                            if (filtered.count { it == '.' } <= 1) requestAmountText = filtered
                        },
                        label = { Text("Payment Amount (${activeRegion.currencyCode})") },
                        prefix = { Text("${activeRegion.symbol} ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pay_code_amount_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = requestPaymentRef,
                        onValueChange = { requestPaymentRef = it.take(80) },
                        label = { Text("Payment Reference (Optional)") },
                        placeholder = { Text("Auto-generated if blank") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pay_code_ref_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = requestNote,
                        onValueChange = { requestNote = it.take(120) },
                        label = { Text("Reservation Court / Registration Note (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSubmitPaidCodeRequest(
                                reqDouble,
                                requestPaymentMethod,
                                requestPaymentRef,
                                requestNote
                            )
                            requestPaymentRef = ""
                            requestNote = ""
                        },
                        enabled = !isBusy && isCurrencyLocked && reqDouble > 0.0 && reqBaseRupees >= 1L,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmAmber,
                            contentColor = Color(0xFF1F1400)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_code_payment_button")
                    ) {
                        Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isCurrencyLocked) {
                                "Pay ${activeRegion.symbol}${requestAmountText.ifBlank { "0" }} & Request Email Code"
                            } else {
                                "Lock Currency Above First"
                            }
                        )
                    }
                }
            }
        }

        // Received Codes & Payment Status for Signed-In Email Only
        if (myPaymentRequests.isNotEmpty() || activeCodesForEmail.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ElectricJade.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = ElectricJade)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Codes Sent to ${userEmail.ifBlank { "Your Email" }}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricJade
                            )
                        }

                        activeCodesForEmail.forEach { codeRec ->
                            val codeReg = RegionCatalog.findByRegionCode(codeRec.regionCode, availableRegions)
                            val valDisp = RegionCatalog.formatNativeAmount(codeRec.nativeAmount, codeReg)
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${codeRec.code} • ${codeReg.flag} $valDisp ${codeRec.currencyCode}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = WarmAmber
                                        )
                                        Text(
                                            text = "${codeRec.label} • Valid only in ${codeReg.countryName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = { voucherCode = codeRec.code },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Fill Code")
                                    }
                                }
                            }
                        }

                        myPaymentRequests.forEach { req ->
                            val reqReg = RegionCatalog.findByRegionCode(req.regionCode, availableRegions)
                            val valDisp = RegionCatalog.formatNativeAmount(req.nativeAmount, reqReg)
                            val isSent = req.status == "CODE_SENT"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (isSent) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
                                        contentDescription = null,
                                        tint = if (isSent) ElectricJade else WarmAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "${reqReg.flag} $valDisp ${req.currencyCode} (${req.paymentReference})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isSent) {
                                                "Sent by ${req.sentByEmail}: ${req.issuedCode}"
                                            } else {
                                                "Paid • Waiting for ${CatalogData.ADMIN_EMAIL} to send code"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSent) ElectricJade else WarmAmber
                                        )
                                    }
                                }
                                if (isSent && req.issuedCode.isNotBlank()) {
                                    OutlinedButton(onClick = { voucherCode = req.issuedCode }) {
                                        Text("Fill")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Redeem Registration / Invitation Code (Email-Bound + Lifetime Currency Locked)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Redeem, contentDescription = null, tint = WarmAmber)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Redeem Email-Bound Code",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Only codes sent by ${CatalogData.ADMIN_EMAIL} for ${userEmail.ifBlank { "your email" }} in ${activeRegion.countryName} (${activeRegion.currencyCode}) work here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = voucherCode,
                        onValueChange = { voucherCode = it.uppercase().replace(" ", "") },
                        label = { Text("Enter Code Sent to Your Email") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voucher_code_input")
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = { onRedeemToWallet(voucherCode) },
                        enabled = !isBusy && isCurrencyLocked && voucherCode.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("redeem_to_wallet_button")
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isCurrencyLocked) "Redeem Code & Count +1" else "Lock Currency Above First"
                        )
                    }
                }
            }
        }

        // Add Money Directly in Locked Currency
        item {
            val enteredDouble = depositAmountText.toDoubleOrNull() ?: 0.0
            val previewBaseRupees = RegionCatalog.toBaseRupees(enteredDouble, activeRegion)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ElectricJade.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AddCard, contentDescription = null, tint = ElectricJade)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Direct Wallet Top-Up (${activeRegion.currencyCode})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isCurrencyLocked) {
                            "Load ${activeRegion.countryName} (${activeRegion.symbol}) directly into ${userEmail.ifBlank { "your email wallet" }}."
                        } else {
                            "Lock your lifetime currency first to add money in that currency."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeRegion.quickAmounts.forEach { amt ->
                            FilterChip(
                                selected = depositAmountText == amt.toString(),
                                onClick = { depositAmountText = amt.toString() },
                                label = { Text("${activeRegion.symbol}$amt") }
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
                        listOf("Card / Digital Pay", "Instant Bank / UPI", "Global PayPal / SEPA").forEach { src ->
                            FilterChip(
                                selected = depositSource == src,
                                onClick = { depositSource = src },
                                label = { Text(src) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = depositAmountText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' }.take(10)
                            if (filtered.count { it == '.' } <= 1) {
                                depositAmountText = filtered
                            }
                        },
                        label = { Text("Enter Amount (${activeRegion.currencyCode})") },
                        prefix = { Text("${activeRegion.symbol} ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_money_amount_input")
                    )

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onAddRegionalFunds(enteredDouble, depositSource) },
                        enabled = !isBusy && isCurrencyLocked && enteredDouble > 0.0 && previewBaseRupees >= 1L,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("add_money_wallet_button")
                    ) {
                        Icon(Icons.Rounded.AddCard, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isCurrencyLocked) {
                                "Add ${activeRegion.symbol}${depositAmountText.ifBlank { "0" }} ${activeRegion.currencyCode} to Wallet"
                            } else {
                                "Lock Currency Above First"
                            }
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WalletMetricCard(
                    title = "Redeem Count",
                    value = redeemCount.toString(),
                    subtitle = "Total redemptions",
                    accent = ElectricJade,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_redeem_count")
                )
                WalletMetricCard(
                    title = "Total Redeemed",
                    value = totalRedeemedDisplay,
                    subtitle = "Lifetime volume",
                    accent = WarmAmber,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_total_redeemed")
                )
            }
        }

        // Redeem Wallet Cashout
        item {
            val payoutBase = RegionCatalog.toBaseRupees(payoutAmount, activeRegion)
            val payoutStr = RegionCatalog.formatNativeAmount(payoutAmount, activeRegion)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Redeem Wallet Cashout",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Convert email wallet balance into instant ${activeRegion.currencyCode} payout or gift card.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Bank / UPI Instant", "Global Gift Card").forEach { method ->
                            FilterChip(
                                selected = payoutMethod == method,
                                onClick = { payoutMethod = method },
                                label = { Text(method) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeRegion.quickAmounts.forEach { amt ->
                            val amtDouble = amt.toDouble()
                            FilterChip(
                                selected = payoutAmount == amtDouble,
                                onClick = { payoutAmount = amtDouble },
                                label = { Text("${activeRegion.symbol}$amt") }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onRedeemFromWallet(payoutMethod, payoutAmount) },
                        enabled = !isBusy && isCurrencyLocked && balanceRupees >= payoutBase && payoutBase >= 10L,
                        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redeem_from_wallet_button")
                    ) {
                        Text(
                            text = if (balanceRupees >= payoutBase) {
                                "Redeem $payoutStr via $payoutMethod"
                            } else {
                                "Need $payoutStr in Wallet"
                            },
                            color = WarmAmber
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Wallet & Purchase History",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (transactions.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No activity yet. Lock your lifetime currency above, then load funds or pay to request a code!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                val isCredit = tx.txType == "REDEEM_IN" || tx.txType == "TOP_UP"
                val accent = when (tx.txType) {
                    "REDEEM_IN", "TOP_UP" -> ElectricJade
                    "CLOUD_PLAY" -> SkyCyan
                    "PURCHASE" -> CyberViolet
                    "WALLET_RESET" -> CoralError
                    else -> WarmAmber
                }
                val txRegion = RegionCatalog.findByCurrencyCode(tx.currencyCode, availableRegions)
                val txFormatted = if (tx.nativeAmount > 0.0) {
                    RegionCatalog.formatNativeAmount(tx.nativeAmount, txRegion)
                } else {
                    RegionCatalog.formatBaseAmount(tx.amountRupees, activeRegion)
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.16f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (tx.txType) {
                                        "REDEEM_IN" -> Icons.Rounded.ArrowDownward
                                        "TOP_UP" -> Icons.Rounded.AddCard
                                        "CLOUD_PLAY" -> Icons.Rounded.CloudQueue
                                        "PURCHASE" -> Icons.Rounded.ShoppingBag
                                        "WALLET_RESET" -> Icons.Rounded.DeleteForever
                                        else -> Icons.Rounded.ArrowUpward
                                    },
                                    contentDescription = null,
                                    tint = accent
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (tx.redeemNumber > 0L) {
                                    "${tx.codeOrMethod} • Redeem #${tx.redeemNumber}"
                                } else {
                                    tx.codeOrMethod
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (isCredit) "+$txFormatted" else "-$txFormatted",
                            style = MaterialTheme.typography.titleMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            val context = LocalContext.current
            var hasSavedPw by remember(userEmail) {
                mutableStateOf(AccountPasswordStore.hasPasswordForEmail(context, userEmail))
            }
            var pwInput by remember { mutableStateOf("") }
            var showPw by remember { mutableStateOf(false) }
            var pwFeedback by remember { mutableStateOf<String?>(null) }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = SkyCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Sign-In Password Confirmation",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (hasSavedPw) {
                            "Active for ${userEmail.ifBlank { "this email" }}: tapping your signed-in Google email will ask only for this password (no email verification needed)."
                        } else {
                            "Optional: set a quick password for ${userEmail.ifBlank { "your Google email" }} so signing in confirms directly by password without verification codes."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pwInput,
                        onValueChange = {
                            pwInput = it.take(64)
                            pwFeedback = null
                        },
                        label = { Text(if (hasSavedPw) "New Password (min 4 chars)" else "Set Sign-In Password") },
                        singleLine = true,
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPw = !showPw }) {
                                Icon(
                                    imageVector = if (showPw) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showPw) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_password_input")
                    )
                    if (pwFeedback != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = pwFeedback ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricJade
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                AccountPasswordStore.setPasswordForEmail(context, userEmail, pwInput)
                                hasSavedPw = true
                                pwInput = ""
                                pwFeedback = "Password saved for $userEmail (no verification needed)."
                            },
                            enabled = pwInput.length >= 4 && userEmail.contains("@"),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_save_password_button")
                        ) {
                            Text(if (hasSavedPw) "Update Password" else "Save Password")
                        }
                        if (hasSavedPw) {
                            OutlinedButton(
                                onClick = {
                                    AccountPasswordStore.clearPasswordForEmail(context, userEmail)
                                    hasSavedPw = false
                                    pwFeedback = "Sign-in password removed."
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Disable")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun WalletMetricCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
