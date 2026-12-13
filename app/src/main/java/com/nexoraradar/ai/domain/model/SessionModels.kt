package com.nexoraradar.ai.domain.model

enum class ForexSessionId(val zoneId: String, val labelEn: String, val labelBn: String) {
    SYDNEY("Australia/Sydney", "Sydney", "সিডনি"),
    TOKYO("Asia/Tokyo", "Tokyo", "টোকিও"),
    LONDON("Europe/London", "London", "লন্ডন"),
    NEW_YORK("America/New_York", "New York", "নিউ ইয়র্ক")
}

data class SessionInfo(
    val id: ForexSessionId,
    val isOpen: Boolean,
    val openHourLocal: Int,
    val closeHourLocal: Int,
    val localTimeFormatted: String,
    val isDstActive: Boolean,
    val minutesUntilTransition: Long
)

data class SessionClockState(
    val utcTimeFormatted: String,
    val deviceTimeFormatted: String,
    val sessions: List<SessionInfo>,
    val activeOverlapEn: String?,
    val activeOverlapBn: String?,
    val isWeekendClosed: Boolean,
    val holidayNoticeEn: String?,
    val holidayNoticeBn: String?,
    val dataFreshnessSeconds: Long
)
