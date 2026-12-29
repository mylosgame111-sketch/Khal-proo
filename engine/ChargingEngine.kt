package com.gameboost.engine

import com.gameboost.shizuku.ShizukuManager

/**
 * Bypass Charging: गेम खेल्दा फोन चार्ज गर्दा ब्याट्रीमा नगई सिधै
 * पावर सिस्टममा जान्छ। यो vendor-specific हो — multiple strategies try गर्छ।
 *
 * ⚠️ True bypass: Xiaomi (charge_control_bypass), OnePlus/OPPO (input_suspend),
 * Samsung (limited). अन्यमा "simulate" मात्र — ब्याट्री 100% देखाएर
 * charging बन्द गरिदिन्छ।
 */
object ChargingEngine {

    fun enable(): String {
        val attempts = listOf(
            // Xiaomi / Redmi
            "settings put system charge_control_bypass 1",
            // Xiaomi MiUI alternate
            "settings put secure charge_control_bypass 1",
            // OnePlus / OPPO (needs root usually)
            "echo 0 > /sys/class/power_supply/battery/battery_charging_enabled",
            // Samsung / Pixel (some)
            "settings put global bypass_charging_enabled 1",
            // Generic: simulate full + stop charging
            "dumpsys battery set ac 1",
            "dumpsys battery set level 100",
            "dumpsys battery set status 5"
        )
        val results = mutableListOf<String>()
        for (cmd in attempts) {
            val r = ShizukuManager.run(cmd)
            results += "$cmd => $r"
        }
        return results.joinToString("\n")
    }

    fun disable(): String {
        val attempts = listOf(
            "settings put system charge_control_bypass 0",
            "settings put secure charge_control_bypass 0",
            "echo 1 > /sys/class/power_supply/battery/battery_charging_enabled",
            "settings put global bypass_charging_enabled 0",
            "dumpsys battery reset"
        )
        val results = mutableListOf<String>()
        for (cmd in attempts) results += ShizukuManager.run(cmd)
        return results.joinToString("\n")
    }

    fun readStatus(): String {
        return try {
            val out = ShizukuManager.run("dumpsys battery")
            out.lines().filter {
                it.contains("status") || it.contains("level") ||
                it.contains("ac powered") || it.contains("charge")
            }.joinToString(" | ")
        } catch (t: Throwable) { "ERR: ${t.message}" }
    }
}
