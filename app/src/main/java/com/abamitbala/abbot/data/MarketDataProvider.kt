package com.abamitbala.abbot.data

import com.abamitbala.abbot.domain.Candle

/**
 * Implement each provider against its official API terms and schema.
 * Never map ordinary FX prices to Quotex OTC prices.
 */
interface MarketDataProvider {
    val providerId: String
    suspend fun getCandles(symbol: String, interval: String, limit: Int): Result<List<Candle>>
}

class MarketDataRepository(private val providers: List<MarketDataProvider>) {
    suspend fun load(symbol: String, interval: String, limit: Int): Result<Pair<String, List<Candle>>> {
        var lastError: Throwable? = null
        for (provider in providers) {
            val result = runCatching { provider.getCandles(symbol, interval, limit).getOrThrow() }
            if (result.isSuccess) {
                val candles = result.getOrThrow().sortedBy { it.timeMillis }
                if (candles.size >= 55 && candles.zipWithNext().all { it.first.timeMillis < it.second.timeMillis }) {
                    return Result.success(provider.providerId to candles)
                }
            } else lastError = result.exceptionOrNull()
        }
        return Result.failure(lastError ?: IllegalStateException("No provider returned valid candle data"))
    }
}
