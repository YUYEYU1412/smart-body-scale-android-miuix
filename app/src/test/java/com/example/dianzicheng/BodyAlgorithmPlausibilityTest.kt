package com.example.dianzicheng

import com.example.dianzicheng.domain.BodyAlgorithm
import com.example.dianzicheng.domain.BodyAlgorithmType
import com.example.dianzicheng.domain.Sex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import kotlin.math.abs

/**
 * 体成分算法的生理合理性回归测试。
 *
 * 这组用例不看「和上次算出来一样」，而是看「算出来是否像个人」：
 * BMI 是否等于体重/身高²、体脂是否随体型单调变化、各项成分是否落在生理区间、
 * 质量是否守恒。之前正是缺少这类约束，才让「旧版算法对 58kg 和 88kg 都算 10%」这种
 * 明显问题一直没被发现。
 */
class BodyAlgorithmPlausibilityTest {

    private fun birthForAge(age: Int): Long = Calendar.getInstance().apply {
        add(Calendar.YEAR, -age)
        add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis

    private fun calc(
        algo: BodyAlgorithmType,
        weight: Double,
        height: Double,
        impedance: Double,
        sex: Sex,
        age: Int = 30
    ) = BodyAlgorithm.calculate(
        weightKg = weight,
        impedanceOhm = impedance,
        sex = sex,
        heightCm = height,
        birthDateEpochMs = birthForAge(age),
        algorithmType = algo
    )

    @Test
    fun `BMI 必须等于体重除以身高平方`() {
        for ((w, h) in listOf(58.0 to 175.0, 70.0 to 175.0, 88.0 to 175.0, 58.0 to 162.0)) {
            val r = calc(BodyAlgorithmType.COMMERCIAL, w, h, 500.0, Sex.MALE)
            val expected = w / ((h / 100.0) * (h / 100.0))
            assertEquals("BMI 公式偏差", expected, r.bmi, 0.01)
        }
    }

    @Test
    fun `身高无效时 BMI 与体成分必须归零而不是伪装成极值`() {
        for (h in listOf(0.0, 30.0, 80.0, 300.0)) {
            val r = calc(BodyAlgorithmType.COMMERCIAL, 70.0, h, 500.0, Sex.MALE)
            assertEquals("身高 ${h}cm 时 BMI 应为 0", 0.0, r.bmi, 1e-6)
            assertEquals("身高 ${h}cm 时体脂应为 0", 0.0, r.bodyFatPct, 1e-6)
            assertEquals("身高 ${h}cm 时肌肉应为 0", 0.0, r.muscleKg, 1e-6)
        }
    }

    @Test
    fun `三套算法的体脂都必须落在生理区间且随体重单调递增`() {
        for (algo in BodyAlgorithmType.entries) {
            val lean = calc(algo, 58.0, 175.0, 500.0, Sex.MALE).bodyFatPct
            val normal = calc(algo, 70.0, 175.0, 500.0, Sex.MALE).bodyFatPct
            val heavy = calc(algo, 88.0, 175.0, 500.0, Sex.MALE).bodyFatPct

            assertTrue("$algo 偏瘦者体脂 ${lean}% 超出 5~30", lean in 5.0..30.0)
            assertTrue("$algo 偏胖者体脂 ${heavy}% 超出 15~45", heavy in 15.0..45.0)
            assertTrue("$algo 体脂未随体重递增: $lean → $normal → $heavy", lean < normal && normal < heavy)
            assertTrue(
                "$algo 体型跨度对应的体脂差过小（算法可能被常数项主导）: $lean → $heavy",
                heavy - lean >= 8.0
            )
        }
    }

    @Test
    fun `女性体脂应高于同等体型的男性`() {
        for (algo in BodyAlgorithmType.entries) {
            val m = calc(algo, 70.0, 175.0, 500.0, Sex.MALE).bodyFatPct
            val f = calc(algo, 70.0, 175.0, 500.0, Sex.FEMALE).bodyFatPct
            assertTrue("$algo 女性体脂 $f% 未高于男性 $m%", f > m)
        }
    }

    @Test
    fun `各成分之间质量守恒且落在生理区间`() {
        for (algo in BodyAlgorithmType.entries) {
            for (sex in listOf(Sex.MALE, Sex.FEMALE)) {
                for (w in listOf(48.0, 62.0, 88.0)) {
                    val r = calc(algo, w, 168.0, 520.0, sex)
                    val leanMass = w * (1.0 - r.bodyFatPct / 100.0)
                    // 肌肉 = 瘦体重 - 骨量（骨量的钳位可能造成偏差，给 0.6kg 容差）
                    assertTrue(
                        "$algo/$sex/${w}kg 肌肉+骨量与瘦体重不符: ${r.muscleKg + r.boneMassKg} vs $leanMass",
                        abs(r.muscleKg + r.boneMassKg - leanMass) <= 0.6
                    )
                    assertTrue("$algo 水分 ${r.waterPct}% 越界", r.waterPct in 40.0..72.0)
                    assertTrue("$algo 蛋白 ${r.proteinPct}% 越界", r.proteinPct in 10.0..22.0)
                    assertTrue("$algo 骨量 ${r.boneMassKg}kg 越界", r.boneMassKg in 1.2..5.5)
                }
            }
        }
    }

    @Test
    fun `阻抗升高时使用阻抗的算法体脂应升高`() {
        for (algo in listOf(BodyAlgorithmType.COMMERCIAL, BodyAlgorithmType.ACADEMIC)) {
            val low = calc(algo, 70.0, 175.0, 450.0, Sex.MALE).bodyFatPct
            val high = calc(algo, 70.0, 175.0, 700.0, Sex.MALE).bodyFatPct
            assertTrue("$algo 阻抗升高但体脂未升高: $low → $high", high > low)
        }
    }

    @Test
    fun `没有阻抗时不估算体成分`() {
        val r = calc(BodyAlgorithmType.COMMERCIAL, 70.0, 175.0, 0.0, Sex.MALE)
        assertEquals(0.0, r.bodyFatPct, 1e-6)
        assertEquals(0.0, r.muscleKg, 1e-6)
        assertTrue("BMI 不依赖阻抗，应照常算出", r.bmi > 20.0)
    }
}
