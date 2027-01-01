package com.assetguard.app.util

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * User-configurable warranty reminder rules (S-RMD-03 / S-SET-06).
 * Thresholds are days before the warranty end date; [onExpiry] is the 0-day rule.
 */
data class ReminderSettings(
    val notificationsEnabled: Boolean = true,
    val at30Days: Boolean = true,
    val at7Days: Boolean = true,
    val at1Day: Boolean = true,
    val onExpiry: Boolean = true
) {
    /** Enabled positive/expiry thresholds in days, largest first (30, 7, 1, 0). */
    fun enabledThresholds(): List<Int> {
        val result = mutableListOf<Int>()
        if (at30Days) result.add(30)
        if (at7Days) result.add(7)
        if (at1Day) result.add(1)
        if (onExpiry) result.add(0)
        return result
    }

    val anyThresholdEnabled: Boolean
        get() = at30Days || at7Days || at1Day || onExpiry
}

/** Minimal warranty input needed by the pure reminder calculations. */
data class WarrantyReminderCandidate(
    val assetId: Long,
    val assetName: String,
    val warrantyEnd: LocalDate
)

/** A warranty notification that is due on the evaluated day and not yet notified. */
data class DueWarrantyReminder(
    val key: String,
    val assetId: Long,
    val assetName: String,
    val warrantyEnd: LocalDate,
    val daysRemaining: Long,
    /** Threshold that fired (30/7/1/0), or null for the after-expiry notice. */
    val thresholdDays: Int?,
    val title: String,
    val body: String
)

/** One auto-generated Room reminder row planned by [ReminderEngine.planAutoReminderSync]. */
data class PlannedAutoReminder(
    val assetId: Long,
    val rule: String,
    val title: String,
    val thresholdDays: Int,
    val triggerDate: LocalDate
)

/** Minimal existing reminder state needed to plan an idempotent sync. */
data class ExistingReminderRef(
    val id: Long,
    val assetId: Long,
    val rule: String,
    val status: String
)

/** Inserts/deletes to apply so Room matches the current assets + rules. */
data class ReminderSyncPlan(
    val toInsert: List<PlannedAutoReminder>,
    val pendingReminderIdsToDelete: List<Long>
)

enum class ReminderSegment {
    UPCOMING,
    DONE,
    EXPIRED
}

/**
 * Pure warranty-reminder window math shared by the UI schedule, the daily
 * WorkManager check, and JVM unit tests. No Android types are used here.
 *
 * Delivery semantics: a threshold fires once, on the first daily check where
 * the asset is within that threshold's window and its key is not in
 * `alreadyNotifiedKeys`. The daily worker persists every posted key, which
 * makes repeated runs (including same-day retries) duplicate-free while still
 * allowing catch-up if the device was off on the exact trigger day.
 */
object ReminderEngine {

    const val RULE_EXPIRED = "WARRANTY_EXPIRED"
    const val RULE_MANUAL = "MANUAL"
    const val STATUS_PENDING = "PENDING"
    const val STATUS_DONE = "DONE"
    const val STATUS_SNOOZED = "SNOOZED"

    fun ruleForThreshold(thresholdDays: Int): String = "WARRANTY_${thresholdDays}D"

    fun triggerDate(warrantyEnd: LocalDate, thresholdDays: Int): LocalDate =
        warrantyEnd.minusDays(thresholdDays.toLong())

    fun warrantyKey(assetId: Long, thresholdDays: Int): String =
        "warranty:$assetId:$thresholdDays"

    fun expiredKey(assetId: Long): String = "warranty:$assetId:EXPIRED"

    fun manualReminderKey(reminderId: Long, dueAtEpochMillis: Long): String =
        "manual:$reminderId:$dueAtEpochMillis"

    /**
     * Countdown label for a reminder row's own due date (Phase 5 clarification:
     * rows must count down to `dueAt`, never to the linked warranty expiry).
     */
    fun dueCountdownLabel(dueDate: LocalDate, today: LocalDate): String {
        val days = ChronoUnit.DAYS.between(today, dueDate)
        return when {
            days < 0L -> "Overdue by ${-days}d"
            days == 0L -> "Due today"
            else -> "Due in ${days}d"
        }
    }

    /**
     * Separately-labelled warranty-expiry countdown for display alongside the
     * due-date countdown on auto warranty reminder rows.
     */
    fun warrantyCountdownLabel(warrantyEnd: LocalDate, today: LocalDate): String {
        val days = ChronoUnit.DAYS.between(today, warrantyEnd)
        return when {
            days < 0L -> "Warranty expired ${-days}d ago"
            days == 0L -> "Warranty expires today"
            else -> "Warranty: ${days}d left"
        }
    }

    /**
     * Due warranty notifications for [today]. Returns at most one reminder per
     * asset: the most specific (smallest) enabled threshold whose window
     * contains the remaining days, or the single expired notice.
     */
    fun dueWarrantyReminders(
        candidates: List<WarrantyReminderCandidate>,
        today: LocalDate,
        settings: ReminderSettings,
        alreadyNotifiedKeys: Set<String>
    ): List<DueWarrantyReminder> {
        if (!settings.notificationsEnabled) return emptyList()
        val thresholds = settings.enabledThresholds()
        return candidates.mapNotNull { candidate ->
            val daysRemaining = ChronoUnit.DAYS.between(today, candidate.warrantyEnd)
            if (daysRemaining < 0L) {
                if (!settings.onExpiry) {
                    null
                } else {
                    val key = expiredKey(candidate.assetId)
                    if (key in alreadyNotifiedKeys) {
                        null
                    } else {
                        DueWarrantyReminder(
                            key = key,
                            assetId = candidate.assetId,
                            assetName = candidate.assetName,
                            warrantyEnd = candidate.warrantyEnd,
                            daysRemaining = daysRemaining,
                            thresholdDays = null,
                            title = "Warranty expired — ${candidate.assetName}",
                            body = "${candidate.assetName} warranty ended on " +
                                "${candidate.warrantyEnd} (${-daysRemaining} days ago)."
                        )
                    }
                }
            } else {
                val activeThreshold = thresholds
                    .filter { it.toLong() >= daysRemaining }
                    .minOrNull()
                if (activeThreshold == null) {
                    null
                } else {
                    val key = warrantyKey(candidate.assetId, activeThreshold)
                    if (key in alreadyNotifiedKeys) {
                        null
                    } else {
                        DueWarrantyReminder(
                            key = key,
                            assetId = candidate.assetId,
                            assetName = candidate.assetName,
                            warrantyEnd = candidate.warrantyEnd,
                            daysRemaining = daysRemaining,
                            thresholdDays = activeThreshold,
                            title = if (activeThreshold == 0) {
                                "Warranty expires today — ${candidate.assetName}"
                            } else {
                                "Warranty reminder — ${candidate.assetName}"
                            },
                            body = "${candidate.assetName} warranty expires on " +
                                "${candidate.warrantyEnd} ($daysRemaining days remaining)."
                        )
                    }
                }
            }
        }.sortedWith(compareBy<DueWarrantyReminder> { it.daysRemaining }.thenBy { it.assetName })
    }

    /**
     * Plans the auto-generated Room rows for the current assets + rules.
     * Idempotent: a rule that already has a row for an asset is never planned
     * again. Only PENDING rows are ever deleted (when their threshold was
     * disabled); DONE and MANUAL rows are always left untouched.
     */
    fun planAutoReminderSync(
        candidates: List<WarrantyReminderCandidate>,
        existing: List<ExistingReminderRef>,
        settings: ReminderSettings,
        today: LocalDate
    ): ReminderSyncPlan {
        val thresholds = settings.enabledThresholds()
        val enabledRules = thresholds.map { ruleForThreshold(it) }.toMutableSet()
        if (settings.onExpiry) enabledRules.add(RULE_EXPIRED)

        val toDelete = existing
            .filter { ref ->
                ref.status == STATUS_PENDING &&
                    ref.rule.startsWith("WARRANTY") &&
                    ref.rule !in enabledRules
            }
            .map { it.id }

        val existingKeys = existing.map { it.assetId to it.rule }.toSet()
        val toInsert = mutableListOf<PlannedAutoReminder>()
        for (candidate in candidates) {
            val daysRemaining = ChronoUnit.DAYS.between(today, candidate.warrantyEnd)
            if (daysRemaining < 0L) {
                if (settings.onExpiry &&
                    (candidate.assetId to RULE_EXPIRED) !in existingKeys
                ) {
                    toInsert += PlannedAutoReminder(
                        assetId = candidate.assetId,
                        rule = RULE_EXPIRED,
                        title = "Warranty expired — ${candidate.assetName}",
                        thresholdDays = 0,
                        triggerDate = candidate.warrantyEnd
                    )
                }
                continue
            }
            val activeThreshold = thresholds
                .filter { it.toLong() >= daysRemaining }
                .minOrNull()
            for (threshold in thresholds) {
                val rule = ruleForThreshold(threshold)
                if ((candidate.assetId to rule) in existingKeys) continue
                val trigger = triggerDate(candidate.warrantyEnd, threshold)
                // Skip long-past thresholds except the currently active one,
                // which represents "inside this window right now".
                if (trigger.isBefore(today) && threshold != activeThreshold) continue
                toInsert += PlannedAutoReminder(
                    assetId = candidate.assetId,
                    rule = rule,
                    title = if (threshold == 0) {
                        "Warranty expires today — ${candidate.assetName}"
                    } else {
                        "Warranty expires in $threshold days — ${candidate.assetName}"
                    },
                    thresholdDays = threshold,
                    triggerDate = trigger
                )
            }
        }
        return ReminderSyncPlan(
            toInsert = toInsert.sortedWith(
                compareBy<PlannedAutoReminder> { it.assetId }.thenBy { it.triggerDate }
            ),
            pendingReminderIdsToDelete = toDelete
        )
    }

    /**
     * S-RMD-01 segment for a reminder row. Auto warranty rows whose trigger
     * date is in the past stay UPCOMING while the warranty is still active;
     * they move to EXPIRED only once the warranty itself has expired.
     * Snoozed reminders are UPCOMING, never EXPIRED.
     */
    fun segmentFor(
        status: String,
        rule: String,
        dueDate: LocalDate,
        warrantyEnd: LocalDate?,
        today: LocalDate
    ): ReminderSegment {
        if (status == STATUS_DONE) return ReminderSegment.DONE
        val isAuto = rule.startsWith("WARRANTY")
        val warrantyExpired = warrantyEnd != null && warrantyEnd.isBefore(today)
        if (isAuto && warrantyExpired) return ReminderSegment.EXPIRED
        if (dueDate.isBefore(today)) {
            return if (isAuto) ReminderSegment.UPCOMING else ReminderSegment.EXPIRED
        }
        return ReminderSegment.UPCOMING
    }
}
