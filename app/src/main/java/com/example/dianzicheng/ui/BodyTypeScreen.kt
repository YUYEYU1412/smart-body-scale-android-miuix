package com.example.dianzicheng.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dianzicheng.domain.BodyType
import com.example.dianzicheng.domain.BodyTypeClassifier
import com.example.dianzicheng.domain.BodyTypeEvaluation
import com.example.dianzicheng.domain.FatLevel
import com.example.dianzicheng.domain.MuscleLevel
import com.example.dianzicheng.domain.Sex
import com.example.dianzicheng.ui.components.HyperCard
import com.example.dianzicheng.ui.components.HyperPageHeroHeader
import com.example.dianzicheng.ui.theme.hyperPalette
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 体型指标详情页：九宫格体型图 + 当前体型 + 9 种体型的判定说明。
 * 点击任意格子可查看该体型的解释（含判定维度与建议）。
 */
@Composable
fun BodyTypeScreen(
    bodyFatPct: Double,
    muscleKg: Double,
    weightKg: Double,
    sex: Sex,
    age: Int,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = hyperPalette
    val evaluation = remember(bodyFatPct, muscleKg, weightKg, sex, age) {
        BodyTypeClassifier.evaluate(bodyFatPct, muscleKg, weightKg, sex, age)
    }
    // 当前选中的体型：默认选中本次评估体型，点格子可切换查看解释
    var selected by remember(evaluation) { mutableStateOf(evaluation?.type) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        HyperPageHeroHeader(
            icon = Icons.Rounded.Person,
            title = "体型",
            subtitle = "体脂率 × 肌肉量九宫格 · TANITA 体型判定",
            onBack = onNavigateBack
        )

        // 当前体型结果卡
        HyperCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "当前体型",
                    fontSize = 12.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = evaluation?.type?.title ?: "暂无数据",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurfaceContainer
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (evaluation != null)
                        "体脂 ${String.format("%.1f", evaluation.bodyFatPct)}% · 肌肉率 ${evaluation.muscleRatioPct.toInt()}%"
                    else "需要一次含体脂/肌肉的测量",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 九宫格：纵轴体脂（高→低），横轴肌肉（少→多），与常见体脂秤一致
        HyperCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column {
                Text("体型九宫格", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurfaceContainer)
                Spacer(Modifier.height(4.dp))
                Text("纵轴体脂率、横轴肌肉量；点击格子查看解释", fontSize = 11.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                Spacer(Modifier.height(12.dp))

                val rows = listOf(FatLevel.HIGH, FatLevel.MIDDLE, FatLevel.LOW)
                val cols = listOf(MuscleLevel.LOW, MuscleLevel.MIDDLE, MuscleLevel.HIGH)
                rows.forEach { fat ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cols.forEach { muscle ->
                            val type = BodyType.of(fat, muscle)
                            val isCurrent = evaluation?.type == type
                            val isSelected = selected == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isCurrent -> palette.accentGreen.copy(alpha = 0.20f)
                                            isSelected -> MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            else -> palette.trackBackground
                                        }
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { selected = type },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type.title,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isCurrent || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) palette.accentGreen
                                    else MiuixTheme.colorScheme.onSurfaceContainer,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 选中体型的解释
        selected?.let { type ->
            HyperCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("${type.title} · 说明", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurfaceContainer)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("判定体型：${type.fat.label} + ${type.muscle.label}",
                        fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                    Spacer(Modifier.height(6.dp))
                    Text(type.summary, fontSize = 12.5.sp, lineHeight = 19.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                    Spacer(Modifier.height(10.dp))
                    Text("建议", fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer)
                    Spacer(Modifier.height(4.dp))
                    Text(type.advice, fontSize = 12.5.sp, lineHeight = 19.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // 判定标准说明
        HyperCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column {
                Text("判定标准", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurfaceContainer)
                Spacer(Modifier.height(8.dp))
                Text(
                    "体型判定依据 TANITA「体型判定（Physique Rating）」标准：以肌肉量与体脂率两个维度，各自相对平均/标准水平分为低/中/高三档，组合成 9 种体型。本 App 以自身健康参考区间的标准档作为「平均」分界（体脂率男 10~20% / 女 18~28%；肌肉率男 70~86% / 女 66~80%）。",
                    fontSize = 12.sp, lineHeight = 18.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "体型判定仅作健康管理参考，不构成医疗诊断。",
            fontSize = 11.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            textAlign = TextAlign.Center
        )
    }
}

/** 构建体型详情页导航参数。 */
fun buildBodyTypeRoute(
    bodyFatPct: Double,
    muscleKg: Double,
    weightKg: Double,
    sex: Sex,
    age: Int
): String {
    fun f(x: Double) = String.format(java.util.Locale.US, "%.2f", x)
    return "body-type?fat=${f(bodyFatPct)}&muscle=${f(muscleKg)}&weight=${f(weightKg)}" +
        "&sex=${if (sex == Sex.MALE) 1 else 0}&age=$age"
}

/** 从体型评估取结果（供卡片复用）。 */
fun evaluateBodyType(
    bodyFatPct: Double,
    muscleKg: Double,
    weightKg: Double,
    sex: Sex,
    age: Int
): BodyTypeEvaluation? = BodyTypeClassifier.evaluate(bodyFatPct, muscleKg, weightKg, sex, age)
