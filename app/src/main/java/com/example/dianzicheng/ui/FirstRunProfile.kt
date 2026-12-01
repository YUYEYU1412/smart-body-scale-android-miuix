package com.example.dianzicheng.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dianzicheng.data.local.AppLogger
import com.example.dianzicheng.domain.Sex
import com.example.dianzicheng.ui.theme.hyperPalette
import java.util.Calendar
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

object FirstRunProfileState {

    private const val PREFS_NAME = "first_run_profile"
    private const val KEY_SHOULD_REMIND = "should_remind_basic_info"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** true = 启动时仍需弹窗；false = 已提醒过，不再提醒。默认 true。 */
    fun shouldRemind(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOULD_REMIND, true)

    /** 弹窗已展示 → 记为 false（持久化），以后不再提醒。 */
    fun markShown(context: Context) {
        prefs(context).edit().putBoolean(KEY_SHOULD_REMIND, false).apply()
        AppLogger.i("FirstRunProfile", "引导已展示，开关置为 false，以后不再提醒")
    }

    /** 仅用于调试/重新体验引导：把开关恢复为 true。 */
    fun reset(context: Context) {
        prefs(context).edit().putBoolean(KEY_SHOULD_REMIND, true).apply()
        AppLogger.i("FirstRunProfile", "引导开关已重置为 true")
    }
}

/**
 * 首次启动的基础资料引导。
 * 与原实现一致：只要弹过一次即写入 false，不再打扰。
 */
@Composable
fun FirstRunProfileOnboarding(
    onSave: (name: String, sex: Sex, heightCm: Double, birthDateEpochMs: Long) -> Unit
) {
    val context = LocalContext.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (FirstRunProfileState.shouldRemind(context)) {
            visible = true
            FirstRunProfileState.markShown(context)
        }
    }

    if (visible) {
        FirstRunProfileDialog(
            onSave = onSave,
            onDismiss = { visible = false }
        )
    }
}

@Composable
private fun FirstRunProfileDialog(
    onSave: (String, Sex, Double, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf(Sex.MALE) }
    var heightText by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val palette = hyperPalette

    OverlayDialog(
        show = true,
        title = "完善你的基础信息",
        summary = "用于计算 BMI、体脂率、肌肉量等指标，数据仅保存在本机。",
        onDismissRequest = onDismiss,
        surface = {
            Modifier
                .squircleSurface(color = MiuixTheme.colorScheme.background, cornerRadius = cornerRadius)
                .squircleBorder(width = 1.dp, color = MiuixTheme.colorScheme.outline, cornerRadius = cornerRadius)
        }
    ) {
        Column {
            TextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = "姓名",
                singleLine = true,
                modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SexOption("男生", sex == Sex.MALE, Modifier.weight(1f)) { sex = Sex.MALE }
                SexOption("女生", sex == Sex.FEMALE, Modifier.weight(1f)) { sex = Sex.FEMALE }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(
                    value = heightText,
                    onValueChange = { input ->
                        heightText = input.filter { it.isDigit() || it == '.' }
                        error = null
                    },
                    label = "身高 (cm)",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).weight(1f)
                )
                TextField(
                    value = ageText,
                    onValueChange = { input ->
                        ageText = input.filter { it.isDigit() }.take(3)
                        error = null
                    },
                    label = "年龄 (岁)",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).weight(1f)
                )
            }
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(text = it, fontSize = 12.sp, color = palette.accentRed)
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    val height = heightText.trim().toDoubleOrNull()
                    val age = ageText.trim().toIntOrNull()
                    when {
                        name.isBlank() -> error = "请填写姓名，或点击「跳过」稍后再填"
                        height == null || height < 50.0 || height > 250.0 ->
                            error = "身高请填写 50 ~ 250 之间的数值"
                        age == null || age < 1 || age > 120 ->
                            error = "年龄请填写 1 ~ 120 之间的整数"
                        else -> {
                            onSave(name.trim(), sex, height, birthDateFromAge(age))
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary()
            ) {
                Text("保存并开始使用", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) {
                Text("跳过", fontSize = 15.sp, color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
            }
        }
    }
}

@Composable
private fun SexOption(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = if (text == "男生") hyperPalette.accentBlue else hyperPalette.accentPurple
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.14f) else hyperPalette.trackBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
    }
}

private fun birthDateFromAge(age: Int): Long =
    Calendar.getInstance().apply { add(Calendar.YEAR, -age) }.timeInMillis
