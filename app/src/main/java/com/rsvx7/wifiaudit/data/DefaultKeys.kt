package com.rsvx7.wifiaudit.data

/**
 * قاعدة بيانات كلمات المرور الافتراضية + خوارزميات WPS PIN المعروفة.
 * لا تحتاج إنترنت.
 */
object DefaultKeys {

    val common: List<String> = listOf(
        "admin", "password", "12345678", "123456789", "1234567890", "1234567",
        "00000000", "11111111", "87654321", "12341234", "123123123",
        "wifi", "wifipassword", "internet", "guest", "home", "test",
        "Admin123", "admin123", "Admin1234", "password1", "Password1",
        "qwertyuiop", "1q2w3e4r", "1qaz2wsx", "zaq12wsx", "qwerty123",
        "iloveyou", "letmein", "welcome", "changeme", "default",
        "smartbro", "homewifi", "mywifi", "wlan", "telecom", "orange",
        "linksys", "netgear", "dlink", "tplink", "asus", "belkin",
        "zyxel", "tenda", "mikrotik", "huawei", "zte", "sagemcom",
        "TP-LINK", "Netgear", "D-Link", "ASUS", "Belkin", "Zyxel",
        "airtel", "jio", "bsnl", "vodafone", "stc", "mobily", "zain",
        "du", "etisalat", "ooredoo", "inwi", "maroc", "ooredoo123"
    )

    private val perVendor: Map<String, List<String>> = mapOf(
        "TP-Link" to listOf("admin", "12345678", "1234567890", "tplink", "TP-LINK", "tplinkwifi", "admin123"),
        "D-Link" to listOf("admin", "1234", "12345678", "dlink", "D-Link", "private", "public"),
        "Netgear" to listOf("password", "admin", "12345678", "netgear", "Netgear", "Netgear123"),
        "Asus" to listOf("admin", "admin123", "asusr", "asus", "ASUS", "1234567890"),
        "Belkin" to listOf("admin", "1234", "belkin", "Belkin", "12345678"),
        "Huawei" to listOf("admin", "12345678", "admin123", "huawei", "Huawei", "1234567890"),
        "ZTE" to listOf("admin", "12345678", "zte", "ZTE", "1234567890", "admin123"),
        "Tenda" to listOf("admin", "12345678", "tenda", "Tenda", "1234567890"),
        "MikroTik" to listOf("admin", "12345678", "mikrotik", "MikroTik"),
        "Ubiquiti" to listOf("admin", "ubnt", "ubiquiti", "Ubiquiti", "12345678"),
        "Sagemcom" to listOf("admin", "12345678", "sagemcom", "Sagemcom", "admin1234"),
        "Arris" to listOf("admin", "password", "1234", "arris", "Arris", "12345678"),
        "Technicolor" to listOf("admin", "12345678", "technicolor", "admin123", "Admin123"),
        "Sercomm" to listOf("admin", "12345678", "sercomm", "password"),
        "Askey" to listOf("admin", "12345678", "askey", "password"),
        "Cisco" to listOf("cisco", "Cisco", "admin", "1234", "12345678"),
        "Cisco-Linksys" to listOf("admin", "linksys", "Linksys", "1234", "password", "12345678"),
        "Linksys" to listOf("admin", "linksys", "Linksys", "1234", "password"),
        "Xiaomi" to listOf("12345678", "admin", "xiaomi", "Xiaomi", "1234567890"),
        "Sony" to listOf("admin", "1234", "sony", "Sony", "12345678"),
        "Nokia" to listOf("admin", "1234", "nokia", "Nokia", "12345678"),
        "Motorola" to listOf("admin", "motorola", "1234", "12345678"),
        "Aruba" to listOf("admin", "aruba", "Aruba", "12345678"),
        "Zyxel" to listOf("admin", "1234", "zyxel", "Zyxel", "12345678"),
        "VMware" to listOf("admin", "12345678", "password"),
        "Ralink" to listOf("admin", "12345678", "ralink"),
        "Atheros" to listOf("admin", "12345678"),
        "Epigram" to listOf("admin", "12345678")
    )

    fun forVendor(vendor: String): List<String> = perVendor[vendor] ?: emptyList()

    private val ssidHints: List<Pair<String, String>> = listOf(
        "tp-link" to "TP-Link",
        "tplink" to "TP-Link",
        "dlink" to "D-Link",
        "d-link" to "D-Link",
        "netgear" to "Netgear",
        "asus" to "Asus",
        "belkin" to "Belkin",
        "huawei" to "Huawei",
        "zte" to "ZTE",
        "tenda" to "Tenda",
        "mikrotik" to "MikroTik",
        "ubnt" to "Ubiquiti",
        "sagemcom" to "Sagemcom",
        "arris" to "Arris",
        "linksys" to "Cisco-Linksys",
        "xiaomi" to "Xiaomi",
        "redmi" to "Xiaomi",
        "zyxel" to "Zyxel",
        "technicolor" to "Technicolor"
    )

    fun vendorFromSsid(ssid: String): String? {
        val s = ssid.lowercase()
        return ssidHints.firstOrNull { s.contains(it.first) }?.second
    }

    private fun checksum(pin: Int): Int {
        var acc = 0
        var p = pin
        while (p > 0) {
            acc += 3 * (p % 10)
            p /= 10
            acc += p % 10
            p /= 10
        }
        return (10 - acc % 10) % 10
    }

    private fun macBytes(bssid: String): IntArray? {
        val parts = bssid.split(":", "-")
        if (parts.size != 6) return null
        return try {
            IntArray(6) { parts[it].toInt(16) }
        } catch (e: Exception) {
            null
        }
    }

    fun wpsPins(bssid: String, vendor: String): List<String> {
        val b = macBytes(bssid) ?: return emptyList()
        val out = mutableListOf<String>()

        fun push(n: Int) {
            val base = n % 10_000_000
            val pin = base * 10 + checksum(base)
            out.add(String.format("%08d", pin))
        }

        when (vendor) {
            "D-Link", "Cisco-Linksys", "Linksys" -> {
                push(b[3] shl 16 or (b[4] shl 8) or b[5])
                push(b[0] shl 16 or (b[1] shl 8) or b[2])
            }
            "Belkin" -> push(b[0] shl 16 or (b[1] shl 8) or b[2])
            "Asus" -> push(b[3] shl 16 or (b[4] shl 8) or b[5])
            "Huawei", "ZTE", "Tenda", "TP-Link" -> {
                val hex = bssid.replace(":", "").replace("-", "")
                val dec = hex.takeLast(8).toLongOrNull(16)
                if (dec != null) push(dec.toInt())
                push(b[3] shl 16 or (b[4] shl 8) or b[5])
            }
            else -> {
                push(b[3] shl 16 or (b[4] shl 8) or b[5])
                push(b[0] shl 16 or (b[1] shl 8) or b[2])
            }
        }
        return out.distinct()
    }
}
