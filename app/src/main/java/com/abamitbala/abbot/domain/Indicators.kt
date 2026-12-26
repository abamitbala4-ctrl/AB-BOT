package com.abamitbala.abbot.domain

import kotlin.math.*

object Indicators {
    fun ema(values: List<Double>, period: Int): List<Double> {
        require(period > 0)
        if (values.isEmpty()) return emptyList()
        val alpha = 2.0 / (period + 1)
        val out = ArrayList<Double>(values.size)
        var prev = values.first()
        values.forEachIndexed { i, v ->
            prev = if (i == 0) v else alpha * v + (1 - alpha) * prev
            out.add(prev)
        }
        return out
    }

    fun rsi(values: List<Double>, period: Int = 14): Double? {
        if (values.size <= period) return null
        var gain = 0.0
        var loss = 0.0
        for (i in 1..period) {
            val d = values[i] - values[i - 1]
            if (d >= 0) gain += d else loss -= d
        }
        var avgGain = gain / period
        var avgLoss = loss / period
        for (i in period + 1 until values.size) {
            val d = values[i] - values[i - 1]
            avgGain = (avgGain * (period - 1) + max(d, 0.0)) / period
            avgLoss = (avgLoss * (period - 1) + max(-d, 0.0)) / period
        }
        if (avgLoss == 0.0) return 100.0
        return 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
    }

    fun atr(candles: List<Candle>, period: Int = 14): Double? {
        if (candles.size <= period) return null
        val tr = candles.drop(1).mapIndexed { i, c ->
            val prevClose = candles[i].close
            maxOf(c.high - c.low, abs(c.high - prevClose), abs(c.low - prevClose))
        }
        return tr.takeLast(period).average()
    }

    fun sma(values: List<Double>, period: Int): Double? =
        if (values.size < period) null else values.takeLast(period).average()
}
