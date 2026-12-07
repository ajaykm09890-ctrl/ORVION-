package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.material.icons.rounded.WarningAmber
import com.example.data.CatalogData
import com.example.data.ManonithRepository
import com.example.data.model.BannedUserRecord
import com.example.data.model.MiniGameType
import com.example.data.model.RegionCatalog
import com.example.ui.MainTab
import com.example.ui.ManonithViewModel
import com.example.ui.UiState
import com.example.ui.auth.AccountPasswordStore
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.PasswordConfirmScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AdminStudioScreen
import com.example.ui.screens.AppLauncherScreen
import com.example.ui.screens.CloudGamePlayScreen
import com.example.ui.screens.CloudGamingScreen
import com.example.ui.screens.EbookReaderScreen
import com.example.ui.screens.ItemDetailScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SearchOverlayScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricJade
import com.example.ui.theme.ManonithTheme
import com.example.ui.theme.WarmAmber
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ManonithTheme(darkTheme = true) {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var unlockedUid by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val u = auth.currentUser
            currentUser = u
            if (u == null) unlockedUid = null
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "ORVION Player"
        val userEmail = user.email ?: ""
        LaunchedEffect(uid, userEmail) {
            if (userEmail.contains("@")) {
                AccountPasswordStore.recordSignedInEmail(context, userEmail)
            }
        }
        val hadPasswordAtAuthStart = remember(uid) {
            AccountPasswordStore.hasPasswordForEmail(context, userEmail)
        }
        if (hadPasswordAtAuthStart && unlockedUid != uid) {
            PasswordConfirmScreen(
                userEmail = userEmail,
                onConfirmed = { unlockedUid = uid },
                onSwitchAccount = { signOutUser(credentialManager, scope) }
            )
        } else {
            key(uid) {
                ManonithMainShell(
                    currentUserId = uid,
                    currentUserName = displayName,
                    currentUserEmail = userEmail
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManonithMainShell(
    currentUserId: String,
    currentUserName: String,
    currentUserEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ManonithViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ManonithViewModel(
                    repository = ManonithRepository(db),
                    currentUserId = currentUserId,
                    currentUserName = currentUserName,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val isSearchOpen by viewModel.isSearchOpen.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val detailItemId by viewModel.detailItemId.collectAsStateWithLifecycle()
    val detailReviews by viewModel.detailReviews.collectAsStateWithLifecycle()
    val activeReaderItem by viewModel.activeReaderItem.collectAsStateWithLifecycle()
    val activeAppLauncherItem by viewModel.activeAppLauncherItem.collectAsStateWithLifecycle()
    val activeCloudSession by viewModel.activeCloudSession.collectAsStateWithLifecycle()
    val activeLocalGame by viewModel.activeLocalGame.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val bannerEvent by viewModel.bannerEvent.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val catalogItems by viewModel.catalogItems.collectAsStateWithLifecycle()
    val walletState by viewModel.walletProfileState.collectAsStateWithLifecycle()
    val availableRegions by viewModel.availableRegions.collectAsStateWithLifecycle()
    val activeRegion by viewModel.activeRegion.collectAsStateWithLifecycle()
    val isCurrencyLocked by viewModel.isCurrencyLocked.collectAsStateWithLifecycle()
    val purchasesState by viewModel.purchasesState.collectAsStateWithLifecycle()
    val downloadsState by viewModel.downloadsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.cloudSessionsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val historyState by viewModel.searchHistoryState.collectAsStateWithLifecycle()
    val myPaymentRequests by viewModel.myPaymentRequestsState.collectAsStateWithLifecycle()
    val myIssuedCodes by viewModel.myIssuedRedeemCodesState.collectAsStateWithLifecycle()
    val adminRedeemCodes by viewModel.adminRedeemCodesState.collectAsStateWithLifecycle()
    val adminPaymentRequests by viewModel.adminPaymentRequestsState.collectAsStateWithLifecycle()
    val adminBannedUsers by viewModel.adminBannedUsersState.collectAsStateWithLifecycle()
    val adminRegisteredUsers by viewModel.adminRegisteredUsersState.collectAsStateWithLifecycle()
    val myBanRecord by viewModel.myBanRecordState.collectAsStateWithLifecycle()
    val autoProcessEnabled by viewModel.autoProcessEnabled.collectAsStateWithLifecycle()

    val activeBan = myBanRecord
    if (!viewModel.isAdmin && activeBan != null && activeBan.isCurrentlyBlocked(nowMillis)) {
        BannedAccountScreen(
            userEmail = currentUserEmail,
            banRecord = activeBan,
            nowMillis = nowMillis,
            onSignOut = { signOutUser(credentialManager, scope) }
        )
        return
    }

    val walletProfile = (walletState as? UiState.Success)?.data
    val walletFormatted = RegionCatalog.formatBaseAmount(walletProfile?.walletBalanceRupees ?: 0L, activeRegion)
    val cloudRateLabel = RegionCatalog.formatCloudRate(activeRegion)
    val purchases = (purchasesState as? UiState.Success)?.data.orEmpty()
    val downloads = (downloadsState as? UiState.Success)?.data.orEmpty()
    val purchasedIds = remember(purchases, downloads) {
        (purchases.map { it.itemId } + downloads.map { it.itemId }).toSet()
    }
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val searchHistory = (historyState as? UiState.Success)?.data.orEmpty()

    val visibleTabs = remember(viewModel.isAdmin) {
        if (viewModel.isAdmin) MainTab.entries else MainTab.entries.filter { it != MainTab.ADMIN }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerEvent) {
        val ev = bannerEvent
        if (ev != null) {
            snackbarHostState.showSnackbar(ev.message)
            viewModel.dismissBanner()
        }
    }

    var showProfileMenu by remember { mutableStateOf(false) }

    when {
        activeReaderItem != null -> {
            EbookReaderScreen(
                item = activeReaderItem!!,
                onClose = { viewModel.closeReader() }
            )
            return
        }
        activeAppLauncherItem != null -> {
            AppLauncherScreen(
                item = activeAppLauncherItem!!,
                onClose = { viewModel.closeAppLauncher() }
            )
            return
        }
        activeCloudSession != null -> {
            val session = activeCloudSession!!
            val catalogGame = catalogItems.firstOrNull { it.id == session.gameId }
            CloudGamePlayScreen(
                title = session.gameTitle,
                gameType = catalogGame?.miniGameType ?: MiniGameType.NEON_RACER,
                cloudSession = session,
                nowMillis = nowMillis,
                activeRegion = activeRegion,
                onHighScoreChanged = { score ->
                    viewModel.updateCloudHighScore(session.id, score)
                },
                onEndSession = { s ->
                    viewModel.endCloudSessionNow(s)
                },
                onClose = { viewModel.closeCloudSessionViewer() }
            )
            return
        }
        activeLocalGame != null -> {
            val game = activeLocalGame!!
            CloudGamePlayScreen(
                title = game.title,
                gameType = game.miniGameType ?: MiniGameType.ORBITAL_BREAKER,
                cloudSession = null,
                nowMillis = nowMillis,
                activeRegion = activeRegion,
                onHighScoreChanged = {},
                onEndSession = null,
                onClose = { viewModel.closeLocalGame() }
            )
            return
        }
        detailItemId != null -> {
            val item = catalogItems.firstOrNull { it.id == detailItemId }
            if (item != null) {
                val downloaded = downloads.firstOrNull { it.itemId == item.id }
                val isPurchased = purchasedIds.contains(item.id)
                ItemDetailScreen(
                    item = item,
                    downloadedItem = downloaded,
                    isPurchased = isPurchased,
                    downloadProgress = downloadProgress[item.id],
                    reviews = detailReviews,
                    walletBalanceRupees = walletProfile?.walletBalanceRupees ?: 0L,
                    activeRegion = activeRegion,
                    isBusy = isBusy,
                    onBuyOrDownload = { viewModel.buyOrDownloadItem(item, isPurchased) },
                    onUpdateVersion = { viewModel.updateItemVersion(item) },
                    onOpenItem = { viewModel.openCatalogItem(item) },
                    onUninstall = { viewModel.uninstallItem(item.id, item.title) },
                    onCloudPlay = { viewModel.startOrResumeCloudPlay(item, sessions) },
                    onSubmitReview = { rating, comment ->
                        viewModel.submitItemReview(item.id, rating, comment)
                    },
                    onClose = { viewModel.closeItemDetails() }
                )
                return
            }
        }
        isSearchOpen -> {
            SearchOverlayScreen(
                query = searchQuery,
                filter = searchFilter,
                results = viewModel.filteredCatalog(catalogItems, searchQuery, searchFilter),
                history = searchHistory,
                downloads = downloads,
                purchasedIds = purchasedIds,
                downloadProgress = downloadProgress,
                activeSessions = sessions,
                nowMillis = nowMillis,
                activeRegion = activeRegion,
                onQueryChange = viewModel::updateSearchQuery,
                onFilterChange = viewModel::updateSearchFilter,
                onSubmitSearch = viewModel::submitSearch,
                onApplyHistory = viewModel::applyHistoryQuery,
                onDeleteHistoryItem = viewModel::deleteSearchHistoryItem,
                onClearAllSearchHistory = viewModel::clearAllSearchHistory,
                onDownloadOrBuyClick = viewModel::buyOrDownloadItem,
                onUpdateClick = viewModel::updateItemVersion,
                onOpenClick = viewModel::openCatalogItem,
                onUninstallClick = { item -> viewModel.uninstallItem(item.id, item.title) },
                onDetailsClick = viewModel::openItemDetails,
                onCloudPlayClick = { game -> viewModel.startOrResumeCloudPlay(game, sessions) },
                onClose = { viewModel.openSearch(false) }
            )
            return
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.orvion_logo),
                                contentDescription = stringResource(R.string.cd_orvion_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${activeRegion.flag} ${activeRegion.currencyCode} • Cloud $cloudRateLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricJade
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clickable { viewModel.selectTab(MainTab.WALLET) }
                                .testTag("topbar_wallet_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = WarmAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = walletFormatted,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarmAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        IconButton(
                            onClick = { viewModel.openSearch(true) },
                            modifier = Modifier.testTag("topbar_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.cd_search_button)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showProfileMenu = true },
                                modifier = Modifier.testTag("topbar_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.cd_sign_out)
                                )
                            }
                            DropdownMenu(
                                expanded = showProfileMenu,
                                onDismissRequest = { showProfileMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.clear_search_history)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                                    },
                                    onClick = {
                                        showProfileMenu = false
                                        viewModel.clearAllSearchHistory()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sign Out ($currentUserName)") },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                                    },
                                    onClick = {
                                        showProfileMenu = false
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        visibleTabs.forEach { tab ->
                            val selected = selectedTab == tab
                            val tabLabel = if (tab == MainTab.CLOUD) "Cloud ${activeRegion.symbol.trim()}" else tab.label
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = selectedTab == tab
                            val tabLabel = if (tab == MainTab.CLOUD) "Cloud ${activeRegion.symbol.trim()}" else tab.label
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        if (!viewModel.isAdmin && activeBan?.banStage == "WARNING") {
                            Surface(
                                color = WarmAmber.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .testTag("official_warning_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = "Account warning",
                                        tint = WarmAmber
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Warning #${activeBan.warningCount} from ${CatalogData.ADMIN_EMAIL}: ${activeBan.reason}. Next strike is a Temporary Ban, then a Lifelong Ban.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (walletState is UiState.Loading && walletProfile == null) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = ElectricJade)
                                }
                            } else {
                                when (selectedTab) {
                                MainTab.STORE -> StoreScreen(
                                    catalogItems = catalogItems,
                                    selectedCategory = selectedCategory,
                                    downloads = downloads,
                                    purchasedIds = purchasedIds,
                                    downloadProgress = downloadProgress,
                                    activeSessions = sessions,
                                    nowMillis = nowMillis,
                                    activeRegion = activeRegion,
                                    onSelectCategory = viewModel::selectCategory,
                                    onDownloadOrBuyClick = viewModel::buyOrDownloadItem,
                                    onUpdateClick = viewModel::updateItemVersion,
                                    onOpenItemClick = viewModel::openCatalogItem,
                                    onUninstallClick = { item ->
                                        viewModel.uninstallItem(item.id, item.title)
                                    },
                                    onItemDetailsClick = viewModel::openItemDetails,
                                    onCloudPlayClick = { game ->
                                        viewModel.startOrResumeCloudPlay(game, sessions)
                                    },
                                    onNavigateToCloud = { viewModel.selectTab(MainTab.CLOUD) }
                                )

                                MainTab.CLOUD -> CloudGamingScreen(
                                    catalogItems = catalogItems,
                                    walletBalanceRupees = walletProfile?.walletBalanceRupees ?: 0L,
                                    activeRegion = activeRegion,
                                    sessions = sessions,
                                    nowMillis = nowMillis,
                                    isBusy = isBusy,
                                    onStartOrResumeCloudGame = { game ->
                                        viewModel.startOrResumeCloudPlay(game, sessions)
                                    },
                                    onResumeSession = viewModel::resumeCloudSession,
                                    onEndSession = viewModel::endCloudSessionNow,
                                    onGoToWallet = { viewModel.selectTab(MainTab.WALLET) }
                                )

                                MainTab.LIBRARY -> LibraryScreen(
                                    catalogItems = catalogItems,
                                    downloads = downloads,
                                    onOpenItem = viewModel::openCatalogItem,
                                    onUpdateItem = viewModel::updateItemVersion,
                                    onOpenDetails = viewModel::openItemDetails,
                                    onUninstallDownload = { item ->
                                        viewModel.uninstallItem(item.itemId, item.title)
                                    },
                                    onBrowseStore = { viewModel.selectTab(MainTab.STORE) }
                                )

                                MainTab.WALLET -> WalletScreen(
                                    profile = walletProfile,
                                    userEmail = currentUserEmail,
                                    activeRegion = activeRegion,
                                    isCurrencyLocked = isCurrencyLocked,
                                    availableRegions = availableRegions,
                                    myPaymentRequests = myPaymentRequests,
                                    myIssuedCodes = myIssuedCodes,
                                    transactions = transactions,
                                    isBusy = isBusy,
                                    onLockCurrency = viewModel::lockUserCurrency,
                                    onDeleteEmailWallet = viewModel::deleteEmailWalletAndMoney,
                                    onAddRegionalFunds = viewModel::addRegionalFundsToEmailWallet,
                                    onSubmitPaidCodeRequest = viewModel::submitPaidCodeRequest,
                                    onRedeemToWallet = viewModel::redeemVoucherToWallet,
                                    onRedeemFromWallet = viewModel::redeemWalletPayout
                                )

                                MainTab.ADMIN -> if (viewModel.isAdmin) {
                                    AdminStudioScreen(
                                        adminEmail = currentUserEmail,
                                        nowMillis = nowMillis,
                                        availableRegions = availableRegions,
                                        catalogItems = catalogItems,
                                        redeemCodes = adminRedeemCodes,
                                        paymentRequests = adminPaymentRequests,
                                        bannedUsers = adminBannedUsers,
                                        registeredUsers = adminRegisteredUsers,
                                        autoProcessEnabled = autoProcessEnabled,
                                        isBusy = isBusy,
                                        onToggleAutoProcess = viewModel::adminSetAutoProcessEnabled,
                                        onProcessPaymentRequest = viewModel::adminProcessPaymentRequest,
                                        onProcessAllPending = viewModel::adminProcessAllPendingRequests,
                                        onIssueWarning = viewModel::adminIssueWarning,
                                        onIssueTemporaryBan = viewModel::adminIssueTemporaryBan,
                                        onIssueLifelongBan = viewModel::adminIssueLifelongBan,
                                        onLiftBan = viewModel::adminLiftBan,
                                        onRemoveBan = viewModel::adminRemoveBan,
                                        onAddCurrency = viewModel::adminAddCurrency,
                                        onPublishItem = viewModel::adminPublishCatalogItem,
                                        onUpdateItem = viewModel::adminUpdateCatalogItem,
                                        onDeleteItem = viewModel::adminDeleteCatalogItem,
                                        onBumpVersion = viewModel::adminBumpVersion,
                                        onAtomicInventBatchCodes = viewModel::adminAtomicInventBatchCodes,
                                        onCreateRedeemCode = viewModel::adminCreateRedeemCode,
                                        onToggleRedeemCode = viewModel::adminToggleRedeemCode
                                    )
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

@Composable
private fun BannedAccountScreen(
    userEmail: String,
    banRecord: BannedUserRecord,
    nowMillis: Long,
    onSignOut: () -> Unit
) {
    val isTemporary = banRecord.banStage == "TEMPORARY"
    val remMillis = (banRecord.tempBanUntilMillis - nowMillis).coerceAtLeast(0L)
    val remHours = remMillis / 3_600_000L
    val remMins = (remMillis % 3_600_000L) / 60_000L
    val remSecs = (remMillis % 60_000L) / 1000L
    val accent = if (isTemporary) WarmAmber else CoralError
    val reasonText = banRecord.reason.ifBlank { "Suspended by ORVION administrator" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = "Account banned",
                    tint = accent,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = if (isTemporary) "Temporary Account Ban" else "Lifelong Email Ban",
                    style = MaterialTheme.typography.headlineSmall,
                    color = accent,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = userEmail.ifBlank { "Signed-in account" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (isTemporary) {
                    Surface(
                        color = WarmAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Time Remaining: ${remHours}h ${remMins}m ${remSecs}s\nRepeat violation after warning leads to a lifelong ban.",
                            style = MaterialTheme.typography.titleSmall,
                            color = WarmAmber,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                Surface(
                    color = accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Reason: $reasonText\nWarnings: ${banRecord.warningCount} • Temp Bans: ${banRecord.tempBanCount}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Text(
                    text = "Managed exclusively by ${CatalogData.ADMIN_EMAIL}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralError,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banned_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.STORE -> if (selected) Icons.Rounded.Storefront else Icons.Outlined.Storefront
    MainTab.CLOUD -> if (selected) Icons.Rounded.CloudQueue else Icons.Outlined.CloudQueue
    MainTab.LIBRARY -> if (selected) Icons.Rounded.CollectionsBookmark else Icons.Outlined.CollectionsBookmark
    MainTab.WALLET -> if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    MainTab.ADMIN -> if (selected) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
}
