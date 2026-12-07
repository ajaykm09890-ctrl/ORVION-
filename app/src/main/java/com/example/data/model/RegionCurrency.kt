package com.example.data.model

import java.util.Locale
import kotlin.math.roundToLong

data class AppRegion(
    val code: String,
    val countryName: String,
    val flag: String,
    val currencyCode: String,
    val symbol: String,
    val inrPerUnit: Double,
    val decimals: Int,
    val quickAmounts: List<Long>,
    val adminAdded: Boolean = false
)

object RegionCatalog {
    val builtInRegions: List<AppRegion> = listOf(
        AppRegion("IN", "India", "\uD83C\uDDEE\uD83C\uDDF3", "INR", "₹", 1.0, 0, listOf(50L, 100L, 500L)),
        AppRegion("US", "United States", "\uD83C\uDDFA\uD83C\uDDF8", "USD", "$", 85.0, 2, listOf(5L, 10L, 25L)),
        AppRegion("EU", "Eurozone", "\uD83C\uDDEA\uD83C\uDDFA", "EUR", "€", 92.0, 2, listOf(5L, 10L, 25L)),
        AppRegion("GB", "United Kingdom", "\uD83C\uDDEC\uD83C\uDDE7", "GBP", "£", 108.0, 2, listOf(5L, 10L, 20L)),
        AppRegion("JP", "Japan", "\uD83C\uDDEF\uD83C\uDDF5", "JPY", "¥", 0.56, 0, listOf(500L, 1000L, 3000L)),
        AppRegion("AE", "UAE", "\uD83C\uDDE6\uD83C\uDDEA", "AED", "د.إ ", 23.1, 2, listOf(20L, 50L, 100L)),
        AppRegion("SG", "Singapore", "\uD83C\uDDF8\uD83C\uDDEC", "SGD", "S$", 63.0, 2, listOf(5L, 15L, 30L)),
        AppRegion("AU", "Australia", "\uD83C\uDDE6\uD83C\uDDFA", "AUD", "A$", 55.0, 2, listOf(10L, 20L, 50L)),
        AppRegion("CA", "Canada", "\uD83C\uDDE8\uD83C\uDDE6", "CAD", "C$", 61.0, 2, listOf(10L, 20L, 50L)),
        AppRegion("BR", "Brazil", "\uD83C\uDDE7\uD83C\uDDF7", "BRL", "R$", 15.0, 2, listOf(20L, 50L, 100L)),
        AppRegion("KR", "South Korea", "\uD83C\uDDF0\uD83C\uDDF7", "KRW", "₩", 0.062, 0, listOf(5000L, 10000L, 30000L)),
        AppRegion("SA", "Saudi Arabia", "\uD83C\uDDF8\uD83C\uDDE6", "SAR", "﷼ ", 22.6, 2, listOf(20L, 50L, 100L))
    )

    val regions: List<AppRegion>
        get() = builtInRegions

    val defaultRegion: AppRegion = builtInRegions.first()

    fun mergeWithCustom(custom: List<SupportedCurrencyRecord>): List<AppRegion> {
        val customRegions = custom.map { rec ->
            val baseQuick = if (rec.inrPerUnit >= 20.0) {
                listOf(5L, 10L, 25L)
            } else if (rec.inrPerUnit >= 1.0) {
                listOf(50L, 100L, 500L)
            } else {
                listOf(500L, 1000L, 5000L)
            }
            AppRegion(
                code = rec.regionCode.uppercase(),
                countryName = rec.countryName,
                flag = rec.flag.ifBlank { "\uD83C\uDFF3\uFE0F" },
                currencyCode = rec.currencyCode.uppercase(),
                symbol = rec.symbol,
                inrPerUnit = rec.inrPerUnit.coerceAtLeast(0.001),
                decimals = rec.decimals.toInt().coerceIn(0, 2),
                quickAmounts = baseQuick,
                adminAdded = true
            )
        }
        val customMap = customRegions.associateBy { it.code.uppercase() }
        val mergedBuiltIns = builtInRegions.map { base ->
            customMap[base.code.uppercase()] ?: base
        }
        val extraCustom = customRegions.filter { c ->
            builtInRegions.none { it.code.equals(c.code, ignoreCase = true) }
        }
        return mergedBuiltIns + extraCustom
    }

    fun findByRegionCode(code: String?, available: List<AppRegion> = builtInRegions): AppRegion {
        if (code.isNullOrBlank()) return available.firstOrNull() ?: defaultRegion
        return available.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: defaultRegion
    }

    fun findByCurrencyCode(currencyCode: String?, available: List<AppRegion> = builtInRegions): AppRegion {
        if (currencyCode.isNullOrBlank()) return available.firstOrNull() ?: defaultRegion
        return available.firstOrNull { it.currencyCode.equals(currencyCode, ignoreCase = true) } ?: defaultRegion
    }

    fun toBaseRupees(nativeAmount: Double, region: AppRegion): Long {
        if (nativeAmount <= 0.0) return 0L
        return (nativeAmount * region.inrPerUnit).roundToLong().coerceIn(1L, 500000L)
    }

    fun fromBaseRupees(baseRupees: Long, region: AppRegion): Double {
        return baseRupees.toDouble() / region.inrPerUnit
    }

    fun formatNativeAmount(nativeAmount: Double, region: AppRegion): String {
        return if (region.decimals == 0) {
            "${region.symbol}${nativeAmount.roundToLong()}"
        } else {
            val formatted = String.format(Locale.US, "%.2f", nativeAmount)
            "${region.symbol}$formatted"
        }
    }

    fun formatBaseAmount(baseRupees: Long, region: AppRegion): String {
        if (region.currencyCode == "INR") {
            return "${region.symbol}$baseRupees"
        }
        return formatNativeAmount(fromBaseRupees(baseRupees, region), region)
    }

    fun formatPrice(baseRupees: Long, region: AppRegion): String {
        if (baseRupees <= 0L) return "FREE"
        return formatBaseAmount(baseRupees, region)
    }

    fun formatCloudRate(region: AppRegion): String {
        return "${formatBaseAmount(10L, region)}/hr"
    }
}
