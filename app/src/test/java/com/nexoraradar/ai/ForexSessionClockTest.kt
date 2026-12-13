package com.nexoraradar.ai

import com.nexoraradar.ai.domain.engine.ForexSessionClock
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ForexSessionClockTest {

    @Test
    fun `saturday instant reports weekend closure and all sessions closed`() {
        val saturday = Instant.parse("2026-12-12T12:00:00Z")
        val state = ForexSessionClock.evaluate(nowInstant = saturday)
        assertTrue(state.isWeekendClosed)
        assertTrue(state.sessions.none { it.isOpen })
    }

    @Test
    fun `london new york overlap detected on weekday 14 00 UTC`() {
        val weekdayOverlap = Instant.parse("2026-12-14T14:00:00Z")
        val state = ForexSessionClock.evaluate(nowInstant = weekdayOverlap)
        assertFalse(state.isWeekendClosed)
        assertNotNull(state.activeOverlapEn)
        assertTrue(state.activeOverlapEn!!.contains("London / New York"))
    }
}
