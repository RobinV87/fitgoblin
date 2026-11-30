package com.fitgoblin

import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class IntakePaceTest {
    private val afternoon = LocalDateTime.of(2026, 11, 30, 16, 48)
    private val today = afternoon.toLocalDate().toEpochDay()

    @Test fun afternoonUsesExamplePaceButKeepsFullDayHighLimit() {
        val comparison = intakeComparison(1200.0, 2392, today, afternoon)!!
        assertEquals(IntakeBand.OnTarget, comparison.band)
        assertEquals("At or above example pace", comparison.label)
        assertEquals(1503, comparison.paceTarget)
        assertEquals(IntakeBand.Below, intakeComparison(700.0, 2392, today, afternoon)!!.band)
        assertEquals(IntakeBand.FarBelow, intakeComparison(400.0, 2392, today, afternoon)!!.band)
        assertEquals(IntakeBand.OnTarget, intakeComparison(2200.0, 2392, today, afternoon)!!.band)
        assertEquals(IntakeBand.FarAbove, intakeComparison(3000.0, 2392, today, afternoon)!!.band)
    }

    @Test fun beforePacePastDaysAndFutureDatesHaveClearRules() {
        assertNull(intakeComparison(0.0, 2000, today, afternoon.withHour(7)))
        assertNull(intakeComparison(0.0, 2000, today, afternoon.withHour(8).withMinute(0)))
        assertEquals(IntakeBand.FarBelow, intakeComparison(800.0, 2000, today - 1, afternoon)!!.band)
        assertEquals(IntakeBand.FarBelow, intakeComparison(800.0, 2000, today, afternoon.withHour(22))!!.band)
        assertNull(intakeComparison(100.0, 2000, today + 1, afternoon))
        assertNull(intakeComparison(Double.NaN, 2000, today, afternoon))
        assertNull(intakeComparison(100.0, 0, today, afternoon))
    }
}
