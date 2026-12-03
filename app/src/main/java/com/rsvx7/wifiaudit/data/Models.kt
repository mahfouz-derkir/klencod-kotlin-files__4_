package com.rsvx7.wifiaudit.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** شبكة واي فاي مكتشفة. */
data class WifiNetwork(
    val ssid: String,
    val bssid: String,
    val frequency: Int,
    val level: Int,
    val capabilities: String,
    val seenAt: Long = System.currentTimeMillis()
) {
    val band: String
        get() = when {
            frequency in 2400..2500 -> "2.4 GHz"
            frequency in 4900..5900 -> "5 GHz"
            frequency in 5925..7125 -> "6 GHz"
            else -> "?"
        }

    val channel: Int
        get() = when {
            frequency in 2412..2472 -> (frequency - 2407) / 5
            frequency == 2484 -> 14
            frequency in 5000..5900 -> (frequency - 5000) / 5
            frequency in 5955..7115 -> (frequency - 5950) / 5
            else -> 0
        }

    val security: String
        get() = when {
            capabilities.contains("SAE", true) || capabilities.contains("WPA3", true) -> "WPA3"
            capabilities.contains("RSN", true) || capabilities.contains("WPA2", true) -> "WPA2"
            capabilities.contains("WPA", true) -> "WPA"
            capabilities.contains("WEP", true) -> "WEP"
            else -> "OPEN"
        }

    val isOpen: Boolean get() = security == "OPEN"

    val vendor: String get() = VendorDb.lookup(bssid)

    val strength: Int
        get() = when {
            level >= -50 -> 4
            level >= -65 -> 3
            level >= -78 -> 2
            level >= -88 -> 1
            else -> 0
        }

    val levelLabel: String
        get() = when (strength) {
            4 -> "ممتاز"
            3 -> "جيد"
            2 -> "متوسط"
            1 -> "ضعيف"
            else -> "ضعيف جداً"
        }

    val timeLabel: String
        get() = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(seenAt))

    /** مفتاح فريد يمنع تكرار نفس الشبكة في القائمة. */
    val key: String get() = "$bssid|$ssid"
}

/** مصدر التخمين. */
enum class GuessSource { COMMON, VENDOR, SSID_PATTERN, WPS_PIN, MAC_DERIVED, NUMERIC }

/** مرشّح كلمة مرور واحد. */
data class KeyCandidate(
    val value: String,
    val source: GuessSource,
    val score: Int
) {
    val sourceLabel: String
        get() = when (source) {
            GuessSource.COMMON -> "قائمة عامة"
            GuessSource.VENDOR -> "افتراضي الشركة"
            GuessSource.SSID_PATTERN -> "نمط الاسم"
            GuessSource.WPS_PIN -> "خوارزمية WPS"
            GuessSource.MAC_DERIVED -> "مشتق من MAC"
            GuessSource.NUMERIC -> "تسلسل رقمي"
        }
}

/** نتيجة عملية كاملة لشبكة. */
data class AuditReport(
    val network: WifiNetwork,
    val candidates: List<KeyCandidate>,
    val capturePath: String? = null,
    val crackedKey: String? = null
)
