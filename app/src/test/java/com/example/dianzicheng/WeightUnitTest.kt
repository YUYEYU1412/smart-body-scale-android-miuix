package com.example.dianzicheng

import com.example.dianzicheng.domain.MetricBand
import com.example.dianzicheng.domain.MetricKey
import com.example.dianzicheng.domain.MetricReference
import com.example.dianzicheng.domain.WeightFormatter
import com.example.dianzicheng.domain.WeightUnit
import com.example.dianzicheng.ui.HistoryMetric
import com.example.dianzicheng.ui.displayUnit
import com.example.dianzicheng.ui.format
import com.example.dianzicheng.ui.formatNumberOnly
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightUnitTest {

    @Test
    fun kgAndJinConversion() {
        assertEquals(70.0, WeightFormatter.convert(70.0, WeightUnit.KG), 0.001)
        assertEquals(140.0, WeightFormatter.convert(70.0, WeightUnit.JIN), 0.001)
        assertEquals("70.00", WeightFormatter.format(70.0, WeightUnit.KG))
        assertEquals("140.00", WeightFormatter.format(70.0, WeightUnit.JIN))
        assertEquals("140.0", WeightFormatter.format(70.0, WeightUnit.JIN, 1))
    }

    @Test
    fun onlyMassMetricsAreConverted() {
        assertTrue(WeightFormatter.isMassKey(MetricKey.WEIGHT))
        assertTrue(WeightFormatter.isMassKey(MetricKey.MUSCLE))
        assertTrue(WeightFormatter.isMassKey(MetricKey.BONE))
        assertFalse(WeightFormatter.isMassKey(MetricKey.BMI))
        assertFalse(WeightFormatter.isMassKey(MetricKey.BODY_FAT))

        assertEquals(140.0, WeightFormatter.displayValue(70.0, MetricKey.WEIGHT, WeightUnit.JIN), 0.001)
        assertEquals(70.0, WeightFormatter.displayValue(70.0, MetricKey.BMI, WeightUnit.JIN), 0.001)
        assertEquals("斤", WeightFormatter.displayUnit(MetricKey.WEIGHT, WeightUnit.JIN))
        assertEquals("%", WeightFormatter.displayUnit(MetricKey.BODY_FAT, WeightUnit.JIN))
    }

    @Test
    fun referenceBandsAreConvertedConsistently() {
        val reference = MetricReference(
            key = MetricKey.WEIGHT,
            bands = listOf(
                MetricBand(Double.NEGATIVE_INFINITY, 60.0, "偏瘦", 0),
                MetricBand(60.0, 75.0, "标准", 1),
                MetricBand(75.0, Double.MAX_VALUE, "偏胖", 2),
            ),
            scaleMin = 50.0,
            scaleMax = 90.0,
            explanation = "",
            analysis = "",
            exerciseAdvice = "",
            dietAdvice = ""
        )
        val converted = WeightFormatter.convertReference(reference, WeightUnit.JIN)
        assertEquals(120.0, converted.bands[0].max, 0.001)
        assertEquals(150.0, converted.bands[1].max, 0.001)
        assertEquals(100.0, converted.scaleMin, 0.001)
        assertEquals(180.0, converted.scaleMax, 0.001)
        assertTrue(converted.bands[0].min == Double.NEGATIVE_INFINITY)
    }

    @Test
    fun historyMetricFormatFollowsUnit() {
        assertEquals("140.00 斤", HistoryMetric.WEIGHT.format(70.0, WeightUnit.JIN))
        assertEquals("70.00 kg", HistoryMetric.WEIGHT.format(70.0, WeightUnit.KG))
        assertEquals("140.00", HistoryMetric.WEIGHT.formatNumberOnly(70.0, WeightUnit.JIN))
        assertEquals("21.5", HistoryMetric.BMI.format(21.5, WeightUnit.JIN))
        assertEquals("斤", HistoryMetric.WEIGHT.displayUnit(WeightUnit.JIN))
        assertEquals("", HistoryMetric.BMI.displayUnit(WeightUnit.JIN))
    }
}
