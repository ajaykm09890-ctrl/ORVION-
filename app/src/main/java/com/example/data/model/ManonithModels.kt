package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CatalogCategory(val label: String, val ruleValue: String) {
    EBOOK("Ebooks", "EBOOK"),
    APP("Apps", "APP"),
    GAME("Games", "GAME"),
    CLOUD("Cloud Games", "CLOUD");

    companion object {
        fun fromRuleValue(raw: String): CatalogCategory {
            return entries.firstOrNull { it.ruleValue == raw } ?: GAME
        }
    }
}

enum class SearchFilter(val label: String, val ruleValue: String) {
    ALL("All", "ALL"),
    EBOOK("Ebooks", "EBOOK"),
    APP("Apps", "APP"),
    GAME("Games", "GAME"),
    CLOUD("Cloud", "CLOUD");

    companion object {
        fun fromRuleValue(raw: String): SearchFilter {
            return entries.firstOrNull { it.ruleValue == raw } ?: ALL
        }
    }
}

enum class MiniGameType {
    NEON_RACER,
    ORBITAL_BREAKER,
    VOID_DODGE,
    QUANTUM_TAP
}

data class EbookChapter(
    val title: String,
    val content: String
)

data class CatalogItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: CatalogCategory,
    val priceRupees: Int = 0,
    val sizeMb: Int,
    val rating: Float,
    val reviewCount: Int = 0,
    val latestVersion: String = "1.0.0",
    val initialInstallVersion: String = latestVersion,
    val updateNotes: String = "",
    val badge: String,
    val description: String,
    val tags: List<String>,
    val cloudSupported: Boolean = false,
    val cloudCostPerHourRupees: Int = 10,
    val miniGameType: MiniGameType? = null,
    val ebookChapters: List<EbookChapter> = emptyList(),
    val appHighlights: List<String> = emptyList(),
    val adminPublished: Boolean = false,
    val nativeCurrencyCode: String = "INR",
    val nativePrice: Double = priceRupees.toDouble()
)

@Keep
@IgnoreExtraProperties
data class SupportedCurrencyRecord(
    @DocumentId val id: String = "",
    val regionCode: String = "",
    val countryName: String = "",
    val flag: String = "",
    val currencyCode: String = "",
    val symbol: String = "",
    val inrPerUnit: Double = 1.0,
    val decimals: Long = 2L,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CatalogItemRecord(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = "GAME",
    val priceRupees: Long = 0L,
    val sizeMb: Long = 10L,
    val latestVersion: String = "1.0.0",
    val description: String = "",
    val cloudSupported: Boolean = false,
    val cloudCostPerHourRupees: Long = 10L,
    val currencyCode: String = "INR",
    val nativePrice: Double = 0.0,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ItemReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val reviewerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RedeemCodeRecord(
    @DocumentId val id: String = "",
    val code: String = "",
    val amountRupees: Long = 0L,
    val nativeAmount: Double = 0.0,
    val regionCode: String = "IN",
    val currencyCode: String = "INR",
    val targetEmail: String = "",
    val codeType: String = "REDEEM",
    val requestId: String = "",
    val claimedByEmail: String = "",
    val label: String = "",
    val active: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CodePaymentRequest(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val regionCode: String = "IN",
    val currencyCode: String = "INR",
    val nativeAmount: Double = 0.0,
    val amountRupees: Long = 0L,
    val paymentMethod: String = "",
    val paymentReference: String = "",
    val reservationNote: String = "",
    val status: String = "PAID_PENDING_CODE",
    val issuedCode: String = "",
    val sentByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchasedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val title: String = "",
    val category: String = "EBOOK",
    val pricePaidRupees: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RedeemedCodeClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val amountRupees: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmailCurrencyLock(
    @DocumentId val id: String = "",
    val emailKey: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val regionCode: String = "IN",
    val currencyCode: String = "INR",
    val locked: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserWalletProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val userEmail: String = "",
    val regionCode: String = "IN",
    val currencyCode: String = "INR",
    val currencyLocked: Boolean = false,
    val walletBalanceRupees: Long = 0L,
    val redeemCount: Long = 0L,
    val totalRedeemedRupees: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DownloadedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val title: String = "",
    val category: String = "EBOOK",
    val sizeMb: Long = 0L,
    val subtitle: String = "",
    val installedVersion: String = "1.0.0",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudGameSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameId: String = "",
    val gameTitle: String = "",
    val costRupees: Long = 10L,
    val durationMinutes: Long = 60L,
    val highScore: Long = 0L,
    val status: String = "ACTIVE",
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "REDEEM_IN",
    val title: String = "",
    val codeOrMethod: String = "",
    val amountRupees: Long = 0L,
    val currencyCode: String = "INR",
    val nativeAmount: Double = 0.0,
    val redeemNumber: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SearchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val queryText: String = "",
    val categoryFilter: String = "ALL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BannedUserRecord(
    @DocumentId val id: String = "",
    val bannedEmail: String = "",
    val reason: String = "",
    val banStage: String = "WARNING", // WARNING, TEMPORARY, LIFELONG, CLEARED
    val active: Boolean = false,
    val warningCount: Long = 0L,
    val tempBanCount: Long = 0L,
    val tempBanUntilMillis: Long = 0L,
    val bannedByEmail: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCurrentlyBlocked(nowMillis: Long): Boolean = when {
        !active -> false
        banStage == "TEMPORARY" -> tempBanUntilMillis > nowMillis
        banStage == "LIFELONG" -> true
        else -> active
    }
}
