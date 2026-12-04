package com.example.mindjar.features.home.domain.model

import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JarCycleTest {
    private val start = 1_800_000_000_000L
    private val day = TimeUnit.DAYS.toMillis(1)
    private val week = 7 * day

    @Test
    fun newAccountHasAnEmptyJarAndNoResetScheduled() {
        val cycle = currentJarCycle(emptyList(), start)

        assertTrue(cycle.records.isEmpty())
        assertNull(cycle.resetsAt)
    }

    @Test
    fun jarEmptiesAtTheDeadlineWithoutClearingTheJournal() {
        val first = entry(start)
        val last = entry(start + week - 1)
        val journal = listOf(first, last)

        assertEquals(JarCycle(journal, start + week), currentJarCycle(journal, start + week - 1))
        assertTrue(currentJarCycle(journal, start + week).records.isEmpty())
        assertEquals(listOf(first, last), journal)
    }

    @Test
    fun firstEntryAfterAnIdleWeekStartsItsOwnSevenDayCycle() {
        val expired = entry(start)
        val next = entry(start + 10 * day)
        val latest = entry(start + 13 * day)
        val journal = listOf(latest, expired, next)

        val cycle = currentJarCycle(journal, latest.createdAt)

        assertEquals(listOf(next, latest), cycle.records)
        assertEquals(next.createdAt + week, cycle.resetsAt)
    }

    @Test
    fun entryOnTheBoundaryIsTheFirstMarbleOfTheNextCycle() {
        val first = entry(start)
        val next = entry(start + week)

        assertEquals(JarCycle(listOf(next), start + 2 * week), currentJarCycle(listOf(first, next), next.createdAt))
    }

    private fun entry(time: Long) = EmotionRecord(time, EmotionType.HAPPY, "Gia đình", "", time)
}
