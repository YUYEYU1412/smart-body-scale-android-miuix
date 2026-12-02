package com.example.dianzicheng.domain

import java.util.Locale

/**
 * 体重显示单位。
 *
 * 注意：数据库与所有算法始终以 kg 存储/计算，[WeightUnit] 只影响界面展示。
 * 1 kg = 2 斤（市斤）。
 */
enum class WeightUnit(val label: String, val factor: Double) {
    KG("kg", 1.0),
    JIN("斤", 2.0);

    companion object {
        fun fromId(id: String?): WeightUnit = if (id == "JIN") JIN else KG
    }
}

/** 体重相关数值的展示换算工具（纯函数，便于单元测试）。 */
object WeightFormatter {

    /** 以质量形式展示的指标：体重、肌肉量、骨量；BMI/百分比类不受单位切换影响。 */
    fun isMassKey(key: MetricKey): Boolean =
        key == MetricKey.WEIGHT || key == MetricKey.MUSCLE || key == MetricKey.BONE

    /** 把 kg 数值换算为指定展示单位。 */
    fun convert(kg: Double, unit: WeightUnit): Double = kg * unit.factor

    /** 按当前单位格式化 kg 数值（不带单位）。 */
    fun format(kg: Double, unit: WeightUnit, digits: Int = 2): String =
        String.format(Locale.getDefault(), "%." + digits + "f", convert(kg, unit))

    /** 按当前单位格式化 kg 数值并拼接单位。 */
    fun formatWithUnit(kg: Double, unit: WeightUnit, digits: Int = 2): String =
        "${format(kg, unit, digits)} ${unit.label}"

    /** 指标展示值：质量类指标换算，其它指标保持原值。 */
    fun displayValue(valueKg: Double, key: MetricKey, unit: WeightUnit): Double =
        if (isMassKey(key)) convert(valueKg, unit) else valueKg

    /** 指标展示单位：质量类指标跟随设置，其它指标用自身单位。 */
    fun displayUnit(key: MetricKey, unit: WeightUnit): String =
        if (isMassKey(key)) unit.label else key.unit

    /** 参考区间同步换算，保证区间条与换算后的当前值仍在同一坐标系。 */
    fun convertReference(reference: MetricReference, unit: WeightUnit): MetricReference {
        if (!isMassKey(reference.key) || unit == WeightUnit.KG) return reference
        return reference.copy(
            bands = reference.bands.map {
                it.copy(min = it.min * unit.factor, max = it.max * unit.factor)
            },
            scaleMin = reference.scaleMin * unit.factor,
            scaleMax = reference.scaleMax * unit.factor
        )
    }
}
