package com.nexoraradar.ai.domain.engine

import com.nexoraradar.ai.domain.model.ForexSessionId
import com.nexoraradar.ai.domain.model.SessionClockState
import com.nexoraradar.ai.domain.model.SessionInfo
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.MonthDay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object ForexSessionClock {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val majorHolidays = mapOf(
        MonthDay.of(1, 1) to ("New Year's Day (Global FX Liquidity Low)" to "নববর্ষ (মার্কেট তারল্য কম)"),
        MonthDay.of(12, 25) to ("Christmas Day (Major FX Desks Closed)" to "বড়দিন (প্রধান ফরেক্স ডেস্ক বন্ধ)")
    )

    fun evaluate(
        nowInstant: Instant = Instant.now(),
        lastMarketDataTimestampMs: Long = nowInstant.toEpochMilli(),
        localZoneId: ZoneId = ZoneId.systemDefault()
    ): SessionClockState {
        val utcNow = ZonedDateTime.ofInstant(nowInstant, ZoneId.of("UTC"))
        val localNow = ZonedDateTime.ofInstant(nowInstant, localZoneId)

        // Standard global FX weekend closure: Friday 22:00 UTC to Sunday 22:00 UTC
        val isWeekendClosed = when (utcNow.dayOfWeek) {
            DayOfWeek.SATURDAY -> true
            DayOfWeek.FRIDAY -> utcNow.hour >= 22
            DayOfWeek.SUNDAY -> utcNow.hour < 22
            else -> false
        }

        val holiday = majorHolidays[MonthDay.from(utcNow)]

        val sessions = ForexSessionId.entries.map { session ->
            val zone = ZoneId.of(session.zoneId)
            val zoned = ZonedDateTime.ofInstant(nowInstant, zone)
            val isDst = zone.rules.isDaylightSavings(nowInstant)

            // Typical local institutional desk hours (08:00 - 17:00 local)
            val openHour = 8
            val closeHour = 17
            val isWeekdayInZone = zoned.dayOfWeek != DayOfWeek.SATURDAY && zoned.dayOfWeek != DayOfWeek.SUNDAY
            val isOpen = !isWeekendClosed && holiday == null && isWeekdayInZone &&
                zoned.hour in openHour until closeHour

            val nextTransition = if (isOpen) {
                zoned.withHour(closeHour).withMinute(0).withSecond(0)
            } else {
                var target = zoned.withHour(openHour).withMinute(0).withSecond(0)
                if (!target.isAfter(zoned)) target = target.plusDays(1)
                while (target.dayOfWeek == DayOfWeek.SATURDAY || target.dayOfWeek == DayOfWeek.SUNDAY) {
                    target = target.plusDays(1)
                }
                target
            }

            SessionInfo(
                id = session,
                isOpen = isOpen,
                openHourLocal = openHour,
                closeHourLocal = closeHour,
                localTimeFormatted = zoned.format(timeFormatter),
                isDstActive = isDst,
                minutesUntilTransition = Duration.between(zoned, nextTransition).toMinutes().coerceAtLeast(0)
            )
        }

        val openIds = sessions.filter { it.isOpen }.map { it.id }.toSet()
        val (overlapEn, overlapBn) = when {
            ForexSessionId.LONDON in openIds && ForexSessionId.NEW_YORK in openIds ->
                "London / New York Overlap (Peak Liquidity)" to "লন্ডন ও নিউ ইয়র্ক ওভারল্যাপ (সর্বোচ্চ তারল্য)"
            ForexSessionId.TOKYO in openIds && ForexSessionId.LONDON in openIds ->
                "Tokyo / London Overlap" to "টোকিও ও লন্ডন ওভারল্যাপ"
            ForexSessionId.SYDNEY in openIds && ForexSessionId.TOKYO in openIds ->
                "Sydney / Tokyo Overlap" to "সিডনি ও টোকিও ওভারল্যাপ"
            else -> null to null
        }

        val freshnessSec = ((nowInstant.toEpochMilli() - lastMarketDataTimestampMs) / 1000L).coerceAtLeast(0L)

        return SessionClockState(
            utcTimeFormatted = utcNow.format(timeFormatter),
            deviceTimeFormatted = localNow.format(timeFormatter),
            sessions = sessions,
            activeOverlapEn = overlapEn,
            activeOverlapBn = overlapBn,
            isWeekendClosed = isWeekendClosed,
            holidayNoticeEn = holiday?.first,
            holidayNoticeBn = holiday?.second,
            dataFreshnessSeconds = freshnessSec
        )
    }
}
