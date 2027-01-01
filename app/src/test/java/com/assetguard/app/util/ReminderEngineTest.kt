package com.assetguard.app.util

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderEngineTest {

    private val today: LocalDate = LocalDate.of(2027, 1, 1)

    private fun candidate(daysFromToday: Long, assetId: Long = 1L) =
        WarrantyReminderCandidate(
            assetId = assetId,
            assetName = "Widget",
            warrantyEnd = today.plusDays(daysFromToday)
        )

    @Test
    fun `fires 30 day threshold exactly 30 days before expiry`() {
        val due = ReminderEngine.dueWarrantyReminders(
            listOf(candidate(30)),
            today,
            ReminderSettings(),
            emptySet()
        )

        assertEquals(1, due.size)
        assertEquals(30, due[0].thresholdDays)
        assertEquals("warranty:1:30", due[0].key)
    }

    @Test
    fun `window catches up inside 30 days but never duplicates after notification`() {
        val insideWindow = candidate(20)

        val firstRun = ReminderEngine.dueWarrantyReminders(
            listOf(insideWindow),
            today,
            ReminderSettings(),
            emptySet()
        )
        assertEquals(1, firstRun.size)
        assertEquals(30, firstRun[0].thresholdDays)

        val secondRun = ReminderEngine.dueWarrantyReminders(
            listOf(insideWindow),
            today,
            ReminderSettings(),
            setOf(firstRun[0].key)
        )
        assertTrue(secondRun.isEmpty())
    }

    @Test
    fun `most specific threshold wins inside its window`() {
        val at7 = ReminderEngine.dueWarrantyReminders(
            listOf(candidate(7)),
            today,
            ReminderSettings(),
            setOf("warranty:1:30")
        )
        assertEquals(listOf(7), at7.map { it.thresholdDays })

        val at3After7Notified = ReminderEngine.dueWarrantyReminders(
            listOf(candidate(3)),
            today,
            ReminderSettings(),
            setOf("warranty:1:30", "warranty:1:7")
        )
        assertTrue(at3After7Notified.isEmpty())
    }

    @Test
    fun `fires 1 day and expiry day thresholds`() {
        val at1 = ReminderEngine.dueWarrantyReminders(
            listOf(candidate(1)),
            today,
            ReminderSettings(),
            setOf("warranty:1:30", "warranty:1:7")
        )
        assertEquals(listOf(1), at1.map { it.thresholdDays })

        val at0 = ReminderEngine.dueWarrantyReminders(
            listOf(candidate(0)),
            today,
            ReminderSettings(),
            setOf("warranty:1:30", "warranty:1:7", "warranty:1:1")
        )
        assertEquals(listOf(0), at0.map { it.thresholdDays })
        assertTrue(at0[0].title.contains("today"))
    }

    @Test
    fun `expired warranty fires once and only when expiry rule is enabled`() {
        val expired = candidate(-2)

        val first = ReminderEngine.dueWarrantyReminders(
            listOf(expired),
            today,
            ReminderSettings(),
            emptySet()
        )
        assertEquals(1, first.size)
        assertEquals(null, first[0].thresholdDays)
        assertEquals("warranty:1:EXPIRED", first[0].key)

        val again = ReminderEngine.dueWarrantyReminders(
            listOf(expired),
            today,
            ReminderSettings(),
            setOf(first[0].key)
        )
        assertTrue(again.isEmpty())

        val disabled = ReminderEngine.dueWarrantyReminders(
            listOf(expired),
            today,
            ReminderSettings(onExpiry = false),
            emptySet()
        )
        assertTrue(disabled.isEmpty())
    }

    @Test
    fun `master switch and disabled thresholds suppress delivery`() {
        val masterOff = ReminderEngine.dueWarrantyReminders(
            listOf(candidate(30)),
            today,
            ReminderSettings(notificationsEnabled = false),
            emptySet()
        )
        assertTrue(masterOff.isEmpty())

        val no30At20Days = ReminderEngine.dueWarrantyReminders(
            listOf(candidate(20)),
            today,
            ReminderSettings(at30Days = false),
            emptySet()
        )
        assertTrue(no30At20Days.isEmpty())

        val stillFiresAt7 = ReminderEngine.dueWarrantyReminders(
            listOf(candidate(7)),
            today,
            ReminderSettings(at30Days = false),
            emptySet()
        )
        assertEquals(listOf(7), stillFiresAt7.map { it.thresholdDays })
    }

    @Test
    fun `outside every window yields nothing`() {
        val due = ReminderEngine.dueWarrantyReminders(
            listOf(candidate(45)),
            today,
            ReminderSettings(),
            emptySet()
        )
        assertTrue(due.isEmpty())
    }

    @Test
    fun `trigger dates are warranty end minus threshold`() {
        val end = LocalDate.of(2027, 1, 31)
        assertEquals(LocalDate.of(2027, 1, 1), ReminderEngine.triggerDate(end, 30))
        assertEquals(LocalDate.of(2027, 1, 30), ReminderEngine.triggerDate(end, 1))
        assertEquals(end, ReminderEngine.triggerDate(end, 0))
    }

    @Test
    fun `sync plan inserts the full future schedule once and is then idempotent`() {
        val asset = candidate(45)

        val firstPlan = ReminderEngine.planAutoReminderSync(
            listOf(asset),
            emptyList(),
            ReminderSettings(),
            today
        )
        assertEquals(
            listOf("WARRANTY_30D", "WARRANTY_7D", "WARRANTY_1D", "WARRANTY_0D"),
            firstPlan.toInsert.map { it.rule }
        )
        assertTrue(firstPlan.pendingReminderIdsToDelete.isEmpty())

        val existing = firstPlan.toInsert.mapIndexed { index, planned ->
            ExistingReminderRef(
                id = (index + 1).toLong(),
                assetId = planned.assetId,
                rule = planned.rule,
                status = "PENDING"
            )
        }
        val secondPlan = ReminderEngine.planAutoReminderSync(
            listOf(asset),
            existing,
            ReminderSettings(),
            today
        )
        assertTrue(secondPlan.toInsert.isEmpty())
        assertTrue(secondPlan.pendingReminderIdsToDelete.isEmpty())
    }

    @Test
    fun `sync plan only deletes pending rows for disabled thresholds`() {
        val existing = listOf(
            ExistingReminderRef(1L, 1L, "WARRANTY_7D", "PENDING"),
            ExistingReminderRef(2L, 1L, "WARRANTY_30D", "DONE"),
            ExistingReminderRef(3L, 1L, "MANUAL", "PENDING")
        )

        val plan = ReminderEngine.planAutoReminderSync(
            listOf(candidate(20)),
            existing,
            ReminderSettings(at7Days = false),
            today
        )

        assertEquals(listOf(1L), plan.pendingReminderIdsToDelete)
        assertTrue(plan.toInsert.none { it.rule == "WARRANTY_7D" })
    }

    @Test
    fun `sync plan for expired asset creates only the expired row`() {
        val plan = ReminderEngine.planAutoReminderSync(
            listOf(candidate(-5)),
            emptyList(),
            ReminderSettings(),
            today
        )

        assertEquals(listOf("WARRANTY_EXPIRED"), plan.toInsert.map { it.rule })
        assertEquals(today.minusDays(5), plan.toInsert[0].triggerDate)
    }

    @Test
    fun `due countdown counts to the reminder due date`() {
        assertEquals("Due in 31d", ReminderEngine.dueCountdownLabel(today.plusDays(31), today))
        assertEquals("Due in 1d", ReminderEngine.dueCountdownLabel(today.plusDays(1), today))
        assertEquals("Due today", ReminderEngine.dueCountdownLabel(today, today))
        assertEquals("Overdue by 3d", ReminderEngine.dueCountdownLabel(today.minusDays(3), today))
    }

    @Test
    fun `warranty countdown is labelled separately from the due countdown`() {
        assertEquals(
            "Warranty: 30d left",
            ReminderEngine.warrantyCountdownLabel(today.plusDays(30), today)
        )
        assertEquals(
            "Warranty expires today",
            ReminderEngine.warrantyCountdownLabel(today, today)
        )
        assertEquals(
            "Warranty expired 2d ago",
            ReminderEngine.warrantyCountdownLabel(today.minusDays(2), today)
        )
    }

    @Test
    fun `30d reminder row shows due label not a 31-days-left warranty label`() {
        // Regression (Phase 4 QA): a 30-day warranty reminder must count down
        // to its own trigger/due date on the card, with warranty expiry shown
        // only as the separately labelled line — never "31 days left" on the row.
        val warrantyEnd = today.plusDays(31)
        val triggerDate = ReminderEngine.triggerDate(warrantyEnd, 30)

        assertEquals("Due in 1d", ReminderEngine.dueCountdownLabel(triggerDate, today))
        assertEquals(
            "Warranty: 31d left",
            ReminderEngine.warrantyCountdownLabel(warrantyEnd, today)
        )
    }

    @Test
    fun `segments classify done upcoming snoozed expired and overdue`() {
        val end = today.plusDays(10)

        assertEquals(
            ReminderSegment.DONE,
            ReminderEngine.segmentFor("DONE", "WARRANTY_30D", today.minusDays(3), end, today)
        )
        assertEquals(
            ReminderSegment.UPCOMING,
            ReminderEngine.segmentFor("SNOOZED", "MANUAL", today.plusDays(7), null, today)
        )
        assertEquals(
            ReminderSegment.EXPIRED,
            ReminderEngine.segmentFor("PENDING", "MANUAL", today.minusDays(1), null, today)
        )
        assertEquals(
            ReminderSegment.UPCOMING,
            ReminderEngine.segmentFor("PENDING", "WARRANTY_30D", today.minusDays(10), end, today)
        )
        assertEquals(
            ReminderSegment.EXPIRED,
            ReminderEngine.segmentFor(
                "PENDING",
                "WARRANTY_30D",
                today.minusDays(40),
                today.minusDays(1),
                today
            )
        )
    }
}
