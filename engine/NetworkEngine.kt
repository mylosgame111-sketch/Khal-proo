package com.gameboost.engine

import com.gameboost.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress

object NetworkEngine {

    /** Ping test — latency (ms) फर्काउँछ */
    suspend fun ping(host: String = "8.8.8.8"): Int = withContext(Dispatchers.IO) {
        try {
            val addr = InetAddress.getByName(host)
            val start = System.currentTimeMillis()
            if (addr.isReachable(2000)) {
                (System.currentTimeMillis() - start).toInt()
            } else -1
        } catch (t: Throwable) { -1 }
    }

    /** ADB/Shizuku मार्फत ping (अझ सटीक) */
    suspend fun pingShell(host: String = "8.8.8.8"): Int = withContext(Dispatchers.IO) {
        try {
            val out = ShizukuManager.run("ping -c 1 -W 2 $host")
            val m = Regex("time=([0-9.]+)").find(out)
            m?.groupValues?.get(1)?.toDoubleOrNull()?.toInt() ?: -1
        } catch (t: Throwable) { -1 }
    }

    /** Fast DNS enable (1.1.1.1 Cloudflare via Private DNS) */
    fun enableFastDns(): String {
        val r1 = ShizukuManager.run("settings put global private_dns_mode hostname")
        val r2 = ShizukuManager.run("settings put global private_dns_specifier one.one.one.one")
        return "$r1 | $r2"
    }

    fun disableFastDns(): String {
        val r1 = ShizukuManager.run("settings put global private_dns_mode off")
        val r2 = ShizukuManager.run("settings delete global private_dns_specifier")
        return "$r1 | $r2"
    }

    /** TCP buffer tweak (root चाहिन सक्छ, best effort) */
    fun optimizeTcp(): String {
        val cmds = listOf(
            "settings put global tcp_default_init_rwnd 60",
            "settings put global network_avoid_bad_wifi 1"
        )
        return cmds.joinToString("\n") { ShizukuManager.run(it) }
    }

    /** सबै settings reset */
    fun reset(): String {
        val cmds = listOf(
            "settings delete global tcp_default_init_rwnd",
            "settings delete global network_avoid_bad_wifi"
        )
        return cmds.joinToString("\n") { ShizukuManager.run(it) }
    }
}
