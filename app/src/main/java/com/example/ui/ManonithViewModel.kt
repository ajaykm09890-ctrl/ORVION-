package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogData
import com.example.data.ManonithRepository
import com.example.data.model.AppRegion
import com.example.data.model.BannedUserRecord
import com.example.data.model.CatalogCategory
import com.example.data.model.CatalogItem
import com.example.data.model.CatalogItemRecord
import com.example.data.model.CloudGameSession
import com.example.data.model.CodePaymentRequest
import com.example.data.model.DownloadedItem
import com.example.data.model.ItemReview
import com.example.data.model.MiniGameType
import com.example.data.model.PurchasedItem
import com.example.data.model.RedeemCodeRecord
import com.example.data.model.RegionCatalog
import com.example.data.model.SearchFilter
import com.example.data.model.SearchHistoryEntry
import com.example.data.model.SupportedCurrencyRecord
import com.example.data.model.UserWalletProfile
import com.example.data.model.WalletTransaction
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab(val label: String) {
    STORE("Store"),
    CLOUD("Cloud"),
    LIBRARY("Library"),
    WALLET("Wallet"),
    ADMIN("Admin")
}

data class ManonithUiEvent(
    val message: String,
    val isError: Boolean = false
)

class ManonithViewModel(
    private val repository: ManonithRepository,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String
) : ViewModel() {

    val isAdmin: Boolean = currentUserEmail.equals(CatalogData.ADMIN_EMAIL, ignoreCase = true)

    private val _selectedTab = MutableStateFlow(MainTab.STORE)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow<CatalogCategory?>(null)
    val selectedCategory: StateFlow<CatalogCategory?> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _detailItemId = MutableStateFlow<String?>(null)
    val detailItemId: StateFlow<String?> = _detailItemId.asStateFlow()

    private val _activeReaderItem = MutableStateFlow<CatalogItem?>(null)
    val activeReaderItem: StateFlow<CatalogItem?> = _activeReaderItem.asStateFlow()

    private val _activeAppLauncherItem = MutableStateFlow<CatalogItem?>(null)
    val activeAppLauncherItem: StateFlow<CatalogItem?> = _activeAppLauncherItem.asStateFlow()

    private val _activeCloudSession = MutableStateFlow<CloudGameSession?>(null)
    val activeCloudSession: StateFlow<CloudGameSession?> = _activeCloudSession.asStateFlow()

    private val _activeLocalGame = MutableStateFlow<CatalogItem?>(null)
    val activeLocalGame: StateFlow<CatalogItem?> = _activeLocalGame.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _bannerEvent = MutableStateFlow<ManonithUiEvent?>(null)
    val bannerEvent: StateFlow<ManonithUiEvent?> = _bannerEvent.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _autoProcessEnabled = MutableStateFlow(true)
    val autoProcessEnabled: StateFlow<Boolean> = _autoProcessEnabled.asStateFlow()

    private val autoProcessingIds = mutableSetOf<String>()
    private val downloadJobs = mutableMapOf<String, Job>()

    val myBanRecordState: StateFlow<BannedUserRecord?> =
        repository.observeMyBanStatus(currentUserEmail)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
                ) throw error
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val adminBannedUsersState: StateFlow<List<BannedUserRecord>> =
        (if (isAdmin) repository.observeAllBannedEmails(currentUserId) else flowOf(emptyList()))
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminRegisteredUsersState: StateFlow<List<UserWalletProfile>> =
        (if (isAdmin) repository.observeAllRegisteredUsers(currentUserId) else flowOf(emptyList()))
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val walletProfileState: StateFlow<UiState<UserWalletProfile?>> =
        repository.observeWalletProfile(currentUserId)
            .map<UserWalletProfile?, UiState<UserWalletProfile?>> { UiState.Success(it) }
            .unwrapFirestoreErrors("Failed to load wallet")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val customCurrenciesState: StateFlow<List<SupportedCurrencyRecord>> =
        repository.observeSupportedCurrencies(currentUserId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val availableRegions: StateFlow<List<AppRegion>> = customCurrenciesState
        .map { custom -> RegionCatalog.mergeWithCustom(custom) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), RegionCatalog.builtInRegions)

    private val _selectedRegionOverride = MutableStateFlow<AppRegion?>(null)

    val isCurrencyLocked: StateFlow<Boolean> = walletProfileState
        .map { state ->
            (state as? UiState.Success)?.data?.currencyLocked == true
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val activeRegion: StateFlow<AppRegion> = combine(
        walletProfileState,
        _selectedRegionOverride,
        availableRegions
    ) { profileState, overrideRegion, regions ->
        val profile = (profileState as? UiState.Success)?.data
        if (profile?.currencyLocked == true) {
            RegionCatalog.findByRegionCode(profile.regionCode, regions)
        } else if (overrideRegion != null) {
            RegionCatalog.findByRegionCode(overrideRegion.code, regions)
        } else {
            RegionCatalog.findByRegionCode(profile?.regionCode, regions)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), RegionCatalog.defaultRegion)

    private val remoteCatalogRecords: StateFlow<List<CatalogItemRecord>> =
        repository.observeCatalogRecords(currentUserId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val catalogItems: StateFlow<List<CatalogItem>> = remoteCatalogRecords
        .map { records ->
            val starterMap = CatalogData.items.associateBy { it.id }
            val mappedRemote = records.map { rec ->
                val itemId = rec.itemId.ifBlank { rec.id }
                val baseStarter = starterMap[itemId]
                val cat = CatalogCategory.fromRuleValue(rec.category)
                val miniGame = baseStarter?.miniGameType ?: when (cat) {
                    CatalogCategory.GAME, CatalogCategory.CLOUD -> MiniGameType.NEON_RACER
                    else -> null
                }
                CatalogItem(
                    id = itemId,
                    title = rec.title,
                    subtitle = rec.subtitle,
                    category = cat,
                    priceRupees = rec.priceRupees.toInt(),
                    sizeMb = rec.sizeMb.toInt(),
                    rating = baseStarter?.rating ?: 4.8f,
                    reviewCount = baseStarter?.reviewCount ?: 0,
                    latestVersion = rec.latestVersion,
                    initialInstallVersion = baseStarter?.initialInstallVersion ?: rec.latestVersion,
                    badge = buildString {
                        if (cat == CatalogCategory.CLOUD) append("1 Hour • Cloud")
                        else if (rec.priceRupees > 0L) append("Paid ${cat.label.dropLast(1)}")
                        else append("Free ${cat.label.dropLast(1)}")
                    },
                    description = rec.description,
                    tags = baseStarter?.tags ?: listOf(cat.label, if (rec.priceRupees > 0) "Paid" else "Free"),
                    cloudSupported = rec.cloudSupported,
                    cloudCostPerHourRupees = rec.cloudCostPerHourRupees.toInt(),
                    miniGameType = miniGame,
                    ebookChapters = baseStarter?.ebookChapters ?: emptyList(),
                    appHighlights = baseStarter?.appHighlights ?: emptyList(),
                    updateNotes = baseStarter?.updateNotes ?: "",
                    adminPublished = true,
                    nativeCurrencyCode = rec.currencyCode.ifBlank { "INR" },
                    nativePrice = rec.nativePrice
                )
            }
            val remoteIds = mappedRemote.map { it.id }.toSet()
            mappedRemote + CatalogData.items.filter { it.id !in remoteIds }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CatalogData.items)

    val purchasesState: StateFlow<UiState<List<PurchasedItem>>> =
        repository.observePurchases(currentUserId)
            .map<List<PurchasedItem>, UiState<List<PurchasedItem>>> { UiState.Success(it) }
            .unwrapFirestoreErrors("Failed to load purchases")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val downloadsState: StateFlow<UiState<List<DownloadedItem>>> =
        repository.observeDownloads(currentUserId)
            .map<List<DownloadedItem>, UiState<List<DownloadedItem>>> { UiState.Success(it) }
            .unwrapFirestoreErrors("Failed to load downloads")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val cloudSessionsState: StateFlow<UiState<List<CloudGameSession>>> =
        repository.observeCloudSessions(currentUserId)
            .map<List<CloudGameSession>, UiState<List<CloudGameSession>>> { UiState.Success(it) }
            .unwrapFirestoreErrors("Failed to load cloud sessions")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
            .unwrapFirestoreErrors("Failed to load transactions")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val searchHistoryState: StateFlow<UiState<List<SearchHistoryEntry>>> =
        repository.observeSearchHistory(currentUserId)
            .map<List<SearchHistoryEntry>, UiState<List<SearchHistoryEntry>>> { UiState.Success(it) }
            .unwrapFirestoreErrors("Failed to load search history")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myIssuedRedeemCodesState: StateFlow<List<RedeemCodeRecord>> =
        repository.observeMyIssuedRedeemCodes(currentUserId, currentUserEmail)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myPaymentRequestsState: StateFlow<List<CodePaymentRequest>> =
        repository.observeMyPaymentRequests(currentUserId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminRedeemCodesState: StateFlow<List<RedeemCodeRecord>> =
        (if (isAdmin) repository.observeAdminRedeemCodes(currentUserId) else flowOf(emptyList()))
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminPaymentRequestsState: StateFlow<List<CodePaymentRequest>> =
        (if (isAdmin) repository.observeAllPaymentRequests(currentUserId) else flowOf(emptyList()))
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @Suppress("OPT_IN_USAGE")
    val detailReviews: StateFlow<List<ItemReview>> = _detailItemId
        .flatMapLatest { itemId ->
            if (itemId == null) {
                flowOf(emptyList())
            } else {
                repository.observeItemReviews(currentUserId, itemId)
                    .catch { error ->
                        if (error is CancellationException &&
                            generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
                        ) throw error
                        emit(emptyList())
                    }
                    .map { liveReviews ->
                        val seeds = CatalogData.starterReviews[itemId].orEmpty()
                        val liveIds = liveReviews.map { it.userId }.toSet()
                        liveReviews + seeds.filter { it.userId !in liveIds }
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(currentUserId, currentUserName, currentUserEmail)
            res.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not initialize ORVION profile",
                    isError = true
                )
            }
        }
        viewModelScope.launch {
            while (true) {
                _nowMillis.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
        if (isAdmin) {
            viewModelScope.launch {
                combine(
                    _autoProcessEnabled,
                    adminPaymentRequestsState,
                    availableRegions
                ) { enabled, requests, regions ->
                    Triple(enabled, requests, regions)
                }.collect { (enabled, requests, regions) ->
                    if (enabled) {
                        val pending = requests.filter {
                            it.status == "PAID_PENDING_CODE" && it.requestId !in autoProcessingIds
                        }
                        for (req in pending) {
                            autoProcessingIds.add(req.requestId)
                            val res = repository.autoIssueCodeForPaymentRequest(
                                adminUserId = currentUserId,
                                adminEmail = currentUserEmail,
                                request = req,
                                availableRegions = regions
                            )
                            res.onSuccess { code ->
                                _bannerEvent.value = ManonithUiEvent(
                                    "Auto-sent invitation code $code to ${req.userEmail} (${req.currencyCode})"
                                )
                            }
                            autoProcessingIds.remove(req.requestId)
                        }
                    }
                }
            }
        }
    }

    private fun <T> Flow<UiState<T>>.unwrapFirestoreErrors(
        fallbackMsg: String
    ): Flow<UiState<T>> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(UiState.Error(rootError.localizedMessage ?: fallbackMsg))
    }

    fun selectTab(tab: MainTab) {
        if (tab == MainTab.ADMIN && !isAdmin) return
        _selectedTab.value = tab
    }

    fun lockUserCurrency(region: AppRegion) {
        if (isCurrencyLocked.value) {
            _bannerEvent.value = ManonithUiEvent(
                "Currency is locked for ${currentUserEmail.ifBlank { "this email" }}. Delete wallet (clears all money) to select another currency.",
                isError = true
            )
            return
        }
        _selectedRegionOverride.value = region
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.selectAndLockUserCurrency(currentUserId, currentUserEmail, region)
            _isBusy.value = false
            res.onSuccess {
                _selectedRegionOverride.value = null
                _bannerEvent.value = ManonithUiEvent(
                    "Locked ${region.flag} ${region.countryName} (${region.currencyCode}) for ${currentUserEmail.ifBlank { "this email" }} lifetime!"
                )
            }.onFailure { err ->
                _selectedRegionOverride.value = null
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not lock currency",
                    isError = true
                )
            }
        }
    }

    fun deleteEmailWalletAndMoney() {
        val prevRegion = activeRegion.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteAndResetEmailWallet(currentUserId, currentUserEmail, prevRegion)
            _isBusy.value = false
            res.onSuccess { wiped ->
                _selectedRegionOverride.value = null
                val formattedWipe = RegionCatalog.formatBaseAmount(wiped, prevRegion)
                _bannerEvent.value = ManonithUiEvent(
                    "Email wallet deleted & reset ($formattedWipe ${prevRegion.currencyCode} wiped). You can now select any new currency!"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not delete wallet",
                    isError = true
                )
            }
        }
    }

    fun addRegionalFundsToEmailWallet(nativeAmount: Double, sourceLabel: String) {
        val region = activeRegion.value
        if (nativeAmount <= 0.0) {
            _bannerEvent.value = ManonithUiEvent("Enter an amount greater than 0", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addRegionalMoneyToWallet(
                userId = currentUserId,
                userEmail = currentUserEmail,
                region = region,
                nativeAmount = nativeAmount,
                sourceLabel = sourceLabel
            )
            _isBusy.value = false
            res.onSuccess {
                val formatted = RegionCatalog.formatNativeAmount(nativeAmount, region)
                _bannerEvent.value = ManonithUiEvent(
                    "Added $formatted to ${currentUserEmail.ifBlank { "your" }} wallet!"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not add funds",
                    isError = true
                )
            }
        }
    }

    fun submitPaidCodeRequest(
        nativeAmount: Double,
        paymentMethod: String,
        paymentReference: String,
        reservationNote: String
    ) {
        val region = activeRegion.value
        if (nativeAmount <= 0.0) {
            _bannerEvent.value = ManonithUiEvent("Enter a valid amount in ${region.currencyCode}", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitCodePaymentRequest(
                userId = currentUserId,
                userEmail = currentUserEmail,
                region = region,
                nativeAmount = nativeAmount,
                paymentMethod = paymentMethod,
                paymentReference = paymentReference,
                reservationNote = reservationNote
            )
            _isBusy.value = false
            res.onSuccess {
                val formatted = RegionCatalog.formatNativeAmount(nativeAmount, region)
                _bannerEvent.value = ManonithUiEvent(
                    "Payment recorded ($formatted ${region.currencyCode}). ${CatalogData.ADMIN_EMAIL} can now send your email-bound code!"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not submit code payment",
                    isError = true
                )
            }
        }
    }

    fun selectCategory(category: CatalogCategory?) {
        _selectedCategory.value = category
    }

    fun openSearch(open: Boolean) {
        _isSearchOpen.value = open
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
    }

    fun openItemDetails(item: CatalogItem) {
        _detailItemId.value = item.id
    }

    fun closeItemDetails() {
        _detailItemId.value = null
    }

    fun submitSearch(query: String = _searchQuery.value) {
        val clean = query.trim()
        _searchQuery.value = clean
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.addSearchHistory(currentUserId, clean, _searchFilter.value.ruleValue)
        }
    }

    fun applyHistoryQuery(entry: SearchHistoryEntry) {
        _searchQuery.value = entry.queryText
        _searchFilter.value = SearchFilter.fromRuleValue(entry.categoryFilter)
    }

    fun deleteSearchHistoryItem(historyId: String) {
        viewModelScope.launch {
            val res = repository.deleteSearchHistoryItem(currentUserId, historyId)
            res.onFailure {
                _bannerEvent.value = ManonithUiEvent("Failed to delete search item", isError = true)
            }
        }
    }

    fun clearAllSearchHistory() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.clearAllSearchHistory(currentUserId)
            _isBusy.value = false
            res.onSuccess { count ->
                val msg = if (count == 0) "Search history is already empty" else "Cleared $count search history items"
                _bannerEvent.value = ManonithUiEvent(msg)
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not clear search history",
                    isError = true
                )
            }
        }
    }

    fun buyOrDownloadItem(item: CatalogItem, isAlreadyPurchased: Boolean) {
        if (downloadJobs[item.id]?.isActive == true) return
        val needsPayment = item.priceRupees > 0 && !isAlreadyPurchased
        downloadJobs[item.id] = viewModelScope.launch {
            _downloadProgress.update { it + (item.id to 0.08f) }
            val steps = listOf(0.28f, 0.54f, 0.78f, 0.94f, 1.0f)
            for (p in steps) {
                delay(160L)
                _downloadProgress.update { it + (item.id to p) }
            }
            val region = activeRegion.value
            val result = if (needsPayment) {
                repository.purchaseAndDownloadItem(currentUserId, item, region)
            } else {
                repository.saveDownload(currentUserId, item)
            }
            _downloadProgress.update { it - item.id }
            result.onSuccess {
                val msg = if (needsPayment) {
                    val paidStr = RegionCatalog.formatPrice(item.priceRupees.toLong(), region)
                    "Purchased ${item.title} for $paidStr & downloaded! Future downloads are free."
                } else {
                    "${item.title} downloaded to Library"
                }
                _bannerEvent.value = ManonithUiEvent(msg)
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Download failed",
                    isError = true
                )
            }
        }
    }

    fun updateItemVersion(item: CatalogItem) {
        if (downloadJobs[item.id]?.isActive == true) return
        downloadJobs[item.id] = viewModelScope.launch {
            _downloadProgress.update { it + (item.id to 0.15f) }
            delay(250L)
            _downloadProgress.update { it + (item.id to 0.65f) }
            delay(250L)
            _downloadProgress.update { it + (item.id to 1.0f) }
            val result = repository.updateInstalledVersion(currentUserId, item)
            _downloadProgress.update { it - item.id }
            result.onSuccess {
                _bannerEvent.value = ManonithUiEvent("${item.title} updated to v${item.latestVersion}")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(err.localizedMessage ?: "Update failed", isError = true)
            }
        }
    }

    fun uninstallItem(itemId: String, title: String) {
        viewModelScope.launch {
            val res = repository.removeDownload(currentUserId, itemId)
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent("Uninstalled $title. You can re-download anytime without paying again.")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not uninstall item",
                    isError = true
                )
            }
        }
    }

    fun submitItemReview(itemId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitReview(
                userId = currentUserId,
                itemId = itemId,
                reviewerName = currentUserName,
                rating = rating,
                comment = comment
            )
            _isBusy.value = false
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent("Rating & review published!")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Download this item first to submit a review",
                    isError = true
                )
            }
        }
    }

    fun openCatalogItem(item: CatalogItem) {
        when (item.category) {
            CatalogCategory.EBOOK -> _activeReaderItem.value = item
            CatalogCategory.APP -> _activeAppLauncherItem.value = item
            CatalogCategory.GAME -> _activeLocalGame.value = item
            CatalogCategory.CLOUD -> _selectedTab.value = MainTab.CLOUD
        }
    }

    fun closeReader() {
        _activeReaderItem.value = null
    }

    fun closeAppLauncher() {
        _activeAppLauncherItem.value = null
    }

    fun closeLocalGame() {
        _activeLocalGame.value = null
    }

    fun resumeCloudSession(session: CloudGameSession) {
        _activeCloudSession.value = session
    }

    fun startOrResumeCloudPlay(game: CatalogItem, activeSessions: List<CloudGameSession>) {
        val now = System.currentTimeMillis()
        val existingActive = activeSessions.firstOrNull {
            it.gameId == game.id && it.status == "ACTIVE" && it.expiresAtMillis > now
        }
        if (existingActive != null) {
            _activeCloudSession.value = existingActive
            return
        }
        val region = activeRegion.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.startCloudSession(currentUserId, game, region)
            _isBusy.value = false
            res.onSuccess { session ->
                _activeCloudSession.value = session
                val cost = RegionCatalog.formatCloudRate(region)
                _bannerEvent.value = ManonithUiEvent("1-Hour Cloud Pass unlocked ($cost)!")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Insufficient balance for 1 hour of Cloud Play",
                    isError = true
                )
            }
        }
    }

    fun closeCloudSessionViewer() {
        _activeCloudSession.value = null
    }

    fun updateCloudHighScore(sessionId: String, score: Long) {
        val current = _activeCloudSession.value
        if (current != null && current.id == sessionId && score > current.highScore) {
            _activeCloudSession.value = current.copy(highScore = score)
        }
        viewModelScope.launch {
            repository.updateCloudSessionScore(currentUserId, sessionId, score)
        }
    }

    fun endCloudSessionNow(session: CloudGameSession) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.endCloudSession(currentUserId, session.id, session.highScore)
            _isBusy.value = false
            res.onSuccess {
                _activeCloudSession.value = null
                _bannerEvent.value = ManonithUiEvent("Cloud session ended")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not end session",
                    isError = true
                )
            }
        }
    }

    fun redeemVoucherToWallet(code: String) {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.isBlank()) {
            _bannerEvent.value = ManonithUiEvent("Enter a valid email-bound code", isError = true)
            return
        }
        val region = activeRegion.value
        val allRegions = availableRegions.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.redeemMoneyToWallet(
                userId = currentUserId,
                userEmail = currentUserEmail,
                userActiveRegion = region,
                code = cleanCode,
                availableRegions = allRegions
            )
            _isBusy.value = false
            res.onSuccess { (nativeAmt, currency, newCount) ->
                val formatted = RegionCatalog.formatNativeAmount(
                    nativeAmt,
                    RegionCatalog.findByCurrencyCode(currency, allRegions)
                )
                _bannerEvent.value = ManonithUiEvent(
                    "Redeemed $formatted ($currency) to ${currentUserEmail.ifBlank { "Wallet" }}! Redeem Count: #$newCount"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Redeem failed",
                    isError = true
                )
            }
        }
    }

    fun redeemWalletPayout(methodLabel: String, nativeAmount: Double) {
        val region = activeRegion.value
        val baseRupees = RegionCatalog.toBaseRupees(nativeAmount, region)
        if (baseRupees < 10L) {
            val minFormatted = RegionCatalog.formatBaseAmount(10L, region)
            _bannerEvent.value = ManonithUiEvent("Minimum wallet payout redeem is $minFormatted", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.redeemFromWallet(currentUserId, methodLabel, region, nativeAmount)
            _isBusy.value = false
            res.onSuccess { newCount ->
                val formatted = RegionCatalog.formatNativeAmount(nativeAmount, region)
                _bannerEvent.value = ManonithUiEvent(
                    "Redeemed $formatted via $methodLabel! Redeem Count: #$newCount"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not redeem from wallet",
                    isError = true
                )
            }
        }
    }

    fun adminAddCurrency(
        regionCode: String,
        countryName: String,
        flag: String,
        currencyCode: String,
        symbol: String,
        inrPerUnit: Double,
        decimals: Int
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminAddSupportedCurrency(
                userId = currentUserId,
                regionCode = regionCode,
                countryName = countryName,
                flag = flag,
                currencyCode = currencyCode,
                symbol = symbol,
                inrPerUnit = inrPerUnit,
                decimals = decimals
            )
            _isBusy.value = false
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent(
                    "Added $countryName ($currencyCode) currency by $currentUserEmail!"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not add currency",
                    isError = true
                )
            }
        }
    }

    fun adminPublishCatalogItem(
        title: String,
        subtitle: String,
        category: CatalogCategory,
        nativePrice: Double,
        region: AppRegion,
        sizeMb: Long,
        latestVersion: String,
        description: String,
        cloudSupported: Boolean
    ) {
        if (!isAdmin) return
        if (title.isBlank() || subtitle.isBlank() || description.isBlank()) {
            _bannerEvent.value = ManonithUiEvent("Fill in title, subtitle, and description", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.publishCatalogItem(
                userId = currentUserId,
                title = title,
                subtitle = subtitle,
                category = category,
                nativePrice = nativePrice,
                region = region,
                sizeMb = sizeMb,
                latestVersion = latestVersion,
                description = description,
                cloudSupported = cloudSupported
            )
            _isBusy.value = false
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent("Published $title to ORVION Store!")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(err.localizedMessage ?: "Failed to publish", isError = true)
            }
        }
    }

    fun adminBumpVersion(item: CatalogItem) {
        if (!isAdmin) return
        val parts = item.latestVersion.split(".").mapNotNull { it.toIntOrNull() }
        val nextVersion = if (parts.size == 3) {
            "${parts[0]}.${parts[1]}.${parts[2] + 1}"
        } else {
            "1.1.0"
        }
        viewModelScope.launch {
            val res = repository.bumpCatalogItemVersion(currentUserId, item, nextVersion)
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent("Pushed update v$nextVersion for ${item.title}")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(err.localizedMessage ?: "Failed to push update", isError = true)
            }
        }
    }

    fun adminUpdateCatalogItem(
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
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminUpdateCatalogItem(
                userId = currentUserId,
                itemId = itemId,
                category = category,
                title = title,
                subtitle = subtitle,
                nativePrice = nativePrice,
                region = region,
                sizeMb = sizeMb,
                latestVersion = latestVersion,
                description = description,
                cloudSupported = cloudSupported
            )
            _isBusy.value = false
            res.onSuccess {
                val priceLabel = if (nativePrice <= 0.0) "FREE" else RegionCatalog.formatNativeAmount(nativePrice, region)
                _bannerEvent.value = ManonithUiEvent("Updated $title ($priceLabel • v$latestVersion)!")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(err.localizedMessage ?: "Failed to update item", isError = true)
            }
        }
    }

    fun adminDeleteCatalogItem(itemId: String, title: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminDeleteCatalogItem(currentUserId, itemId)
            _isBusy.value = false
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent("Removed $title from ORVION Store")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(err.localizedMessage ?: "Failed to remove item", isError = true)
            }
        }
    }

    fun adminAtomicInventBatchCodes(
        countryRegion: AppRegion,
        targetEmailsRaw: String,
        nativeAmount: Double,
        codeType: String,
        label: String
    ) {
        if (!isAdmin) return
        val emails = targetEmailsRaw.split(',', '\n', ';')
            .map { it.trim().lowercase() }
            .filter { it.contains("@") }
        if (emails.isEmpty() || nativeAmount <= 0.0) {
            _bannerEvent.value = ManonithUiEvent("Enter one or more emails and a valid amount", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.atomicInventBatchCodes(
                userId = currentUserId,
                countryRegion = countryRegion,
                targetEmails = emails,
                nativeAmount = nativeAmount,
                codeType = codeType,
                label = label
            )
            _isBusy.value = false
            res.onSuccess { created ->
                val formatted = RegionCatalog.formatNativeAmount(nativeAmount, countryRegion)
                _bannerEvent.value = ManonithUiEvent(
                    "Atomically invented & published ${created.size} code(s) ($formatted ${countryRegion.currencyCode}): ${created.first()}"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(err.localizedMessage ?: "Atomic invention failed", isError = true)
            }
        }
    }

    fun adminCreateRedeemCode(
        code: String,
        countryRegion: AppRegion,
        targetEmail: String,
        nativeAmount: Double,
        codeType: String,
        label: String
    ) {
        if (!isAdmin) return
        val resolvedCode = code.trim().uppercase().ifBlank {
            "ORV-${countryRegion.code}-${UUID.randomUUID().toString().take(6).uppercase()}"
        }
        if (targetEmail.isBlank() || nativeAmount <= 0.0) {
            _bannerEvent.value = ManonithUiEvent("Enter target user email and amount", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createRedeemCode(
                userId = currentUserId,
                code = resolvedCode,
                countryRegion = countryRegion,
                targetEmail = targetEmail,
                nativeAmount = nativeAmount,
                codeType = codeType,
                label = label
            )
            _isBusy.value = false
            res.onSuccess {
                val formatted = RegionCatalog.formatNativeAmount(nativeAmount, countryRegion)
                _bannerEvent.value = ManonithUiEvent(
                    "Sent $resolvedCode ($formatted ${countryRegion.currencyCode}) for ${targetEmail.lowercase()} only!"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(err.localizedMessage ?: "Failed to create code", isError = true)
            }
        }
    }

    fun adminSetAutoProcessEnabled(enabled: Boolean) {
        if (!isAdmin) return
        _autoProcessEnabled.value = enabled
        _bannerEvent.value = ManonithUiEvent(
            if (enabled) "Automatic Invitation Code Sender ENABLED ($currentUserEmail)"
            else "Automatic Invitation Code Sender paused"
        )
    }

    fun adminProcessPaymentRequest(request: CodePaymentRequest) {
        if (!isAdmin) return
        val regions = availableRegions.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.autoIssueCodeForPaymentRequest(
                adminUserId = currentUserId,
                adminEmail = currentUserEmail,
                request = request,
                availableRegions = regions
            )
            _isBusy.value = false
            res.onSuccess { generatedCode ->
                _bannerEvent.value = ManonithUiEvent(
                    "Issued $generatedCode to ${request.userEmail} (${request.regionCode} • ${request.currencyCode})!"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not issue code",
                    isError = true
                )
            }
        }
    }

    fun adminProcessAllPendingRequests() {
        if (!isAdmin) return
        val pending = adminPaymentRequestsState.value.filter { it.status == "PAID_PENDING_CODE" }
        if (pending.isEmpty()) {
            _bannerEvent.value = ManonithUiEvent("No pending paid code requests right now")
            return
        }
        val regions = availableRegions.value
        viewModelScope.launch {
            _isBusy.value = true
            var count = 0
            for (req in pending) {
                val res = repository.autoIssueCodeForPaymentRequest(
                    adminUserId = currentUserId,
                    adminEmail = currentUserEmail,
                    request = req,
                    availableRegions = regions
                )
                if (res.isSuccess) count++
            }
            _isBusy.value = false
            _bannerEvent.value = ManonithUiEvent(
                "Auto-issued $count email-bound invitation code(s) by $currentUserEmail!"
            )
        }
    }

    fun adminToggleRedeemCode(codeId: String, active: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.toggleRedeemCodeActive(currentUserId, codeId, active)
        }
    }

    fun adminIssueWarning(targetEmail: String, reason: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminIssueWarning(
                adminUserId = currentUserId,
                adminEmail = currentUserEmail,
                targetEmail = targetEmail,
                reason = reason
            )
            _isBusy.value = false
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent(
                    "Sent warning to ${targetEmail.trim().lowercase()}"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not issue warning",
                    isError = true
                )
            }
        }
    }

    fun adminIssueTemporaryBan(targetEmail: String, reason: String, durationHours: Long) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminIssueTemporaryBan(
                adminUserId = currentUserId,
                adminEmail = currentUserEmail,
                targetEmail = targetEmail,
                reason = reason,
                durationHours = durationHours
            )
            _isBusy.value = false
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent(
                    "Temporary ${durationHours}h ban issued to ${targetEmail.trim().lowercase()}"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not issue temporary ban",
                    isError = true
                )
            }
        }
    }

    fun adminIssueLifelongBan(targetEmail: String, reason: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminIssueLifelongBan(
                adminUserId = currentUserId,
                adminEmail = currentUserEmail,
                targetEmail = targetEmail,
                reason = reason
            )
            _isBusy.value = false
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent(
                    "Lifelong ban applied to ${targetEmail.trim().lowercase()}"
                )
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(
                    err.localizedMessage ?: "Could not issue lifelong ban",
                    isError = true
                )
            }
        }
    }

    fun adminLiftBan(targetEmail: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = repository.adminLiftBan(currentUserId, targetEmail)
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent("Unbanned ${targetEmail.trim().lowercase()} — full ORVION access restored!")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(err.localizedMessage ?: "Could not unban user", isError = true)
            }
        }
    }

    fun adminRemoveBan(targetEmail: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = repository.adminRemoveBanRecord(currentUserId, targetEmail)
            res.onSuccess {
                _bannerEvent.value = ManonithUiEvent("Cleared all strikes & ban record for ${targetEmail.trim().lowercase()}")
            }.onFailure { err ->
                _bannerEvent.value = ManonithUiEvent(err.localizedMessage ?: "Could not remove ban record", isError = true)
            }
        }
    }

    fun dismissBanner() {
        _bannerEvent.value = null
    }

    fun filteredCatalog(items: List<CatalogItem>, query: String, filter: SearchFilter): List<CatalogItem> {
        val q = query.trim().lowercase()
        return items.filter { item ->
            val matchesFilter = when (filter) {
                SearchFilter.ALL -> true
                SearchFilter.EBOOK -> item.category == CatalogCategory.EBOOK
                SearchFilter.APP -> item.category == CatalogCategory.APP
                SearchFilter.GAME -> item.category == CatalogCategory.GAME
                SearchFilter.CLOUD -> item.category == CatalogCategory.CLOUD || item.cloudSupported
            }
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.subtitle.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.tags.any { it.lowercase().contains(q) }
            matchesFilter && matchesQuery
        }
    }
}
