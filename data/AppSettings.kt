package com.gameboost.data

import android.content.Context

object AppSettings {
    private const val PREFS = "gameboost_settings"
    private fun p(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var coolingEnabled: Boolean
        get() = p(null).let { false } // unused; use overloads below

    fun isCooling(ctx: Context) = p(ctx).getBoolean("cooling", false)
    fun setCooling(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("cooling", v).apply()

    fun isBypass(ctx: Context) = p(ctx).getBoolean("bypass", false)
    fun setBypass(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("bypass", v).apply()

    fun isDnsFast(ctx: Context) = p(ctx).getBoolean("dns_fast", false)
    fun setDnsFast(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("dns_fast", v).apply()

    fun getCoolingThreshold(ctx: Context) = p(ctx).getFloat("cooling_temp", 42f)
    fun setCoolingThreshold(ctx: Context, v: Float) = p(ctx).edit().putFloat("cooling_temp", v).apply()
}
