package com.assetguard.app.util

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class WarrantyStatus {
    UNDER_WARRANTY,
    EXPIRING_SOON,
    EXPIRED,
    NO_WARRANTY
}

data class WarrantyEvaluation(
    val status: WarrantyStatus,
    val daysRemaining: Long?
)

/** Pure date calculations shared by warranty UI and its unit tests. */
object WarrantyUtils {
    const val EXPIRING_SOON_DAYS: Long = 30L

    fun evaluate(warrantyEnd: LocalDate?, today: LocalDate): WarrantyEvaluation {
        if (warrantyEnd == null) {
            return WarrantyEvaluation(WarrantyStatus.NO_WARRANTY, null)
        }
        val daysRemaining = daysBetween(today, warrantyEnd)
        val status = when {
            daysRemaining < 0L -> WarrantyStatus.EXPIRED
            daysRemaining <= EXPIRING_SOON_DAYS -> WarrantyStatus.EXPIRING_SOON
            else -> WarrantyStatus.UNDER_WARRANTY
        }
        return WarrantyEvaluation(status, daysRemaining)
    }

    fun daysBetween(from: LocalDate, to: LocalDate): Long =
        ChronoUnit.DAYS.between(from, to)

    fun addMonths(date: LocalDate, months: Long): LocalDate = date.plusMonths(months)

    fun addYears(date: LocalDate, years: Long): LocalDate = date.plusYears(years)
}
