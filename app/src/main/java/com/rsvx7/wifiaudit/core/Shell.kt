package com.rsvx7.wifiaudit.core

import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicBoolean

data class ShellResult(val code: Int, val out: String)

/** مشغّل أوامر root للتعامل مع أدوات aircrack-ng. */
object Shell {

    fun hasRoot(): Boolean = run("id").out.contains("uid=0")

    fun run(command: String, timeoutSec: Int = 25): ShellResult {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()

            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val sb = StringBuilder()
            val done = AtomicBoolean(false)

            val thread = Thread {
                try {
                    var line = reader.readLine()
                    while (line != null) {
                        sb.append(line).append('\n')
                        line = reader.readLine()
                    }
                } catch (e: Exception) {
                } finally {
                    done.set(true)
                }
            }
            thread.isDaemon = true
            thread.start()

            val deadline = System.currentTimeMillis() + timeoutSec * 1000L
            while (!done.get() && System.currentTimeMillis() < deadline) {
                Thread.sleep(60)
            }
            if (!done.get()) {
                process.destroy()
                sb.append("\n[انتهت المهلة]")
            }
            val code = try { process.exitValue() } catch (e: Exception) { -1 }
            ShellResult(code, sb.toString())
        } catch (e: Exception) {
            ShellResult(-1, "خطأ: ${e.message}")
        }
    }

    fun wifiInterface(): String? {
        val ip = run("ip -o link show").out
        val fromIp = Regex("\\d+: (wlan\\d+)").find(ip)?.groupValues?.get(1)
        if (fromIp != null) return fromIp
        val iw = run("iw dev").out
        return Regex("Interface (\\w+)").find(iw)?.groupValues?.get(1)
    }

    fun hasAircrack(): Boolean = run("which airodump-ng aircrack-ng aireplay-ng").out.contains("airodump-ng")

    fun hasMonitorMode(): Boolean {
        val iface = wifiInterface() ?: return false
        return run("iw dev $iface info").out.contains("type monitor")
    }

    fun enableMonitor(): String? {
        val iface = wifiInterface() ?: return null
        run("ip link set $iface down")
        run("iw dev $iface set type monitor")
        run("ip link set $iface up")
        return if (hasMonitorMode()) iface else null
    }

    fun disableMonitor() {
        val iface = wifiInterface() ?: return
        run("ip link set $iface down")
        run("iw dev $iface set type managed")
        run("ip link set $iface up")
    }

    fun workDir(): String = "/sdcard/WiFiX"

    fun prepareDir() {
        run("mkdir -p ${workDir()}")
    }
}
