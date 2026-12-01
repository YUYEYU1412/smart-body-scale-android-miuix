package com.example.dianzicheng.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dianzicheng.domain.ScaleModel
import com.example.dianzicheng.ui.theme.hyperPalette
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 体脂秤型号选择弹窗（多设备支持）。
 *
 * 结构与「体成分计算算法」弹窗完全一致：同样的圆角选项块、同样的勾选标记、
 * 同样的一句话说明，只是选项按品牌分类分组，并额外显示选中型号的唤醒指引。
 *
 * 选 [ScaleModel.AUTO] 时由解析器按广播与特征 UUID 自动匹配协议；
 * 手动指定型号会优先走该型号的专属解析分支，适合自动识别偶尔认错的杂牌秤。
 */
@Composable
fun SelectScaleModelDialog(
    currentModel: ScaleModel,
    onModelSelected: (ScaleModel) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = hyperPalette
    // 弹窗内的临时选择：点一下先高亮，点「完成」才落库，避免误触直接改解析策略
    var selected by remember(currentModel) { mutableStateOf(currentModel) }

    OverlayDialog(
        show = true,
        title = "体脂秤型号与品牌",
        summary = "不确定就选「自动识别」，它会自动匹配协议；指定型号可提高解析成功率。",
        onDismissRequest = onDismiss,
        surface = {
            Modifier
                .squircleSurface(color = MiuixTheme.colorScheme.background, cornerRadius = cornerRadius)
                .squircleBorder(width = 1.dp, color = MiuixTheme.colorScheme.outline, cornerRadius = cornerRadius)
        }
    ) {
        Column {
            Column(
                modifier = Modifier
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                ScaleModel.grouped().forEach { (category, models) ->
                    Text(
                        text = category,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 4.dp)
                    )
                    models.forEach { model ->
                        val isSelected = model == selected
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) MiuixTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    else palette.trackBackground
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { selected = model }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = model.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MiuixTheme.colorScheme.primary
                                        else MiuixTheme.colorScheme.onSurfaceContainer
                                    )
                                    Text(
                                        text = "${model.brand} · ${model.protocolName}",
                                        fontSize = 11.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                    )
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(MiuixTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = model.description,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.85f)
                            )
                            if (isSelected && model.wakeGuidance.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "唤醒方式：${model.wakeGuidance}",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MiuixTheme.colorScheme.primary.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = MiuixTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest
                    )
                ) {
                    Text("取消", fontSize = 16.sp)
                }
                Button(
                    onClick = {
                        onModelSelected(selected)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary()
                ) {
                    Text("完成", fontSize = 16.sp)
                }
            }
        }
    }
}
