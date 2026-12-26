package com.abamitbala.abbot

import com.abamitbala.abbot.domain.Indicators
import org.junit.Assert.*
import org.junit.Test

class IndicatorsTest {
    @Test fun emaReturnsSameLength() {
        val values = (1..60).map { it.toDouble() }
        assertEquals(values.size, Indicators.ema(values, 9).size)
    }
    @Test fun rsiOnRisingSeriesIsHigh() {
        val values = (1..30).map { it.toDouble() }
        assertTrue((Indicators.rsi(values) ?: 0.0) > 90.0)
    }
}
