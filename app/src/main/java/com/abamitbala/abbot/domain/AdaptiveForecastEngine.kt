package com.abamitbala.abbot.domain

import kotlin.math.abs
import kotlin.math.roundToInt

object AdaptiveForecastEngine {
    fun analyze(symbol: String, input: List<Candle>, horizonMinutes: Int): Forecast {
        require(horizonMinutes in listOf(1, 5))
        val candles = input.filter { it.isClosed }.sortedBy { it.timeMillis }
        if (candles.size < 55) return Forecast(symbol, Direction.WAIT, 0, 0, horizonMinutes,
            "কমপক্ষে ৫৫টি closed candle প্রয়োজন।")
        val closes = candles.map { it.close }
        val ema9 = Indicators.ema(closes, 9).last()
        val ema20 = Indicators.ema(closes, 20).last()
        val ema50 = Indicators.ema(closes, 50).last()
        val rsi = Indicators.rsi(closes) ?: return Forecast(symbol, Direction.WAIT, 0, 0, horizonMinutes, "RSI data অপর্যাপ্ত")
        var raw = 0
        val reasons = mutableListOf<String>()
        if (ema9 > ema20) { raw += 20; reasons += "EMA9 > EMA20" } else { raw -= 20; reasons += "EMA9 < EMA20" }
        if (ema20 > ema50) { raw += 25; reasons += "EMA20 > EMA50" } else { raw -= 25; reasons += "EMA20 < EMA50" }
        if (closes.last() > ema20) raw += 15 else raw -= 15
        if (rsi in 52.0..68.0) { raw += 15; reasons += "RSI bullish zone" }
        else if (rsi in 32.0..48.0) { raw -= 15; reasons += "RSI bearish zone" }
        else if (rsi > 75 || rsi < 25) reasons += "RSI extreme: reversal risk"
        val direction = when {
            raw >= 35 -> Direction.UP
            raw <= -35 -> Direction.DOWN
            else -> Direction.WAIT
        }
        val score = abs(raw).coerceIn(0, 100)
        // This is a heuristic score, not a statistically calibrated probability.
        val confidence = if (direction == Direction.WAIT) 0 else (50 + score / 2).coerceAtMost(85)
        return Forecast(symbol, direction, score, confidence, horizonMinutes,
            "Heuristic only. ${reasons.joinToString("; ")}. RSI=${rsi.roundToInt()}")
    }
}
