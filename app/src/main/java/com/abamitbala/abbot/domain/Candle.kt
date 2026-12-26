package com.abamitbala.abbot.domain

data class Candle(
    val timeMillis: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double? = null,
    val isClosed: Boolean = true
) {
    init {
        require(open > 0 && high > 0 && low > 0 && close > 0)
        require(high >= maxOf(open, close, low))
        require(low <= minOf(open, close, high))
    }
}

enum class Direction { UP, DOWN, WAIT }

data class Forecast(
    val symbol: String,
    val direction: Direction,
    val score: Int,
    val confidence: Int,
    val horizonMinutes: Int,
    val reason: String,
    val generatedAt: Long = System.currentTimeMillis()
)
