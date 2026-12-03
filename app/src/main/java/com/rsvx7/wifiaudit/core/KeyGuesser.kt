package com.rsvx7.wifiaudit.core

import com.rsvx7.wifiaudit.data.DefaultKeys
import com.rsvx7.wifiaudit.data.GuessSource
import com.rsvx7.wifiaudit.data.KeyCandidate
import com.rsvx7.wifiaudit.data.WifiNetwork

/**
 * يبني قائمة مرشّحين مرتّبة حسب الاحتمال اعتماداً على:
 * الشركة، اسم الشبكة، MAC، وخوارزميات WPS.
 */
object KeyGuesser {

    fun build(network: WifiNetwork, wps: Boolean = true): List<KeyCandidate> {
        val out = LinkedHashMap<String, KeyCandidate>()

        fun add(value: String, source: GuessSource, score: Int) {
            val v = value.trim()
            if (v.length < 8 || v.length > 63) return
            val old = out[v]
            if (old == null || old.score < score) out[v] = KeyCandidate(v, source, score)
        }

        val vendor = network.vendor
        val ssidVendor = DefaultKeys.vendorFromSsid(network.ssid)
        val effectiveVendor = if (vendor != "غير معروفة") vendor else ssidVendor

        if (wps) {
            DefaultKeys.wpsPins(network.bssid, effectiveVendor ?: "").forEachIndexed { i, pin ->
                add(pin, GuessSource.WPS_PIN, 96 - i)
            }
        }

        effectiveVendor?.let { v ->
            DefaultKeys.forVendor(v).forEachIndexed { i, p ->
                add(p, GuessSource.VENDOR, 90 - i)
            }
        }

        val digits = network.ssid.filter { it.isDigit() }
        if (digits.length in 8..12) add(digits, GuessSource.SSID_PATTERN, 85)
        if (digits.length in 8..12) add(digits.take(8), GuessSource.SSID_PATTERN, 80)

        val compactSsid = network.ssid.filter { !it.isWhitespace() }
        if (compactSsid.length >= 8) add(compactSsid, GuessSource.SSID_PATTERN, 70)
        add(compactSsid.lowercase() + "123", GuessSource.SSID_PATTERN, 62)
        add(compactSsid + "123", GuessSource.SSID_PATTERN, 60)
        add(compactSsid + "2024", GuessSource.SSID_PATTERN, 55)
        add(compactSsid + "2025", GuessSource.SSID_PATTERN, 54)

        val macTail = network.bssid.replace(":", "")
        add(macTail.takeLast(8), GuessSource.MAC_DERIVED, 58)
        add(macTail.takeLast(8).lowercase(), GuessSource.MAC_DERIVED, 57)

        DefaultKeys.common.forEachIndexed { i, p ->
            add(p, GuessSource.COMMON, 50 - (i / 5))
        }

        for (start in listOf("1234567", "9876543", "1122334", "0")) {
            val base = (start + "000000000").take(8)
            add(base, GuessSource.NUMERIC, 40)
        }

        return out.values.sortedByDescending { it.score }.take(80)
    }
}
