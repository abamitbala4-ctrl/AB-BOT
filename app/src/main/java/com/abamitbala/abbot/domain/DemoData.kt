package com.abamitbala.abbot.domain

object DemoData {
    fun candles(): List<Candle> {
        var p = 1.0800
        return (0 until 100).map { i ->
            val drift = if (i % 17 < 10) 0.00008 else -0.000025
            val o = p
            p += drift + (if (i % 3 == 0) 0.000015 else -0.00001)
            val c = p
            Candle(i * 60_000L, o, maxOf(o, c) + 0.00006, minOf(o, c) - 0.00006, c)
        }
    }
}
